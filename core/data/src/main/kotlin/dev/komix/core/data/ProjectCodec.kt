package dev.komix.core.data

import dev.komix.core.model.ComicProject
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Versioned JSON codec for the walking-skeleton project store. */
object ProjectCodec {
    const val SCHEMA_VERSION: Int = 1

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = false
        prettyPrint = true
    }

    fun encode(project: ComicProject): String = json.encodeToString(project.toDto())

    fun decode(text: String): ComicProject {
        val dto = json.decodeFromString<ProjectDto>(text)
        require(dto.schemaVersion == SCHEMA_VERSION) {
            "Unsupported project schema ${dto.schemaVersion}; expected $SCHEMA_VERSION"
        }
        return dto.toDomain()
    }
}
