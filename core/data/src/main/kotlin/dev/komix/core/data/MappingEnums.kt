package dev.komix.core.data

internal inline fun <reified T : Enum<T>> enumValue(raw: String, label: String): T =
    enumValues<T>().firstOrNull { it.name == raw }
        ?: throw IllegalArgumentException("Unknown $label: $raw")
