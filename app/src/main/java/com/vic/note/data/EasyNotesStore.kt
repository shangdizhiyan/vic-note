package com.vic.note.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

@Serializable
data class EasyNotesPrefs(
    val categories: List<String> = listOf("工作", "生活", "学习", "灵感"),
    val isMasonryGrid: Boolean = true,
    val pinHash: String? = null,
    val darkTheme: Boolean = false,
    val sortModeName: String = "UPDATED_DESC"
)

object PinCrypto {
    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("vic_note_salt_v1:$pin".toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        return hashPin(pin) == storedHash
    }
}

class EasyNotesStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val file: File
        get() = File(context.filesDir, "easy_notes_prefs.json")

    suspend fun load(): EasyNotesPrefs = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext EasyNotesPrefs()
        runCatching {
            val parsed = json.decodeFromString<EasyNotesPrefs>(file.readText(StandardCharsets.UTF_8))
            if (parsed.categories.isEmpty()) parsed.copy(categories = listOf("工作", "生活", "学习", "灵感"))
            else parsed
        }.getOrElse { EasyNotesPrefs() }
    }

    suspend fun save(prefs: EasyNotesPrefs) = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = json.encodeToString(prefs)
            val tmp = File(file.parentFile, "easy_notes_prefs.json.tmp")
            tmp.writeText(encoded, StandardCharsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded, StandardCharsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
