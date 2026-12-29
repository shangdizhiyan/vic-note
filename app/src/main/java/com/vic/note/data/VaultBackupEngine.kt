package com.vic.note.data

import android.content.Context
import android.net.Uri
import com.vic.note.model.CapsuleNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class VaultBackupManifest(
    val version: Int = 1,
    val appVersion: String = "0.8.1",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val noteCount: Int = 0
)

data class VaultRestoreSummary(
    val importedNewCount: Int,
    val updatedCount: Int,
    val skippedOlderCount: Int,
    val restoredAttachments: Int
)

/**
 * Pure JVM helper logic for vault backup merge & cross-device attachment path relocation.
 */
object VaultBackupLogic {

    fun mergeNotes(
        existing: List<CapsuleNote>,
        incoming: List<CapsuleNote>
    ): Pair<List<CapsuleNote>, Triple<Int, Int, Int>> {
        val byId = existing.associateBy { it.id }.toMutableMap()
        var added = 0
        var updated = 0
        var skipped = 0

        incoming.forEach { note ->
            val current = byId[note.id]
            when {
                current == null -> {
                    byId[note.id] = note
                    added++
                }
                note.updatedAt > current.updatedAt -> {
                    byId[note.id] = note
                    updated++
                }
                else -> skipped++
            }
        }
        return byId.values.toList() to Triple(added, updated, skipped)
    }

    /**
     * Rewrites cached attachment paths inside a restored note so files copied into a new
     * phone/package directory resolve cleanly.
     */
    fun relocateCachedMediaPaths(note: CapsuleNote, mediaDirPath: String): CapsuleNote {
        val normalizedDir = mediaDirPath.trimEnd('/', '\\')
        val updatedBlocks = note.blocks.map { block ->
            if (block.localCachedPath.isBlank()) {
                block
            } else {
                val fileName = block.localCachedPath
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                if (fileName.isBlank()) block
                else block.copy(localCachedPath = "$normalizedDir/$fileName")
            }
        }
        return note.copy(blocks = updatedBlocks)
    }

    fun isSafeZipEntryName(name: String): Boolean {
        if (name.isBlank()) return false
        if (name.startsWith("/") || name.startsWith("\\")) return false
        if (name.contains("..")) return false
        return true
    }
}

class VaultBackupEngine(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val capsulesRoot: File
        get() = File(context.filesDir, "capsules").apply { mkdirs() }

    fun suggestedBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "VicNote_FullBackup_$stamp.zip"
    }

    suspend fun exportFullVaultToUri(
        notes: List<CapsuleNote>,
        prefs: EasyNotesPrefs,
        targetUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: error("无法写入备份目标位置")
            out.use { stream ->
                writeVaultZip(notes, prefs, stream)
            }
            notes.size
        }
    }

    fun writeVaultZip(notes: List<CapsuleNote>, prefs: EasyNotesPrefs, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val manifest = VaultBackupManifest(noteCount = notes.size)
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(json.encodeToString(manifest).toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()

            // Strip PIN hash so backups remain portable & never leak credentials
            val safePrefs = prefs.copy(pinHash = null)
            zip.putNextEntry(ZipEntry("easy_notes_prefs.json"))
            zip.write(json.encodeToString(safePrefs).toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()

            notes.forEach { note ->
                zip.putNextEntry(ZipEntry("capsules/${note.id}/note.json"))
                zip.write(json.encodeToString(note).toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()

                val mediaDir = File(File(capsulesRoot, note.id), "media")
                if (mediaDir.exists() && mediaDir.isDirectory) {
                    mediaDir.listFiles()?.forEach { f ->
                        if (f.isFile) {
                            zip.putNextEntry(ZipEntry("capsules/${note.id}/media/${f.name}"))
                            f.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
        }
    }

    suspend fun restoreVaultFromUri(
        sourceUri: Uri,
        existingNotes: List<CapsuleNote>,
        existingPrefs: EasyNotesPrefs
    ): Result<Pair<VaultRestoreSummary, Pair<List<CapsuleNote>, EasyNotesPrefs>>> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: error("无法读取备份文件")
            input.use { stream ->
                readAndMergeVaultZip(stream, existingNotes, existingPrefs)
            }
        }
    }

    fun readAndMergeVaultZip(
        input: InputStream,
        existingNotes: List<CapsuleNote>,
        existingPrefs: EasyNotesPrefs
    ): Pair<VaultRestoreSummary, Pair<List<CapsuleNote>, EasyNotesPrefs>> {
        val incomingNotes = mutableListOf<CapsuleNote>()
        var importedPrefs: EasyNotesPrefs? = null
        var restoredAttachments = 0

        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && VaultBackupLogic.isSafeZipEntryName(name)) {
                    when {
                        name == "easy_notes_prefs.json" -> {
                            val text = zip.readBytes().toString(StandardCharsets.UTF_8)
                            importedPrefs = runCatching { json.decodeFromString<EasyNotesPrefs>(text) }.getOrNull()
                        }

                        name.startsWith("capsules/") && name.endsWith("/note.json") -> {
                            val text = zip.readBytes().toString(StandardCharsets.UTF_8)
                            runCatching { json.decodeFromString<CapsuleNote>(text) }.getOrNull()?.let { parsed ->
                                val mediaDir = File(File(capsulesRoot, parsed.id), "media").apply { mkdirs() }
                                incomingNotes.add(VaultBackupLogic.relocateCachedMediaPaths(parsed, mediaDir.absolutePath))
                            }
                        }

                        name.startsWith("capsules/") && name.contains("/media/") -> {
                            val parts = name.split("/")
                            if (parts.size == 4) {
                                val noteId = parts[1]
                                val fileName = parts[3]
                                if (noteId.isNotBlank() && fileName.isNotBlank()) {
                                    val destDir = File(File(capsulesRoot, noteId), "media").apply { mkdirs() }
                                    val destFile = File(destDir, fileName)
                                    destFile.outputStream().use { out -> zip.copyTo(out) }
                                    restoredAttachments++
                                }
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val (mergedNotes, counts) = VaultBackupLogic.mergeNotes(existingNotes, incomingNotes)
        val mergedCategories = (existingPrefs.categories + (importedPrefs?.categories.orEmpty())).distinct()
        val mergedPrefs = existingPrefs.copy(categories = mergedCategories)

        // Persist newly added / updated notes directly to disk
        mergedNotes.forEach { note ->
            val targetDir = File(capsulesRoot, note.id).apply { mkdirs() }
            val targetFile = File(targetDir, "note.json")
            targetFile.writeText(json.encodeToString(note), StandardCharsets.UTF_8)
        }

        val summary = VaultRestoreSummary(
            importedNewCount = counts.first,
            updatedCount = counts.second,
            skippedOlderCount = counts.third,
            restoredAttachments = restoredAttachments
        )
        return summary to (mergedNotes to mergedPrefs)
    }
}
