package com.vic.note.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID

@Serializable
data class BackdropConfig(
    val schemaVersion: Int = 3,
    val enabled: Boolean = true,
    val autoRotateOnScreenChange: Boolean = true,
    val lockedFighterName: String? = null,
    val customWallpaperPaths: List<String> = emptyList(),
    val opacity: Float = 0.24f
)

class BackdropStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configFile: File
        get() = File(context.filesDir, "backdrop_config.json")

    private val wallpaperDir: File
        get() = File(context.filesDir, "wallpapers").apply { mkdirs() }

    suspend fun load(): BackdropConfig = withContext(Dispatchers.IO) {
        if (!configFile.exists()) return@withContext BackdropConfig()
        runCatching {
            val parsed = json.decodeFromString<BackdropConfig>(configFile.readText(StandardCharsets.UTF_8))
            val upgradedOpacity = when {
                parsed.schemaVersion < 3 && parsed.opacity in 0.44f..0.52f -> 0.24f
                else -> parsed.opacity.coerceIn(0.08f, 0.85f)
            }
            parsed.copy(
                schemaVersion = 3,
                opacity = upgradedOpacity,
                customWallpaperPaths = parsed.customWallpaperPaths.filter { File(it).exists() }
            )
        }.getOrElse { BackdropConfig() }
    }

    suspend fun save(config: BackdropConfig) = withContext(Dispatchers.IO) {
        runCatching {
            configFile.writeText(json.encodeToString(config), StandardCharsets.UTF_8)
        }
    }

    suspend fun importCustomWallpapers(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            runCatching {
                val dest = File(wallpaperDir, "db_bg_${UUID.randomUUID().toString().take(8)}.jpg")
                val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
                input.use { src ->
                    dest.outputStream().use { dst ->
                        src.copyTo(dst)
                    }
                }
                dest.absolutePath
            }.getOrNull()
        }
    }

    suspend fun removeCustomWallpaper(path: String) = withContext(Dispatchers.IO) {
        runCatching { File(path).delete() }
    }
}
