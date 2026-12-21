import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signing credentials live outside version control (keystore.properties is git-ignored).
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}
val hasSigning = keystorePropsFile.exists()

android {
    namespace = "com.mtgofa.muslim"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mtgofa.muslim"
        minSdk = 26
        targetSdk = 36
        versionCode = 71
        versionName = "1.0.69"
        vectorDrawables { useSupportLibrary = true }
        // auto-update source (GitHub Releases latest). Works for a PUBLIC repo without any
        // token; leave empty to disable. The release "name" must carry " (code N)".
        buildConfigField("String", "GITHUB_OWNER", "\"${project.findProperty("ghOwner") ?: ""}\"")
        buildConfigField("String", "GITHUB_REPO", "\"${project.findProperty("ghRepo") ?: ""}\"")
        // the 604 page fonts are downloaded once from this release tag (see tools/release.sh)
        buildConfigField("String", "MUSHAF_PACK_TAG", "\"${project.findProperty("mushafPackTag") ?: "mushaf-v1"}\"")
        resourceConfigurations += listOf("ar", "en")
    }

    signingConfigs {
        create("release") {
            if (hasSigning) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        // the release build (same R8) under another id, to hand to a tester next to the Play app
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }

    // content/ (adhkar, tasbeeh, reciters, muezzins) is bundled as assets and also served from
    // GitHub so the app can pick up edits without a release
    sourceSets["main"].assets.srcDir(rootProject.file("content"))
    // content/audio holds downloadable voices served from GitHub; keep them out of the APK
    androidResources { ignoreAssetsPatterns += "<dir>audio" }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "DebugProbesKt.bin",
            "kotlin-tooling-metadata.json"
        )
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.02"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-service:2.8.6")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    // the Play rating sheet shown inside the app (does nothing on copies not installed from Play)
    implementation("com.google.android.play:review:2.0.2")
}
