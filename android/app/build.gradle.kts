plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val configuredApiBaseUrl = providers.gradleProperty("apiBaseUrl")
    .orElse("http://10.0.2.2:8000/api/v1/")
    .get()
    .replace("\"", "\\\"")
val configuredReleaseApiBaseUrl = providers.gradleProperty("releaseApiBaseUrl")
    .orElse("https://delivery.vexel.pk/api/v1/")
    .get()
    .replace("\"", "\\\"")

val releaseKeystorePath = providers.gradleProperty("releaseStoreFile")
    .orElse(System.getenv("DELIVERY_RELEASE_KEYSTORE") ?: "")
    .get()
val releaseKeystorePassword = providers.gradleProperty("releaseStorePassword")
    .orElse(System.getenv("DELIVERY_RELEASE_STORE_PASSWORD") ?: "")
    .get()
val releaseKeyAlias = providers.gradleProperty("releaseKeyAlias")
    .orElse(System.getenv("DELIVERY_RELEASE_KEY_ALIAS") ?: "delivery-internal")
    .get()
val releaseKeyPassword = providers.gradleProperty("releaseKeyPassword")
    .orElse(System.getenv("DELIVERY_RELEASE_KEY_PASSWORD") ?: releaseKeystorePassword)
    .get()
val hasLocalReleaseSigning = releaseKeystorePath.isNotBlank() && releaseKeystorePassword.isNotBlank()

android { namespace = "com.example.homedelivery"; compileSdk = 36
    defaultConfig { applicationId = "com.example.homedelivery"; minSdk = 26; targetSdk = 36; versionCode = 1; versionName = "0.1.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"; vectorDrawables { useSupportLibrary = true } }
    buildFeatures { compose = true; buildConfig = true }
    signingConfigs {
        if (hasLocalReleaseSigning) {
            create("localRelease") {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            buildConfigField("String", "API_BASE_URL", "\"$configuredReleaseApiBaseUrl\"")
            if (hasLocalReleaseSigning) signingConfig = signingConfigs.getByName("localRelease")
        }
        debug { buildConfigField("String", "API_BASE_URL", "\"$configuredApiBaseUrl\"") }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coil.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui)
}
