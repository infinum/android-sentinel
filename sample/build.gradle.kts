@Suppress("UNCHECKED_CAST")
val buildConfig = extra["buildConfig"] as Map<String, Any>

@Suppress("UNCHECKED_CAST")
val releaseConfig = extra["releaseConfig"] as Map<String, Any>

plugins {
    id("com.android.application")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    compileSdk = buildConfig["compileSdk"] as Int
    buildToolsVersion = buildConfig["buildTools"] as String

    defaultConfig {
        applicationId = releaseConfig["group"] as String
        applicationIdSuffix = ".sample"
        minSdk = buildConfig["minSdk"] as Int
        targetSdk = buildConfig["targetSdk"] as Int
        versionCode = releaseConfig["versionCode"] as Int
        versionName = releaseConfig["version"] as String
    }

    signingConfigs {
        create("dummy") {
            storeFile = file("dummy.jks")
            storePassword = "dummydummy"
            keyAlias = "dummy"
            keyPassword = "dummydummy"
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("dummy")
        }
    }

    namespace = "com.infinum.sentinel.sample"

    buildFeatures {
        viewBinding = true
        compose = true
    }

    testOptions {
        unitTests {
            // Compose Preview tooling needs compiled resources to resolve layouts and theme attributes.
            isIncludeAndroidResources = true
        }
    }

    kotlin {
        jvmToolchain(11)
    }

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(11))
        }
    }

}

dependencies {
    implementation(libs.kotlin.core)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.crypto)
    implementation(libs.material)
    implementation(libs.timber)
    implementation(libs.coroutines)

    // OkHttp for testing network emulator
    implementation(libs.okhttp)

    // Compose screen used to exercise Sentinel's Compose annotation-target resolution.
    implementation(platform(libs.compose.bom))
    implementation(libs.bundles.compose)
    // ui-tooling is what puts ui-tooling-data on the runtime classpath, which is what lets
    // Sentinel read composable source locations. Without it annotations still work, but with
    // no file:line.
    debugImplementation(libs.compose.ui.tooling)

//    debugImplementation(libs.library)
//    releaseImplementation(libs.librarynoop)

    debugImplementation(project(":sentinel"))
    releaseImplementation(project(":sentinel-no-op"))

//    debugImplementation(libs.bundles.tools)
//    releaseImplementation(libs.toolnetworkemulatorokhttpnoop)

    debugImplementation(project(":tool-appgallery"))
    debugImplementation(project(":tool-chucker"))
    debugImplementation(project(":tool-collar"))
    debugImplementation(project(":tool-dbinspector"))
    debugImplementation(project(":tool-googleplay"))
    debugImplementation(project(":tool-leakcanary"))
    debugImplementation(project(":tool-networkemulator-okhttp"))
    releaseImplementation(project(":tool-networkemulator-okhttp-no-op"))
    debugImplementation(project(":tool-networkproxy-okhttp"))
    releaseImplementation(project(":tool-networkproxy-okhttp-no-op"))
    debugImplementation(project(":tool-timber"))
    debugImplementation(project(":tool-deeplinks"))

    debugImplementation(project(":tool-showkase"))
    releaseImplementation(project(":tool-showkase-no-op"))

    debugImplementation(libs.showkase)
    debugImplementation(libs.compose.material)
    // Showkase draws `Icons.Filled` in its app bar. Since material 1.12 no longer brings the
    // icons artifact in transitively, the browser crashes with NoClassDefFoundError without it.
    debugImplementation(libs.compose.material.icons.core)

    // Variant-scoped on purpose. The project-wide `ksp` configuration would run the
    // processor for release, where the browser runtime does not exist.
    kspDebug(libs.showkase.processor)
}
