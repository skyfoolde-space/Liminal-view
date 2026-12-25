plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.projects"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":render-core"))
    implementation(project(":presets"))
}
