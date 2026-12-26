plugins {
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.application) apply false
    alias(libs.plugins.library) apply false
    alias(libs.plugins.compose) apply false
}

subprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}
