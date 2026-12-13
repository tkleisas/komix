package dev.komix.core.data

import dev.komix.core.model.ComicProject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Portable `.komix` archive v1: manifest + project JSON, assets later. */
object ProjectArchive {
    const val FORMAT_VERSION: Int = 1
    private const val MANIFEST_ENTRY = "manifest.json"
    private const val PROJECT_ENTRY = "project.json"
    private const val MAX_ARCHIVE_BYTES = 64L * 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = false
        prettyPrint = true
    }

    fun encode(project: ComicProject, appVersion: String): ByteArray {
        val projectJson = ProjectCodec.encode(project)
        val manifest = Manifest(
            format = "komix",
            formatVersion = FORMAT_VERSION,
            appVersion = appVersion,
            projectSchemaVersion = ProjectCodec.SCHEMA_VERSION
        )
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(PROJECT_ENTRY))
            zip.write(projectJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return output.toByteArray()
    }

    fun decode(bytes: ByteArray): ComicProject {
        require(bytes.size <= MAX_ARCHIVE_BYTES) { "Archive is too large" }
        val entries = readEntries(bytes)
        val manifest = requireNotNull(entries.manifest) { "Archive has no manifest" }
        require(manifest.format == "komix") { "Not a Komix archive" }
        require(manifest.formatVersion == FORMAT_VERSION) {
            "Unsupported archive format ${manifest.formatVersion}"
        }
        require(manifest.projectSchemaVersion == ProjectCodec.SCHEMA_VERSION) {
            "Unsupported project schema ${manifest.projectSchemaVersion}"
        }
        return ProjectCodec.decode(
            requireNotNull(entries.projectJson) { "Archive has no project" }
        ).normalized()
    }

    private fun readEntries(bytes: ByteArray): ArchiveEntries {
        val entries = ArchiveEntries()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            var entryCount = 0
            while (entry != null) {
                entryCount++
                require(entryCount <= 2) { "Archive contains unexpected entries" }
                readEntry(zip, entry, entries)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun readEntry(zip: ZipInputStream, entry: ZipEntry, entries: ArchiveEntries) {
        val entryBytes = zip.readCurrentEntry()
        when (entry.name) {
            MANIFEST_ENTRY -> {
                require(entries.manifest == null) { "Duplicate manifest entry" }
                entries.manifest = json.decodeFromString<Manifest>(
                    entryBytes.toString(Charsets.UTF_8)
                )
            }

            PROJECT_ENTRY -> {
                require(entries.projectJson == null) { "Duplicate project entry" }
                entries.projectJson = entryBytes.toString(Charsets.UTF_8)
            }

            else -> require(false) { "Unexpected archive entry: ${entry.name}" }
        }
    }

    private fun ZipInputStream.readCurrentEntry(): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            require(total <= MAX_ENTRY_BYTES) { "Archive entry is too large" }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private class ArchiveEntries(var manifest: Manifest? = null, var projectJson: String? = null)

    @Serializable
    private data class Manifest(
        val format: String,
        val formatVersion: Int,
        val appVersion: String,
        val projectSchemaVersion: Int
    )

    private const val BUFFER_SIZE = 8 * 1024
}
