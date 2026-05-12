import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun localProperty(name: String, defaultValue: String): String =
    localProperties.getProperty(name)?.takeIf { it.isNotBlank() } ?: defaultValue

android {
    namespace = "com.ssafy.anvi"
    compileSdk = 35

    val gitlabVersionCode = System.getenv("CI_PIPELINE_IID")?.toInt() ?: 1

    defaultConfig {
        applicationId = "com.ssafy.anvi"
        minSdk = 26
        targetSdk = 35
        versionCode = gitlabVersionCode
        versionName = "1.0.$gitlabVersionCode"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "server"
    productFlavors {
        create("localEmulator") {
            dimension = "server"
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:9090/\"")
        }

        create("localDevice") {
            dimension = "server"
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${localProperty("apiBaseUrl.localDevice", "http://192.168.0.2:9090/")}\""
            )
        }

        create("prod") {
            dimension = "server"
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${localProperty("apiBaseUrl.prod", "https://api.example.com/")}\""
            )
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        noCompress.add("litert")
        noCompress.add("tflite")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.runtime:runtime-saveable")
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson.converter)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.litert)

    // CameraX
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    // LiteRT-LM (VLM / Gemma-4 지원) 및 Coroutines
    implementation(libs.litertlm.android)
    implementation(libs.kotlinx.coroutines.android)

    // Firebase (Crashlytics & Analytics)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    // MediaPipe (Gaze & Face Detection)
    implementation(libs.mediapipe.tasks.vision)

    // ML Kit - Standalone (100% On-Device)
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation("com.google.mlkit:face-detection:16.1.7")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
