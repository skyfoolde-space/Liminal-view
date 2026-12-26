plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.library)
}

android {
    namespace = "com.foundfootage.projects"
    compileSdk = 36
    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    ksp(libs.room.compiler)
    implementation(project(":render-core"))
    implementation(project(":presets"))
    implementation(libs.room.runtime)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.core)
    androidTestImplementation(libs.test.androidJunit)
    testImplementation(libs.coroutines.test)
}
