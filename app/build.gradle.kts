import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.oro"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.oro"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        ndk {
            // x86_64 is kept for emulator use; release artifacts may drop it.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    // Real release signing is configured via environment variables or Gradle
    // properties (never committed):
    //   ORO_KEYSTORE_FILE / ORO_KEYSTORE_PASSWORD / ORO_KEY_ALIAS / ORO_KEY_PASSWORD
    // Create a keystore once with:
    //   keytool -genkeypair -v -keystore oro-release.jks -alias oro-release \
    //     -keyalg RSA -keysize 4096 -validity 10000
    val releaseStorePath = System.getenv("ORO_KEYSTORE_FILE")
        ?: (project.findProperty("oro.keystoreFile") as String?)

    signingConfigs {
        if (releaseStorePath != null) {
            create("release") {
                storeFile = file(releaseStorePath)
                storePassword = System.getenv("ORO_KEYSTORE_PASSWORD")
                    ?: (project.findProperty("oro.keystorePassword") as String?)
                keyAlias = System.getenv("ORO_KEY_ALIAS")
                    ?: (project.findProperty("oro.keyAlias") as String?)
                    ?: "oro-release"
                keyPassword = System.getenv("ORO_KEY_PASSWORD")
                    ?: (project.findProperty("oro.keyPassword") as String?)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Falls back to the debug key ONLY for local testing when no
            // keystore is configured. Never distribute a debug-signed release:
            // the shared AOSP debug key would let anyone ship an APK that
            // installs as an update over a user's ORO.
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // int8 ONNX barely compresses; uncompressed assets load much faster.
        noCompress += "onnx"
    }

    dependenciesInfo {
        // Drop the Google-encrypted dependency block from APK/AAB: nothing in
        // this app should be readable only by Google (also required for a
        // clean IzzyOnDroid scan, see issue #9).
        includeInApk = false
        includeInBundle = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(files("libs/sherpa-onnx-1.13.6.aar"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
