plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "org.aether.browser"
    compileSdk = 37
    defaultConfig {
        applicationId = "org.aether.browser"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildTypes { release { isMinifyEnabled = false } }
}
dependencies {
    // Nightly is pinned only for the initial integration spike; validate Stable before release.
    implementation("org.mozilla.geckoview:geckoview-nightly:162.0.20261118215316")
}
