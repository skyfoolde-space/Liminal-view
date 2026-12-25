plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.media"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":render-core"))
    implementation(project(":render-gl"))
}
