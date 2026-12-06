plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.msginbox"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.msginbox"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // 毎回同じ鍵で署名する（これがないとビルドごとに鍵が変わり、上書き更新できない）
    signingConfigs {
        create("peekbox") {
            storeFile = file("peekbox.keystore")
            storePassword = "peekbox123"
            keyAlias = "peekbox"
            keyPassword = "peekbox123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("peekbox")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("peekbox")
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
