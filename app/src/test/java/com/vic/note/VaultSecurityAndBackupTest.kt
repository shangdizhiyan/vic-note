package com.vic.note

import com.vic.note.data.EasyNotesPrefs
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.MediaClassifier
import com.vic.note.data.VaultBackupLogic
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.NoteBlock
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultSecurityAndBackupTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun lockedNote_doesNotLeakBodyOrTagsOrAttachmentsInSearch() {
        val secret = CapsuleNote(
            id = "sec1",
            title = "银行卡清单",
            locked = true,
            tags = listOf("机密密码"),
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "绝密口令 889900"),
                NoteBlock(type = BlockType.IMAGE, displayName = "secret_photo.jpg", uri = "content://secret")
            )
        )
        // Title still discoverable so owner can locate and tap to unlock via PIN
        assertTrue(MediaClassifier.matchesQuery(secret, "银行卡", null))
        // Private body, tag, and filename must never match search queries
        assertFalse(MediaClassifier.matchesQuery(secret, "889900", null))
        assertFalse(MediaClassifier.matchesQuery(secret, "机密密码", null))
        assertFalse(MediaClassifier.matchesQuery(secret, "secret_photo", null))
    }

    @Test
    fun trashedAndLockedNotes_areExcludedFromMediaVaultPowerAndTags() {
        val normal = CapsuleNote(
            id = "ok",
            title = "公开资料",
            tags = listOf("公开"),
            blocks = listOf(NoteBlock(type = BlockType.IMAGE, displayName = "pub.jpg", uri = "content://pub"))
        )
        val locked = CapsuleNote(
            id = "lk",
            title = "隐私相册",
            locked = true,
            tags = listOf("隐私标签"),
            blocks = listOf(NoteBlock(type = BlockType.IMAGE, displayName = "priv.jpg", uri = "content://priv"))
        )
        val trashed = CapsuleNote(
            id = "tr",
            title = "已删笔记",
            trashedAtMillis = 1_766_800_000_000L,
            tags = listOf("废纸篓"),
            blocks = listOf(NoteBlock(type = BlockType.VIDEO, displayName = "old.mp4", uri = "content://old"))
        )

        val all = listOf(normal, locked, trashed)
        val vaultMedia = KnowledgeGraphEngine.collectVaultMedia(all)
        assertEquals(1, vaultMedia.size)
        assertEquals("ok", vaultMedia.first().noteId)

        val tags = KnowledgeGraphEngine.collectAllTagsWithCount(all).map { it.first }
        assertEquals(listOf("公开"), tags)

        assertFalse(MediaClassifier.matchesQuery(trashed, "已删", null))
        assertEquals(
            KnowledgeGraphEngine.calculatePowerLevel(listOf(normal, locked)),
            KnowledgeGraphEngine.calculatePowerLevel(all)
        )
    }

    @Test
    fun vaultBackupMerge_keepsNewerAndImportsMissing() {
        val localOld = CapsuleNote(id = "n1", title = "本地旧版", updatedAt = 1000L)
        val localNew = CapsuleNote(id = "n2", title = "本地新版", updatedAt = 5000L)

        val incomingNewer = CapsuleNote(id = "n1", title = "备份新版", updatedAt = 2000L)
        val incomingOlder = CapsuleNote(id = "n2", title = "备份旧版", updatedAt = 3000L)
        val incomingBrandNew = CapsuleNote(id = "n3", title = "备份新增", updatedAt = 4000L)

        val (merged, counts) = VaultBackupLogic.mergeNotes(
            existing = listOf(localOld, localNew),
            incoming = listOf(incomingNewer, incomingOlder, incomingBrandNew)
        )
        assertEquals(Triple(1, 1, 1), counts)
        val byId = merged.associateBy { it.id }
        assertEquals("备份新版", byId["n1"]?.title)
        assertEquals("本地新版", byId["n2"]?.title)
        assertEquals("备份新增", byId["n3"]?.title)
    }

    @Test
    fun vaultBackupRelocationAndZipSlipProtection_workSafely() {
        val note = CapsuleNote(
            id = "n1",
            blocks = listOf(
                NoteBlock(type = BlockType.IMAGE, localCachedPath = "/old_phone/files/capsules/n1/media/abc_photo.jpg"),
                NoteBlock(type = BlockType.TEXT, text = "纯文本")
            )
        )
        val relocated = VaultBackupLogic.relocateCachedMediaPaths(note, "/new_phone/files/capsules/n1/media")
        assertEquals("/new_phone/files/capsules/n1/media/abc_photo.jpg", relocated.blocks[0].localCachedPath)
        assertEquals("", relocated.blocks[1].localCachedPath)

        assertTrue(VaultBackupLogic.isSafeZipEntryName("capsules/n1/note.json"))
        assertFalse(VaultBackupLogic.isSafeZipEntryName("../evil.txt"))
        assertFalse(VaultBackupLogic.isSafeZipEntryName("/etc/passwd"))
        assertFalse(VaultBackupLogic.isSafeZipEntryName(""))
    }

    @Test
    fun backwardCompatibleDeserialization_loadsLegacyJsonWithoutNewFields() {
        val legacyPrefsJson = """{"categories":["工作","灵感"],"isMasonryGrid":false}"""
        val prefs = json.decodeFromString<EasyNotesPrefs>(legacyPrefsJson)
        assertFalse(prefs.darkTheme)
        assertEquals("UPDATED_DESC", prefs.sortModeName)
        assertFalse(prefs.isMasonryGrid)

        val legacyNoteJson = """{"id":"old1","title":"旧版笔记","starCount":4}"""
        val note = json.decodeFromString<CapsuleNote>(legacyNoteJson)
        assertFalse(note.isTrashed)
        assertEquals("旧版笔记", note.title)
    }

    @Test
    fun countNoteCharacters_countsTitleBodyAndChecklist() {
        val note = CapsuleNote(
            title = "测试 标题",
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "你好 世界\n123"),
                NoteBlock(
                    type = BlockType.CHECKLIST,
                    checklistItems = listOf(ChecklistItem(text = "待办A"))
                )
            )
        )
        // "测试 标题" (5) + "你好世界123" (7) + "待办A" (3) = 15
        assertEquals(15, KnowledgeGraphEngine.countNoteCharacters(note))
    }
}
