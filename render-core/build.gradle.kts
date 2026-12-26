plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.render_core"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    testImplementation(libs.junit)
}
