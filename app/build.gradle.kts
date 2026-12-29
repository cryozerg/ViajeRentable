import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun firebaseValue(key: String): String = localProperties.getProperty(key, "")
fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerAdUnitId = "ca-app-pub-3940256099942544/6300978111"
val admobAppId = firebaseValue("ADMOB_APP_ID").ifBlank { testAdmobAppId }
val admobBannerAdUnitId = firebaseValue("ADMOB_BANNER_AD_UNIT_ID").ifBlank { testBannerAdUnitId }
val adsEnabled = firebaseValue("ADMOB_APP_ID").isNotBlank() && firebaseValue("ADMOB_BANNER_AD_UNIT_ID").isNotBlank()

val keystoreProperties = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.cryozerg.viajerentable"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cryozerg.viajerentable"
        minSdk = 26
        targetSdk = 36
        versionCode = 12
        versionName = "1.5.2"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        buildConfigField("String", "PRIVACY_POLICY_URL", quoted(firebaseValue("PRIVACY_POLICY_URL")))
        buildConfigField("String", "TERMS_URL", quoted(firebaseValue("TERMS_URL")))

    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("Boolean", "ADS_ENABLED", "true")
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", quoted(testBannerAdUnitId))
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("Boolean", "ADS_ENABLED", adsEnabled.toString())
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", quoted(admobBannerAdUnitId))
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    lint {
        // Objetivo: dispositivos Android ARM (no ChromeOS/x86)
        disable += listOf("GradleDependency", "ChromeOsAbiSupport")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
