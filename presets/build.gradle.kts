plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.presets"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":render-core"))
}
