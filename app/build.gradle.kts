plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "app.tid"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.tid"
        minSdk = 26
        targetSdk = 35
        // Set by the GitHub Actions build from GitVersion (-PversionName=1.2.3 -PversionCode=10203).
        // versionCode = major*10000 + minor*100 + patch, so it always grows with the version.
        // Local builds fall back to a placeholder.
        versionName = providers.gradleProperty("versionName").getOrElse("0.0.0-local")
        versionCode = providers.gradleProperty("versionCode").getOrElse("1").toInt()
    }

    // Release signing. The keystore and passwords live OUTSIDE the repo, in ~/.gradle/gradle.properties:
    //   TID_KEYSTORE, TID_KEYSTORE_PASSWORD, TID_KEY_ALIAS, TID_KEY_PASSWORD
    // Without them the release build is simply unsigned.
    val keystorePath = providers.gradleProperty("TID_KEYSTORE").orNull
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.gradleProperty("TID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("TID_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("TID_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.appcompat:appcompat:1.7.1") // per-app language on Android < 13
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    testImplementation("junit:junit:4.13.2")
}
