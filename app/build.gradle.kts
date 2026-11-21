plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// El APK de lanzamiento sale SIN firmar a propósito: la firma DonPinol la hace Work en el firmador central.

android {
    namespace = "com.donpinol.lecomatch"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.donpinol.lecomathgame"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.1"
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
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.11.0")
}
