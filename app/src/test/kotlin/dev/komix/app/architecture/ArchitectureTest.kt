package dev.komix.app.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.jupiter.api.Test

class ArchitectureTest {
    private val productionFiles = Konsist.scopeFromProject().files
        .filter { it.path.contains("/src/main/") }

    @Test
    fun `core model has no Android or app dependencies`() {
        productionFiles
            .filter { it.path.contains("/core/model/") }
            .assertFalse { file ->
                file.imports.any { import ->
                    import.name.startsWith("android.") ||
                        import.name.startsWith("dev.komix.app") ||
                        import.name.startsWith("dev.komix.render") ||
                        import.name.startsWith("dev.komix.scaffold")
                }
            }
    }

    @Test
    fun `core data does not depend on rendering or the app layer`() {
        productionFiles
            .filter { it.path.contains("/core/data/") }
            .assertFalse { file ->
                file.imports.any { import ->
                    import.name.startsWith("dev.komix.app") ||
                        import.name.startsWith("dev.komix.render") ||
                        import.name.startsWith("dev.komix.scaffold")
                }
            }
    }

    @Test
    fun `scaffold stays free of Android and app dependencies`() {
        productionFiles
            .filter { it.path.contains("/scaffold/") }
            .assertFalse { file ->
                file.imports.any { import ->
                    import.name.startsWith("android.") ||
                        import.name.startsWith("dev.komix.app") ||
                        import.name.startsWith("dev.komix.render")
                }
            }
    }

    @Test
    fun `render does not depend on the app layer`() {
        productionFiles
            .filter { it.path.contains("/render/") }
            .assertFalse { file ->
                file.imports.any { import -> import.name.startsWith("dev.komix.app") }
            }
    }

    @Test
    fun `production source has no test framework imports`() {
        productionFiles.assertFalse { file ->
            file.imports.any { import ->
                import.name.startsWith("org.junit") ||
                    import.name.startsWith("kotlin.test") ||
                    import.name.startsWith("io.kotest")
            }
        }
    }
}
