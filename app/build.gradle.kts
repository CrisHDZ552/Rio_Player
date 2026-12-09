import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

val adminPass = localProperties.getProperty("ADMIN_PASSWORD") ?: "DEV_PASS"
val michPass = localProperties.getProperty("MICH_THEME_PASSWORD") ?: "DEV_PASS"
val titoPass = localProperties.getProperty("TITO_THEME_PASSWORD") ?: "DEV_PASS"
val joelPass = localProperties.getProperty("JOEL_THEME_PASSWORD") ?: "DEV_PASS"
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdmobRewardedId = "ca-app-pub-3940256099942544/5224354917"
val releaseAdmobAppId = localProperties.getProperty("ADMOB_APP_ID") ?: testAdmobAppId
val releaseAdmobRewardedId = localProperties.getProperty("ADMOB_REWARDED_AD_UNIT_ID") ?: testAdmobRewardedId

android {
    namespace = "com.example.rio_player"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.krix.rioplayer"
        minSdk = 31
        targetSdk = 37
        versionCode = 29
        versionName = "0.3.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "ADMIN_ACCESS_PASSWORD", "\"$adminPass\"")
        buildConfigField("String", "MICH_THEME_PASSWORD", "\"$michPass\"")
        buildConfigField("String", "TITO_THEME_PASSWORD", "\"$titoPass\"")
        buildConfigField("String", "JOEL_THEME_PASSWORD", "\"$joelPass\"")
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_REWARDED_AD_UNIT_ID", "\"$testAdmobRewardedId\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = releaseAdmobAppId
            buildConfigField("String", "ADMOB_REWARDED_AD_UNIT_ID", "\"$releaseAdmobRewardedId\"")
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            optimization {
                enable = true
            }
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.materialIconsExtended)
    implementation(libs.media3Exoplayer)
    implementation(libs.media3Session)
    implementation(libs.playServicesAuth)
    implementation(libs.playServicesAds)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}