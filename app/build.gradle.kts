plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.daunpos.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.daunpos.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 27
        versionName = "2.13.0"

        // Distribusi APK langsung (sebelum Play Store) wajib aktivasi kode lisensi.
        // Build untuk Play Store: ./gradlew assembleRelease -PdaunposPlayBuild=true
        val playBuild = (project.findProperty("daunposPlayBuild") as String?)?.toBoolean() == true
        buildConfigField("boolean", "LICENSE_REQUIRED", (!playBuild).toString())
        buildConfigField("String", "LICENSE_SERVER_URL", "\"https://dl.asridigital.com\"")
    }

    signingConfigs {
        // Keystore tidak di-commit ke repo (lihat .gitignore).
        // Untuk rilis, sediakan keystore/daunpos-release.jks secara lokal atau via CI secret.
        val keystoreFile = rootProject.file("keystore/daunpos-release.jks")
        // Kredensial signing: env var (CI) atau file lokal keystore/signing.properties (di-gitignore).
        val signingProps = rootProject.file("keystore/signing.properties")
        val localCreds: Map<String, String> = if (signingProps.exists()) {
            signingProps.readLines()
                .filter { it.contains('=') && !it.startsWith("#") }
                .associate {
                    val idx = it.indexOf('=')
                    it.substring(0, idx).trim() to it.substring(idx + 1).trim()
                }
        } else emptyMap()
        val releaseStorePassword = System.getenv("DAUNPOS_STORE_PASSWORD")
            ?: localCreds["storePassword"]
        val releaseKeyAlias = System.getenv("DAUNPOS_KEY_ALIAS")
            ?: localCreds["keyAlias"]
        val releaseKeyPassword = System.getenv("DAUNPOS_KEY_PASSWORD")
            ?: localCreds["keyPassword"]
        if (keystoreFile.exists() &&
            !releaseStorePassword.isNullOrBlank() &&
            !releaseKeyAlias.isNullOrBlank() &&
            !releaseKeyPassword.isNullOrBlank()
        ) {
            create("release") {
                storeFile = keystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        } else {
            logger.warn("Release signing is not configured. Set DAUNPOS_STORE_PASSWORD, DAUNPOS_KEY_ALIAS, and DAUNPOS_KEY_PASSWORD to produce a signed release APK.")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))

    // Room persistence
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("androidx.compose.ui:ui-text-google-fonts")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("com.android.billingclient:billing:8.0.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
