plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.render_gl"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":render-core"))
}
