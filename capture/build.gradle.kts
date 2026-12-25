plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.capture"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":render-core"))
}
