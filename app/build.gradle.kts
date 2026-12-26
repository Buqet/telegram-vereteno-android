plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android { namespace = "com.buqet.vereteno"; compileSdk = 35
    defaultConfig { applicationId = "com.buqet.vereteno"; minSdk = 26; targetSdk = 35; versionCode = 3; versionName = "0.2.1" }
    buildFeatures { compose = true; prefab = true }
    packaging { jniLibs { useLegacyPackaging = false } }
    signingConfigs {
        if (System.getenv("VERETENO_KEYSTORE") != null) {
            create("release") {
                storeFile = file(System.getenv("VERETENO_KEYSTORE"))
                storePassword = System.getenv("VERETENO_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VERETENO_KEY_ALIAS") ?: "vereteno"
                keyPassword = System.getenv("VERETENO_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            if (System.getenv("VERETENO_KEYSTORE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

tasks.register("buildRust", Exec::class) {
    workingDir("../native")
    commandLine("bash", "-lc", "cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 -o ../app/src/main/jniLibs build --release")
}

tasks.named("preBuild") { dependsOn("buildRust") }
