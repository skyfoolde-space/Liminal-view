plugins {
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.capture"
    compileSdk = 36
    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(project(":render-core"))
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.lifecycle.runtime)
    implementation(libs.camera.video)
    implementation(libs.camera.view)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.core)
    androidTestImplementation(libs.test.androidJunit)
    testImplementation(libs.coroutines.test)
}
