plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.wink.sealhome"
    compileSdk = 36
        buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.wink.sealhome"
        minSdk = 24
        targetSdk = 36
        versionCode = 17
        versionName = "1.15"
    }

    signingConfigs {
        create("release") {
            storeFile = file("sealhome.jks")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    implementation(libs.appcompat)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
