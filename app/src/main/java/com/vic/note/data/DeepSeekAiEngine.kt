package com.vic.note.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.util.Base64
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.DrawingStroke
import com.vic.note.model.MindMapNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

@Serializable
data class DeepSeekConfig(
    val apiKey: String = "",
    val baseUrl: String = "https://api.deepseek.com",
    val model: String = "deepseek-flash",
    val temperature: Float = 0.7f,
    val customSystemPrompt: String = ""
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank()
}

enum class DeepSeekPresetModel(val id: String, val label: String, val subtitle: String, val supportsVision: Boolean) {
    FLASH("deepseek-flash", "DeepSeek-Flash (图文多模态)", "推荐 · 原生看图+文字 · 1M超长上下文", true),
    CHAT("deepseek-chat", "DeepSeek-V3 (纯文本)", "日常纯文本总结/润色/待办", false),
    REASONER("deepseek-reasoner", "DeepSeek-R1 (深度推理)", "复杂逻辑拆解/脑图架构", false)
}

enum class AiQuickAction(
    val label: String,
    val promptInstruction: String,
    val preferMindMap: Boolean = false,
    val preferChecklist: Boolean = false
) {
    SUMMARIZE(
        "提炼总结",
        "请结合这篇笔记的全部文字与图片内容，用简洁清晰的中文提炼核心要点（3~6条），并在最后给出 1 句核心结论。"
    ),
    ANALYZE_IMAGES(
        "看图识字 / 解读",
        "请仔细查看附带的图片或手写涂鸦，准确提取图片中的关键文字、数据或图表要点，并结合笔记文字整理成清晰易读的结构化内容。"
    ),
    POLISH(
        "润色排版",
        "请在不改变原意的前提下，对这篇笔记进行文字润色、纠错与结构化精排，使其更专业、易读。"
    ),
    CONTINUE(
        "灵感续写",
        "请顺着这篇笔记当前的思路与语气（如有配图也一并参考），继续深入展开 2~3 个有价值的观点、细节或实操建议。"
    ),
    MINDMAP(
        "生成思维导图",
        "请把这篇笔记（含图片中的核心信息）提炼为层次清晰的思维导图大纲。严格按以下格式输出，不要额外解释：\n# 中心主题\n- 一级分支1\n  - 二级要点1\n  - 二级要点2\n- 一级分支2\n  - 二级要点3",
        preferMindMap = true
    ),
    CHECKLIST(
        "提取待办清单",
        "请从这篇笔记（含图片里的任务或清单）中提取所有可执行的具体行动项，每行一条，用 `- ` 开头，简短明确。",
        preferChecklist = true
    ),
    TRANSLATE_EN(
        "专业英文翻译",
        "请将这篇笔记的核心文字与图片中的关键内容翻译为地道、简洁、专业的英文版本。"
    )
}

data class DeepSeekReply(
    val content: String,
    val reasoningContent: String = "",
    val modelUsed: String = "",
    val elapsedMs: Long = 0L,
    val attachedImageCount: Int = 0
)

/**
 * Pure JVM helpers for DeepSeek OpenAI-compatible text & multimodal vision payloads,
 * response parsing, note serialization, and checklist/mindmap extraction.
 */
object DeepSeekAiLogic {

    private val json = Json { ignoreUnknownKeys = true }

    fun normalizeCompletionsEndpoint(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return "https://api.deepseek.com/chat/completions"
        if (clean.endsWith("/chat/completions", ignoreCase = true)) return clean
        return "$clean/chat/completions"
    }

    fun maskApiKey(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "未配置"
        if (k.length <= 8) return "****"
        return "${k.take(4)}****${k.takeLast(4)}"
    }

    fun countVisualBlocks(note: CapsuleNote): Int =
        note.blocks.count { block ->
            (block.type == BlockType.IMAGE && block.effectiveSource().isNotBlank()) ||
                (block.type == BlockType.DRAWING && block.drawingStrokes.isNotEmpty())
        }

    /**
     * Automatically routes to `deepseek-flash` when images are attached and the user is on a
     * known text-only DeepSeek preset (`deepseek-chat` / `deepseek-reasoner`), preventing HTTP 400 errors.
     * Custom third-party vision models are respected as-is.
     */
    fun resolveEffectiveModel(configuredModel: String, hasImages: Boolean): String {
        val clean = configuredModel.trim().ifBlank { "deepseek-flash" }
        if (!hasImages) return clean
        return if (clean.equals("deepseek-chat", ignoreCase = true) ||
            clean.equals("deepseek-reasoner", ignoreCase = true)
        ) {
            "deepseek-flash"
        } else {
            clean
        }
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
                BlockType.IMAGE -> {
                    val caption = listOfNotNull(
                        block.displayName.takeIf { it.isNotBlank() },
                        block.text.takeIf { it.isNotBlank() }?.let { "备注：$it" }
                    ).joinToString(" · ")
                    sb.appendLine("[图片] ${caption.ifBlank { "附图" }}")
                }
                BlockType.DRAWING -> {
                    if (block.drawingStrokes.isNotEmpty()) {
                        sb.appendLine("[手写涂鸦画板] 共 ${block.drawingStrokes.size} 笔（已作为图片附带）")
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
        maxTokens: Int = 2048,
        imageUrls: List<String> = emptyList()
    ): String {
        val effectiveModel = resolveEffectiveModel(model, hasImages = imageUrls.isNotEmpty())
        val isReasoner = effectiveModel.contains("reasoner", ignoreCase = true)
        val body = buildJsonObject {
            put("model", effectiveModel)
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
                if (imageUrls.isEmpty()) {
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                } else {
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", buildJsonArray {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", userPrompt)
                            })
                            imageUrls.forEach { url ->
                                add(buildJsonObject {
                                    put("type", "image_url")
                                    put("image_url", buildJsonObject {
                                        put("url", url)
                                    })
                                })
                            }
                        })
                    })
                }
            })
        }
        return body.toString()
    }

    fun parseResponseJson(
        rawJson: String,
        fallbackModel: String,
        elapsedMs: Long,
        attachedImageCount: Int = 0
    ): Result<DeepSeekReply> = runCatching {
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
            elapsedMs = elapsedMs,
            attachedImageCount = attachedImageCount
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

class DeepSeekAiClient(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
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
            maxTokens = 16,
            imageUrls = emptyList()
        )
    }

    suspend fun askWithNoteContext(
        config: DeepSeekConfig,
        note: CapsuleNote,
        instruction: String,
        includeImages: Boolean = true,
        maxImages: Int = 6
    ): Result<DeepSeekReply> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在设置或弹窗中配置 DeepSeek API Key"))
        }
        val sys = config.customSystemPrompt.trim().ifBlank {
            "你是 Vic Note 笔记软件的内置 AI 多模态写作与知识助手。你可以同时阅读笔记文字和附带的图片/手写草图。回答应直接、精炼、结构清晰，使用与笔记一致的语言（默认中文），不写客套废话。"
        }
        val imageUrls = if (includeImages) collectEncodedNoteImages(note, maxImages) else emptyList()
        val noteBody = DeepSeekAiLogic.buildNoteContext(note)
        val fullUserPrompt = buildString {
            appendLine("【指令】")
            appendLine(instruction.trim())
            appendLine()
            appendLine("【当前笔记内容】")
            appendLine(noteBody)
            if (imageUrls.isNotEmpty()) {
                appendLine()
                appendLine("（已随消息附上本篇笔记中的 ${imageUrls.size} 张图片/手写草图，请结合画面内容一并分析）")
            }
        }
        sendChat(
            config = config,
            systemPrompt = sys,
            userPrompt = fullUserPrompt,
            maxTokens = 2048,
            imageUrls = imageUrls
        )
    }

    private fun collectEncodedNoteImages(note: CapsuleNote, maxImages: Int): List<String> {
        val result = ArrayList<String>()
        for (block in note.blocks) {
            if (result.size >= maxImages) break
            when (block.type) {
                BlockType.IMAGE -> {
                    val src = block.effectiveSource()
                    if (src.isBlank()) continue
                    if (src.startsWith("http://", ignoreCase = true) || src.startsWith("https://", ignoreCase = true)) {
                        result.add(src)
                    } else {
                        encodeLocalImageAsDataUrl(src, maxSide = 1280)?.let { result.add(it) }
                    }
                }
                BlockType.DRAWING -> {
                    if (block.drawingStrokes.isNotEmpty()) {
                        renderDrawingAsDataUrl(block.drawingStrokes)?.let { result.add(it) }
                    }
                }
                else -> Unit
            }
        }
        return result
    }

    private fun encodeLocalImageAsDataUrl(source: String, maxSide: Int): String? = runCatching {
        fun openStream() = if (source.startsWith("content://") || source.startsWith("file://")) {
            context.contentResolver.openInputStream(Uri.parse(source))
        } else {
            val f = File(source)
            if (f.exists()) f.inputStream() else null
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
            sample *= 2
        }
        val decoded = openStream()?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val scaled = try {
            val maxDim = maxOf(decoded.width, decoded.height)
            if (maxDim > maxSide) {
                val ratio = maxSide.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }
        } finally {
            // handled below
        }

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    }.getOrNull()

    private fun renderDrawingAsDataUrl(strokes: List<DrawingStroke>): String? = runCatching {
        val w = 960
        val h = 540
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#FAF8F4"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { st ->
            if (st.points.isEmpty()) return@forEach
            paint.color = st.colorHex.toInt()
            paint.strokeWidth = (st.width * 0.9f).coerceAtLeast(2f)
            if (st.points.size == 1) {
                val p = st.points.first()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(p.x * w, p.y * h, paint.strokeWidth * 0.6f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                val path = Path()
                st.points.forEachIndexed { idx, pt ->
                    val px = pt.x * w
                    val py = pt.y * h
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, paint)
            }
        }
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 84, baos)
        bmp.recycle()
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    }.getOrNull()

    private fun sendChat(
        config: DeepSeekConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        imageUrls: List<String>
    ): Result<DeepSeekReply> = runCatching {
        val endpoint = DeepSeekAiLogic.normalizeCompletionsEndpoint(config.baseUrl)
        val effectiveModel = DeepSeekAiLogic.resolveEffectiveModel(config.model, hasImages = imageUrls.isNotEmpty())
        val payload = DeepSeekAiLogic.buildRequestJson(
            model = effectiveModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            temperature = config.temperature,
            maxTokens = maxTokens,
            imageUrls = imageUrls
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
            DeepSeekAiLogic.parseResponseJson(
                rawJson = bodyText,
                fallbackModel = effectiveModel,
                elapsedMs = elapsed,
                attachedImageCount = imageUrls.size
            ).getOrThrow()
        }
    }
}
