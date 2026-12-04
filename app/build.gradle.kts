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

android {
    namespace = "com.example.rio_player"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.krix.rioplayer"
        minSdk = 31
        targetSdk = 37
        versionCode = 23
        versionName = "0.2.9"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "ADMIN_ACCESS_PASSWORD", "\"$adminPass\"")
        buildConfigField("String", "MICH_THEME_PASSWORD", "\"$michPass\"")
        buildConfigField("String", "TITO_THEME_PASSWORD", "\"$titoPass\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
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