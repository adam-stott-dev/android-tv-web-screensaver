plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// CI passes these; local builds get a dev version.
val appVersion = (findProperty("appVersion") as String?)?.removePrefix("v") ?: "0.0.0-dev"
val appVersionCode = (findProperty("appVersionCode") as String?)?.toInt() ?: 1

// Where installed copies look for updates. Forks can build with -PupdateRepo=owner/repo.
val updateRepo = (findProperty("updateRepo") as String?) ?: "adam-stott-dev/android-tv-web-screensaver"

// Release signing comes from environment variables, so the key never lives in the repo.
val keystorePath: String? = System.getenv("SIGNING_KEYSTORE_PATH")

android {
    namespace = "io.github.adamstottdev.webscreensaver"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.adamstottdev.webscreensaver"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
        buildConfigField("String", "UPDATE_OWNER", "\"${updateRepo.substringBefore('/')}\"")
        buildConfigField("String", "UPDATE_REPO", "\"${updateRepo.substringAfter('/')}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SIGNING_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            // Installs next to the release build, and doesn't try to update itself.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // TVs don't use Play's target SDK rules, and the app has no translations yet.
        disable += setOf("MissingTranslation")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("io.github.adam-stott-dev:android-app-auto-update:1.1.1")
}
