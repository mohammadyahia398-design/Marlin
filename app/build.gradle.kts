plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.marlin.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.marlin.app"
        minSdk = 36
        targetSdk = 36
        // Grows with every Actions run, so each APK counts as newer.
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = build
        versionName = "0.338.$build"
    }

    // A fixed test key: every build has the same signature, so updates install in place.
    // Public on purpose and for debug builds only; the release key will live in GitHub Secrets.
    signingConfigs {
        getByName("debug") {
            storeFile = file("marlin-debug.p12")
            storeType = "pkcs12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.input:input-motionprediction:1.0.0")
    implementation("com.composables:icons-lucide-android:2.2.1")
    // Blur and liquid glass (Apache 2.0). 1.0.0 matches Compose 1.9 and Kotlin 2.2.
    implementation("io.github.kyant0:backdrop:1.0.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
}
