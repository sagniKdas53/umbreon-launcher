package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.FileBackup
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupFormatTest {

    @Test
    fun acceptsVersionOneFilesWithoutAFormatTag() {
        val json = JSONObject().put("version", 1).put("theme_mode", "DARK")
        assertEquals("DARK", SettingsRepository.migrate(json).getString("theme_mode"))
    }

    @Test
    fun acceptsCurrentFiles() {
        val json = JSONObject()
            .put("format", "umbreon-settings")
            .put("version", SettingsRepository.EXPORT_VERSION)
        assertEquals(SettingsRepository.EXPORT_VERSION, SettingsRepository.migrate(json).getInt("version"))
    }

    @Test
    fun rejectsOtherFiles() {
        assertThrows(IllegalArgumentException::class.java) {
            SettingsRepository.migrate(JSONObject().put("format", "something-else").put("version", 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SettingsRepository.migrate(JSONObject().put("theme_mode", "DARK"))
        }
    }

    @Test
    fun recoveryCopiesSortNewestFirstAndIncludeTheOldName() {
        val names = listOf(
            "umbreon-backup.partial.json",
            FileBackup.tempName(1_000L),
            FileBackup.tempName(5_000L),
            "umbreon-backup.json",
            "notes.json",
        )
        val copies = names.filter(FileBackup::isTempName).sortedByDescending(FileBackup::tempOrder)
        assertEquals(
            listOf(FileBackup.tempName(5_000L), FileBackup.tempName(1_000L), "umbreon-backup.partial.json"),
            copies,
        )
    }
}
