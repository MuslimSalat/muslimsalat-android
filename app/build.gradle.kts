import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.muslimsalat.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.muslimsalat.app"
        minSdk = 26
        targetSdk = 36
        // The Wear OS app shares this package in one Play listing and numbers from 200000000.
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // For testing against a local server or fixture: -PapiBase=http://10.0.2.2:8080 -PappsUrl=...
        val apiBase = (project.findProperty("apiBase") as String?) ?: "https://muslimsalat.com"
        buildConfigField("String", "API_BASE", "\"$apiBase\"")
        buildConfigField("String", "APPS_URL", "\"${(project.findProperty("appsUrl") as String?) ?: "$apiBase/api/apps.json"}\"")
        // In-app purchase tips (SPEC section 8).
        buildConfigField("boolean", "SUPPORT_ENABLED", "true")
    }

    // The user holds the upload key, which is outside the repository. It is the same upload key as the
    // Global Quran apps (Play App Signing allows one upload key for several apps). The first of these
    // files that exists describes it (storeFile as a full path, storePassword, keyAlias, keyPassword).
    // Without any of them the release build is simply unsigned.
    val keystoreProps = Properties().apply {
        listOf(".muslimsalat-signing", ".globalquran-signing")
            .map { File(System.getProperty("user.home"), "$it/keystore.properties") }
            .firstOrNull { it.exists() }
            ?.inputStream()?.use { load(it) }
    }
    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) create("upload") {
            storeFile = file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            signingConfigs.findByName("upload")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Offers the app's languages in Android's per-app language settings.
        generateLocaleConfig = true
    }
    // The instrumented tests read the same saved API answers as the unit tests.
    sourceSets { getByName("androidTest") { assets.srcDir("src/test/resources") } }
    testOptions { animationsDisabled = true }
    // Languages carry the website's words where they fit; the rest reads in English.
    // No fragments are used, so the Fragment version check for activity results does not apply.
    lint { disable += listOf("MissingTranslation", "InvalidFragmentVersionForActivityResult") }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.android.billingclient:billing-ktx:8.0.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")

    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

