plugins { id("com.android.application") }

android {
    namespace = "com.hyperlicham.app"
    ndkVersion = "28.2.13676358"
    // Android 17 SDK is packaged as "platforms;android-37.0".
    // Specify its minor API version to avoid resolving missing "android-37".
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }
    defaultConfig {
        applicationId = "com.hyperlicham.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 35
        versionName = "0.7.9.1"
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_static") } }
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    buildTypes {
        getByName("release") {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        getByName("debug") { isDebuggable = true }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    // Extract native libraries before loading. This avoids dependence on
    // ZIP entry page alignment on Xiaomi/OEM firmware; ELF 16 KB alignment
    // is still verified by the build pipeline.
    packaging { jniLibs { useLegacyPackaging = true } }
}
dependencies { implementation("androidx.core:core:1.16.0") }
