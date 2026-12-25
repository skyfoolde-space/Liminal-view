plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "com.foundfootage.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.foundfootage.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":capture"))
    implementation(project(":media"))
    implementation(project(":projects"))
    implementation(project(":presets"))
    implementation(project(":render-core"))
    implementation(project(":render-gl"))

    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.androidJunit)
    androidTestImplementation(libs.compose.test)
}
