plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.freehand.autogenmobile"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.freehand.autogenmobile"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0-integrated"
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.appcompat:appcompat:1.7.0") }
