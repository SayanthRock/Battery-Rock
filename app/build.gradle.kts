plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.sayanthrock.batteryrock"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.sayanthrock.batteryrock"
        minSdk = 29
        targetSdk = 35
        versionCode = 30
        versionName = "2.0.10"
    }

    buildTypes {
        release {
            // No release keystore is stored in this repository. The release
            // build type is signed with the debug key so CI can produce an
            // installable test APK; the owner must add a real keystore
            // (GitHub Secrets) before publishing anywhere.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // The rewritten app lives in src/main/kotlin. The old src/main/java
    // tree is excluded from compilation until its files are deleted from
    // the repository (the GitHub App used for this rewrite has no
    // workflows permission, so the one-time cleanup workflow that deletes
    // the old tree cannot be pushed yet).
    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src/main/kotlin"))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // LSPosed/Xposed API stubs: compile-time only, never packaged.
    // The real classes are provided by LSPosed at runtime.
    compileOnly(project(":xposed-api"))
}
