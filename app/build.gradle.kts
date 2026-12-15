import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The release key is not in this repository. CI writes it from an Actions secret and passes
// its path and passwords in the environment.
// One place for the version: version.properties holds the base, the CI run number is the build.
val baseVersion: String = Properties().apply {
    val f = rootProject.file("version.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}.getProperty("base") ?: "0.1"

val ksPath: String? = System.getenv("RELEASE_KEYSTORE_PATH")
val ksPass: String? = System.getenv("RELEASE_STORE_PASSWORD")
val kAlias: String? = System.getenv("RELEASE_KEY_ALIAS")
val kPass: String? = System.getenv("RELEASE_KEY_PASSWORD")
val keyReady: Boolean = !ksPath.isNullOrBlank() && !ksPass.isNullOrBlank() &&
        !kAlias.isNullOrBlank() && !kPass.isNullOrBlank() && file(ksPath!!).isFile

fun env(name: String): String = (System.getenv(name) ?: "").trim()

// Firebase config lives in firebase.properties (public by design: it ships inside every APK).
// A CI variable or secret of the same name wins when it is set.
val fbProps = Properties()
val fbFile = rootProject.file("firebase.properties")
if (fbFile.exists()) fbFile.inputStream().use { fbProps.load(it) }

fun cfg(name: String): String {
    val fromEnv = env(name)
    return if (fromEnv.isNotEmpty()) fromEnv else (fbProps.getProperty(name) ?: "").trim()
}

android {
    namespace = "com.hero3mk.playzo"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.hero3mk.playzo"
        minSdk = 24
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1)
        versionName = "$baseVersion.$versionCode"
        buildConfigField("String", "FB_API_KEY", "\"${cfg("FB_API_KEY")}\"")
        buildConfigField("String", "FB_APP_ID", "\"${cfg("FB_APP_ID")}\"")
        buildConfigField("String", "FB_PROJECT_ID", "\"${cfg("FB_PROJECT_ID")}\"")
        buildConfigField("String", "FB_DB_URL", "\"${cfg("FB_DB_URL")}\"")
        // Created by Firebase when the Google provider is enabled. Empty means the account row
        // says so instead of offering a button that cannot work.
        buildConfigField("String", "FB_WEB_CLIENT_ID", "\"${cfg("FB_WEB_CLIENT_ID")}\"")
    }

    signingConfigs {
        if (keyReady) {
            create("release") {
                storeFile = file(ksPath!!)
                storePassword = ksPass
                keyAlias = kAlias
                keyPassword = kPass
            }
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            if (keyReady) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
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

// The database rules are the only authority this app has, so a unit test pins them. Hand the
// test task the file's real path instead of depending on the directory it happens to run in.
tasks.withType<Test>().configureEach {
    systemProperty("playzo.rules", rootProject.file("firebase-rules.json").absolutePath)
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material:material-ripple")
    implementation("androidx.compose.material3:material3")
    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    testImplementation("junit:junit:4.13.2")
    // Off-device rendering: Robolectric draws the composables on the JVM in native graphics mode,
    // so a screen can be looked at in CI without a phone or an emulator.
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core-ktx:1.5.0")
    testImplementation("androidx.test.ext:junit:1.1.5")
    testImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
