plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.avatar1dev.remember"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.avatar1dev.remember"
        minSdk = 26
        targetSdk = 34
        versionCode = 13
        versionName = "0.2.1"
    }

    signingConfigs {
        create("release") {
            val storePath = System.getenv("KEYSTORE_PATH") ?: ""
            if (storePath.isNotEmpty()) {
                storeFile = file(storePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if ((System.getenv("KEYSTORE_PATH") ?: "").isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}
