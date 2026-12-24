// Top-level build. Kotlin, no external libs (subject rule).
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.example.ft_hangouts"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.ft_hangouts"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    // AGP 8 toolchains expect Java 17 bytecode from Kotlin.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
dependencies { }
