plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.media"
    compileSdk = 36
    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(project(":render-core"))
    implementation(project(":render-gl"))
    implementation(libs.coroutines.android)
    implementation(libs.exif)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.core)
    androidTestImplementation(libs.test.androidJunit)
    testImplementation(libs.coroutines.test)
}
