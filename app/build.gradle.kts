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
        versionCode = 111
        versionName = "2.10"
    }

    // github = mit freiwilliger Bitcoin-Spende (direkte APK)
    // play   = ohne Spendenbereich (Google-Play-Zahlungsrichtlinie)
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "DONATIONS", "true")
            // Update-Hinweis: GitHub-Repository "besitzer/name" – in GitHub Actions automatisch das eigene Repo
            val updateRepo = System.getenv("VC_UPDATE_REPO") ?: System.getenv("GITHUB_REPOSITORY") ?: ""
            buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "DONATIONS", "false")
            buildConfigField("String", "UPDATE_REPO", "\"\"")   // Google Play aktualisiert selbst
        }
    }

    // Release-Signatur: Schlüssel kommt aus GitHub-Secrets (siehe README, Abschnitt „Signieren“).
    // Ohne Secrets wird wie bisher mit dem Debug-Schlüssel signiert – nur zum Testen, nicht für Google Play.
    // Zeilenumbrüche am Ende (häufig beim Einfügen von Secrets) werden entfernt.
    fun env(name: String) = System.getenv(name)?.trim { it == '\r' || it == '\n' }?.takeIf { it.isNotEmpty() }
    val releaseKeystore = env("VC_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                val storePw = env("VC_KEYSTORE_PASSWORD")
                storeFile = releaseKeystore
                storePassword = storePw
                keyAlias = env("VC_KEY_ALIAS")
                // PKCS12-Schlüsseldateien (Standard bei keytool ab Java 9) kennen kein eigenes
                // Schlüssel-Passwort: dann gilt das Keystore-Passwort (Workflow setzt VC_KEY_USE_STORE_PW).
                keyPassword = if (env("VC_KEY_USE_STORE_PW") == "true") storePw
                              else env("VC_KEY_PASSWORD") ?: storePw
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
