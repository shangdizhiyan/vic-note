package com.vic.note.data

import android.content.Context
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.MindMapNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

@Serializable
data class DeepSeekConfig(
    val apiKey: String = "",
    val baseUrl: String = "https://api.deepseek.com",
    val model: String = "deepseek-chat",
    val temperature: Float = 0.7f,
    val customSystemPrompt: String = ""
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank()
}

enum class DeepSeekPresetModel(val id: String, val label: String, val subtitle: String) {
    CHAT("deepseek-chat", "DeepSeek-V3 (Chat)", "极速流畅 · 总结/润色/待办/续写首选"),
    REASONER("deepseek-reasoner", "DeepSeek-R1 (Reasoner)", "深度推理 · 复杂拆解/脑图架构首选")
}

enum class AiQuickAction(
    val label: String,
    val promptInstruction: String,
    val preferMindMap: Boolean = false,
    val preferChecklist: Boolean = false
) {
    SUMMARIZE(
        "提炼总结",
        "请用简洁清晰的中文提炼这篇笔记的核心要点（3~6条），并在最后给出 1 句核心结论。"
    ),
    POLISH(
        "润色排版",
        "请在不改变原意的前提下，对这篇笔记进行文字润色、纠错与结构化精排，使其更专业、易读。"
    ),
    CONTINUE(
        "灵感续写",
        "请顺着这篇笔记当前的思路与语气，继续深入展开 2~3 个有价值的观点、细节或实操建议。"
    ),
    MINDMAP(
        "生成思维导图",
        "请把这篇笔记提炼为层次清晰的思维导图大纲。严格按以下格式输出，不要额外解释：\n# 中心主题\n- 一级分支1\n  - 二级要点1\n  - 二级要点2\n- 一级分支2\n  - 二级要点3",
        preferMindMap = true
    ),
    CHECKLIST(
        "提取待办清单",
        "请从这篇笔记中提取出所有可执行的具体行动项/待办事项，每行一条，用 `- ` 开头，简短明确。",
        preferChecklist = true
    ),
    TRANSLATE_EN(
        "专业英文翻译",
        "请将这篇笔记的核心内容翻译为地道、简洁、专业的英文版本。"
    )
}

data class DeepSeekReply(
    val content: String,
    val reasoningContent: String = "",
    val modelUsed: String = "",
    val elapsedMs: Long = 0L
)

/**
 * Pure JVM helpers for DeepSeek OpenAI-compatible payload construction, response parsing,
 * note context serialization, and checklist/mindmap extraction.
 */
object DeepSeekAiLogic {

    private val json = Json { ignoreUnknownKeys = true }

    fun normalizeCompletionsEndpoint(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return "https://api.deepseek.com/chat/completions"
        if (clean.endsWith("/chat/completions", ignoreCase = true)) return clean
        return if (clean.endsWith("/v1", ignoreCase = true)) {
            "$clean/chat/completions"
        } else {
            "$clean/chat/completions"
        }
    }

    fun maskApiKey(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "未配置"
        if (k.length <= 8) return "****"
        return "${k.take(4)}****${k.takeLast(4)}"
    }

    fun buildNoteContext(note: CapsuleNote, maxChars: Int = 8000): String {
        val sb = StringBuilder()
        sb.appendLine("标题：${note.title.ifBlank { "无标题笔记" }}")
        if (note.category.isNotBlank()) sb.appendLine("分类：${note.category}")
        if (note.tags.isNotEmpty()) sb.appendLine("标签：${note.tags.joinToString(", ")}")
        sb.appendLine("---")
        note.blocks.forEach { block ->
            when (block.type) {
                BlockType.TEXT, BlockType.CALLOUT, BlockType.TOGGLE, BlockType.CODE -> {
                    if (block.displayName.isNotBlank() && block.type != BlockType.TEXT) {
                        sb.appendLine("【${block.displayName}】")
                    }
                    if (block.text.isNotBlank()) sb.appendLine(block.text)
                }
                BlockType.CHECKLIST -> {
                    if (block.displayName.isNotBlank()) sb.appendLine("【${block.displayName}】")
                    block.checklistItems.forEach { item ->
                        if (item.text.isNotBlank()) {
                            sb.appendLine("${if (item.checked) "[已完成]" else "[待办]"} ${item.text}")
                        }
                    }
                }
                BlockType.MINDMAP -> {
                    block.mindMapRoot?.let { root ->
                        sb.appendLine("【思维导图】")
                        sb.appendLine(MindMapEngine.toOutlineText(root))
                    }
                }
                BlockType.LOCAL_TEXT_FILE -> {
                    if (block.previewSnippet.isNotBlank()) {
                        sb.appendLine("【附件文本：${block.displayName}】")
                        sb.appendLine(block.previewSnippet)
                    }
                }
                else -> {
                    if (block.displayName.isNotBlank() || block.text.isNotBlank()) {
                        sb.appendLine("[${block.type.name}] ${block.displayName} ${block.text}".trim())
                    }
                }
            }
            sb.appendLine()
        }
        val text = sb.toString().trim()
        return if (text.length > maxChars) text.take(maxChars) + "\n...(内容过长已截断)" else text
    }

    fun buildRequestJson(
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float,
        maxTokens: Int = 2048
    ): String {
        val isReasoner = model.contains("reasoner", ignoreCase = true)
        val body = buildJsonObject {
            put("model", model.ifBlank { "deepseek-chat" })
            put("stream", false)
            put("max_tokens", maxTokens)
            if (!isReasoner) {
                put("temperature", temperature.coerceIn(0f, 1.5f).toDouble())
            }
            put("messages", buildJsonArray {
                if (systemPrompt.isNotBlank()) {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                }
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }
        return body.toString()
    }

    fun parseResponseJson(rawJson: String, fallbackModel: String, elapsedMs: Long): Result<DeepSeekReply> = runCatching {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val errorObj = root["error"] as? JsonObject
        if (errorObj != null) {
            val msg = errorObj["message"]?.jsonPrimitive?.contentOrNull ?: "API 返回错误"
            error(msg)
        }
        val choices = root["choices"] as? JsonArray ?: error("API 响应缺少 choices 字段")
        val first = choices.firstOrNull()?.jsonObject ?: error("API 未返回任何结果")
        val message = first["message"]?.jsonObject ?: error("API 响应缺少 message 字段")
        val content = message["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val reasoning = message["reasoning_content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val modelUsed = root["model"]?.jsonPrimitive?.contentOrNull ?: fallbackModel
        if (content.isBlank() && reasoning.isBlank()) {
            error("模型返回内容为空")
        }
        DeepSeekReply(
            content = content.ifBlank { reasoning },
            reasoningContent = reasoning,
            modelUsed = modelUsed,
            elapsedMs = elapsedMs
        )
    }

    fun extractChecklistItems(aiText: String): List<ChecklistItem> {
        val lines = aiText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val cleaned = line
                    .removePrefix("- [ ]")
                    .removePrefix("- [x]")
                    .removePrefix("- [X]")
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .replace(Regex("^\\d+[.)、]\\s*"), "")
                    .trim()
                if (cleaned.length in 2..160 && !cleaned.startsWith("#")) cleaned else null
            }
            .distinct()
            .take(25)

        return if (lines.isEmpty()) {
            listOf(ChecklistItem(text = aiText.trim().take(120)))
        } else {
            lines.map { ChecklistItem(text = it) }
        }
    }

    fun extractMindMapRoot(defaultTitle: String, aiText: String): MindMapNode {
        val cleaned = aiText
            .replace(Regex("```[a-zA-Z]*\\n?"), "")
            .replace("```", "")
            .trim()
        return MindMapEngine.fromOutlineText(defaultTitle.ifBlank { "AI 脑图" }, cleaned)
    }
}

class DeepSeekSettingsStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Stored strictly in app private sandbox; NEVER included in Git or Vault ZIP backups
    private val file: File
        get() = File(context.filesDir, "deepseek_ai_config.json")

    suspend fun load(): DeepSeekConfig = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext DeepSeekConfig()
        runCatching {
            json.decodeFromString<DeepSeekConfig>(file.readText(StandardCharsets.UTF_8))
        }.getOrElse { DeepSeekConfig() }
    }

    suspend fun save(config: DeepSeekConfig) = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = json.encodeToString(config)
            val tmp = File(file.parentFile, "deepseek_ai_config.json.tmp")
            tmp.writeText(encoded, StandardCharsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded, StandardCharsets.UTF_8)
                tmp.delete()
            }
        }
    }
}

class DeepSeekAiClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(config: DeepSeekConfig): Result<DeepSeekReply> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先填写 DeepSeek API Key"))
        }
        sendChat(
            config = config,
            systemPrompt = "You are a helpful assistant.",
            userPrompt = "Reply with only: OK",
            maxTokens = 16
        )
    }

    suspend fun askWithNoteContext(
        config: DeepSeekConfig,
        note: CapsuleNote,
        instruction: String
    ): Result<DeepSeekReply> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在设置或弹窗中配置 DeepSeek API Key"))
        }
        val sys = config.customSystemPrompt.trim().ifBlank {
            "你是 Vic Note 笔记软件的内置 AI 写作与知识管理助手。回答应直接、精炼、结构清晰，使用与笔记一致的语言（默认中文），不写客套废话。"
        }
        val noteBody = DeepSeekAiLogic.buildNoteContext(note)
        val fullUserPrompt = buildString {
            appendLine("【指令】")
            appendLine(instruction.trim())
            appendLine()
            appendLine("【当前笔记内容】")
            appendLine(noteBody)
        }
        sendChat(config = config, systemPrompt = sys, userPrompt = fullUserPrompt, maxTokens = 2048)
    }

    private fun sendChat(
        config: DeepSeekConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<DeepSeekReply> = runCatching {
        val endpoint = DeepSeekAiLogic.normalizeCompletionsEndpoint(config.baseUrl)
        val payload = DeepSeekAiLogic.buildRequestJson(
            model = config.model,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            temperature = config.temperature,
            maxTokens = maxTokens
        )
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${config.apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        val startMs = System.currentTimeMillis()
        httpClient.newCall(request).execute().use { resp ->
            val elapsed = System.currentTimeMillis() - startMs
            val bodyText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val parsedErr = runCatching {
                    val root = Json { ignoreUnknownKeys = true }.parseToJsonElement(bodyText).jsonObject
                    (root["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                val hint = when (resp.code) {
                    401 -> "API Key 无效或已过期 (HTTP 401)"
                    402 -> "DeepSeek 账户余额不足 (HTTP 402)"
                    429 -> "请求过于频繁或触发限流 (HTTP 429)"
                    else -> "请求失败 (HTTP ${resp.code})"
                }
                error(if (!parsedErr.isNullOrBlank()) "$hint：$parsedErr" else hint)
            }
            DeepSeekAiLogic.parseResponseJson(bodyText, config.model, elapsed).getOrThrow()
        }
    }
}
