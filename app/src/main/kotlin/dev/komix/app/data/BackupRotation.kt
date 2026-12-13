package dev.komix.app.data

/** A backup document as reported by a storage provider. */
data class BackupEntry(val name: String, val lastModified: Long, val documentId: String)

/** Pure backup-retention policy shared by local and SAF backups. */
object BackupRotation {
    const val MAX_BACKUPS = 5

    fun stale(entries: List<BackupEntry>, maxBackups: Int = MAX_BACKUPS): List<BackupEntry> {
        require(maxBackups > 0) { "Backup limit must be positive" }
        return entries
            .filter { it.name.endsWith(".komix") }
            .sortedByDescending { it.lastModified }
            .drop(maxBackups)
    }

    fun newest(entries: List<BackupEntry>): BackupEntry? = entries
        .filter { it.name.endsWith(".komix") }
        .maxByOrNull { it.lastModified }
}
