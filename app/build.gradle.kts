plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "de.waehrungsrechner"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.waehrungsrechner"
        minSdk = 26
        targetSdk = 36
        versionCode = 108
        versionName = "2.07"
    }

    // github = mit freiwilliger Bitcoin-Spende (direkte APK)
    // play   = ohne Spendenbereich (Google-Play-Zahlungsrichtlinie)
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "DONATIONS", "true")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "DONATIONS", "false")
        }
    }

    // Release-Signatur: Schlüssel kommt aus GitHub-Secrets (siehe README, Abschnitt „Signieren“).
    // Ohne Secrets wird wie bisher mit dem Debug-Schlüssel signiert – nur zum Testen, nicht für Google Play.
    val releaseKeystore = System.getenv("VC_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("VC_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VC_KEY_ALIAS")
                keyPassword = System.getenv("VC_KEY_PASSWORD")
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
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        // Android-Methoden in Unit-Tests liefern Standardwerte statt Fehler
        unitTests.isReturnDefaultValues = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// APK-Dateiname: ValutaCheck-<Version>-<Variante>-release.apk
base {
    archivesName.set("ValutaCheck-" + android.defaultConfig.versionName)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
