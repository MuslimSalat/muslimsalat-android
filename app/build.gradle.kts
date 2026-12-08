import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Meta glasses, testers only (apps/meta-glasses). Without -Pglasses nothing of it is compiled or packaged.
//   -Pglasses=developer        testers switch on Developer Mode in the Meta AI app
//   -Pglasses=release-channel  testers invited in Meta's developer center; reads the app id and token kept outside git
val glasses = providers.gradleProperty("glasses").orNull
require(glasses == null || glasses == "developer" || glasses == "release-channel") { "glasses must be developer or release-channel" }
val glassesDir = file("../../meta-glasses")
// Set by ../meta-glasses/android/play-bundle.sh, for a testers' bundle under the 10 MB a browser upload takes.
val smallRes = if (glasses != null) providers.gradleProperty("glassesSmallRes").orNull else null
val metaApp = Properties().apply {
    if (glasses == "release-channel") File(glassesDir, "meta-app.local.properties").inputStream().use { load(it) }
}

android {
    namespace = "com.muslimsalat.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.muslimsalat.app"
        minSdk = 26
        targetSdk = 36
        // The Wear OS app shares this package in one Play listing and numbers from 200000000.
        versionCode = 4
        versionName = "1.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // For testing against a local server or fixture: -PapiBase=http://10.0.2.2:8080 -PappsUrl=...
        val apiBase = (project.findProperty("apiBase") as String?) ?: "https://muslimsalat.com"
        buildConfigField("String", "API_BASE", "\"$apiBase\"")
        buildConfigField("String", "APPS_URL", "\"${(project.findProperty("appsUrl") as String?) ?: "$apiBase/api/apps.json"}\"")
        // In-app purchase tips (SPEC section 8).
        buildConfigField("boolean", "SUPPORT_ENABLED", "true")
        if (glasses != null) {
            minSdk = 29 // Meta's toolkit needs Android 10
            resValue("string", "mwdat_application_id", metaApp.getProperty("META_APP_ID") ?: "0")
            resValue("string", "mwdat_client_token", metaApp.getProperty("CLIENT_TOKEN") ?: "0")
            // Play takes each version code once: a testers' upload names its own, and its name marks it.
            providers.gradleProperty("glassesVersionCode").orNull?.let { versionCode = it.toInt() }
            versionName = "$versionName-glasses"
            if (smallRes != null) ndk { abiFilters += "arm64-v8a" }
        }
    }

    sourceSets {
        getByName("main").java.srcDir(if (glasses != null) File(glassesDir, "android/phone-app/java") else file("src/noglasses/java"))
        if (glasses != null) listOf("debug", "release").forEach { getByName(it).manifest.srcFile(File(glassesDir, "android/phone-app/AndroidManifest.xml")) }
        if (smallRes != null) getByName("release").res.srcDir(smallRes) // overrides main's adhan audio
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
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.android.billingclient:billing-ktx:8.0.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")
    if (glasses != null) implementation(project(":glasses-dat"))

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")

    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// The small testers' bundle also leaves out R8's map (a third of what is left); it stays in build/outputs/mapping.
if (smallRes != null) tasks.matching { it.name == "packageReleaseBundle" }.configureEach {
    doFirst {
        val map = layout.buildDirectory.file("outputs/mapping/release/mapping.txt").get().asFile
        map.copyTo(File(map.parentFile, "mapping-full.txt"), overwrite = true)
        map.writeText("")
    }
}
