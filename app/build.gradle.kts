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
        versionCode = 2
        versionName = "0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    testOptions.unitTests.isIncludeAndroidResources = true
}

// Run host UI tests on API 35 with JDK 17. Keep the runtime in Gradle's verified cache.
val hostRuntime = configurations.create("hostRuntime") { isTransitive = false }
val installHostRuntime = tasks.register<Sync>("installHostRuntime") {
    from(hostRuntime)
    into(layout.buildDirectory.dir("host-android"))
}
tasks.withType<Test>().configureEach {
    dependsOn(installHostRuntime)
    maxHeapSize = "2g"
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", layout.buildDirectory.dir("host-android").get().asFile.path)
}

dependencies {
    hostRuntime(libs.android.host)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.test)
    testImplementation(libs.test.core)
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
    implementation(libs.camera.core)
    implementation(libs.coroutines.android)
    implementation(libs.compose.material3)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.exif)
    testImplementation(libs.coroutines.test)
}
