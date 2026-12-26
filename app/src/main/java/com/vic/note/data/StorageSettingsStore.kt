package com.vic.note.data

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.charset.StandardCharsets

@Serializable
enum class StorageLimitTier(val label: String, val maxBytes: Long?) {
    UNLIMITED("无限制（随手机容量）", null),
    GB_1("1 GB 上限提醒", 1L shl 30),
    GB_5("5 GB 上限提醒", 5L shl 30),
    GB_20("20 GB 上限提醒", 20L shl 30)
}

@Serializable
enum class MemoryProfile(val label: String, val desc: String, val imageCacheMb: Int) {
    LOW("省内存 (64MB)", "老机/省电优先，防止杀后台", 64),
    BALANCED("均衡模式 (128MB)", "日常图文流畅推荐", 128),
    HIGH("极速模式 (256MB)", "多图多脑图滑动丝滑不重载", 256)
}

@Serializable
data class StorageSettings(
    val limitTier: StorageLimitTier = StorageLimitTier.UNLIMITED,
    val memoryProfile: MemoryProfile = MemoryProfile.BALANCED
)

data class StorageMetrics(
    val notesJsonBytes: Long = 0L,
    val attachmentsBytes: Long = 0L,
    val wallpapersBytes: Long = 0L,
    val tempCacheBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val deviceTotalBytes: Long = 0L
) {
    val totalAppUsedBytes: Long
        get() = notesJsonBytes + attachmentsBytes + wallpapersBytes + tempCacheBytes
}

class StorageSettingsStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val file: File
        get() = File(context.filesDir, "storage_settings.json")

    suspend fun load(): StorageSettings = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext StorageSettings()
        runCatching {
            json.decodeFromString<StorageSettings>(file.readText(StandardCharsets.UTF_8))
        }.getOrElse { StorageSettings() }
    }

    suspend fun save(settings: StorageSettings) = withContext(Dispatchers.IO) {
        runCatching { file.writeText(json.encodeToString(settings), StandardCharsets.UTF_8) }
    }

    suspend fun measureMetrics(): StorageMetrics = withContext(Dispatchers.IO) {
        val capsulesDir = File(context.filesDir, "capsules")
        var notesBytes = 0L
        var mediaBytes = 0L
        if (capsulesDir.exists()) {
            capsulesDir.walkTopDown().forEach { f ->
                if (f.isFile) {
                    if (f.name == "note.json") notesBytes += f.length() else mediaBytes += f.length()
                }
            }
        }
        val wpBytes = dirSize(File(context.filesDir, "wallpapers"))
        val cacheBytes = dirSize(context.cacheDir)

        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val freeBytes = stat?.availableBytes ?: 0L
        val totalBytes = stat?.totalBytes ?: 0L

        StorageMetrics(
            notesJsonBytes = notesBytes,
            attachmentsBytes = mediaBytes,
            wallpapersBytes = wpBytes,
            tempCacheBytes = cacheBytes,
            deviceFreeBytes = freeBytes,
            deviceTotalBytes = totalBytes
        )
    }

    suspend fun clearTempCache(): Long = withContext(Dispatchers.IO) {
        val before = dirSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val after = dirSize(context.cacheDir)
        (before - after).coerceAtLeast(0L)
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { if (it.isFile) total += it.length() }
        return total
    }
}
