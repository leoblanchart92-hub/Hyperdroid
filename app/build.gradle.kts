plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.hyperdroid"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hyperdroid"
        minSdk = 29
        targetSdk = 35
        versionCode = 5
        versionName = "1.3.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/hyperdroid-release.p12")
            storePassword = (project.findProperty("HYPERDROID_STORE_PASSWORD") as? String) ?: "hyperdroid"
            keyAlias = (project.findProperty("HYPERDROID_KEY_ALIAS") as? String) ?: "hyperdroid"
            keyPassword = (project.findProperty("HYPERDROID_KEY_PASSWORD") as? String) ?: "hyperdroid"
            storeType = "PKCS12"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs["release"]
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // AndroidX BOM pins Compose + Material3 + icons to a coherent set.
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")

    // Coroutines for IO work (device detection, update download).
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Real virtualization engine: XZ decompression for Termux Packages index
    // and .deb payloads (public domain, pure JVM).
    implementation("org.tukaani.xz:xz:1.9")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
