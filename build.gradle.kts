plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.kover)
}

dependencies {
    kover(project(":app"))
    kover(project(":core:data"))
    kover(project(":core:model"))
    kover(project(":render"))
    kover(project(":scaffold"))
}

kover {
    reports {
        filters {
            excludes {
                classes("dev.komix.scaffold.GeneratedScaffoldModels*")
            }
        }
        verify {
            rule {
                minBound(40)
            }
        }
    }
}

tasks.named("check") {
    dependsOn("koverVerify")
}
