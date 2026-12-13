package dev.komix.app.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BackupRotationTest {
    @Test
    fun `stale backups keep the newest five`() {
        val entries = (1..7).map { index ->
            BackupEntry("komix-$index.komix", index.toLong(), "doc-$index")
        }

        val stale = BackupRotation.stale(entries)

        assertEquals(listOf("doc-2", "doc-1"), stale.map { it.documentId })
    }

    @Test
    fun `non-archive documents are ignored`() {
        val entries = listOf(
            BackupEntry("notes.txt", 99, "notes"),
            BackupEntry("komix-1.komix", 1, "one")
        )

        assertEquals(
            emptyList<String>(),
            BackupRotation.stale(entries, maxBackups = 1).map { it.documentId }
        )
        assertEquals("one", BackupRotation.newest(entries)?.documentId)
    }

    @Test
    fun `saf provider zip suffix is recognised as a backup`() {
        val entries = listOf(
            BackupEntry("komix-2.komix.zip", 2, "two"),
            BackupEntry("komix-1.komix", 1, "one")
        )

        assertEquals("two", BackupRotation.newest(entries)?.documentId)
        assertEquals(emptyList<String>(), BackupRotation.stale(entries, maxBackups = 2).map { it.documentId })
    }

    @Test
    fun `newest returns null for an empty provider`() {
        assertNull(BackupRotation.newest(emptyList()))
    }
}
