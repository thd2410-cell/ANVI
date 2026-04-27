plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.ssafy.anvi"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    val gitlabVersionCode = System.getenv("CI_PIPELINE_IID")?.toInt() ?: 1

    defaultConfig {
        applicationId = "com.ssafy.anvi"
        minSdk = 26
        targetSdk = 36
        versionCode = gitlabVersionCode
        versionName = "1.0.$gitlabVersionCode"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        noCompress.add("litert")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    // BOM이 버전을 관리하므로 직접 선언 (version catalog accessor 충돌 방지)
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.runtime:runtime-saveable")
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // CameraX
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // LiteRT (TensorFlow Lite) - 2.16.1 (안정적인 코어만 순수 적용)
    implementation(libs.tensorflow.lite)

    // LiteRT-LM (VLM / Gemma-4 지원용) 및 Coroutines
    implementation(libs.litertlm.android)
    implementation(libs.kotlinx.coroutines.android)

    // Firebase (Crashlytics & Analytics)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    // MediaPipe (Gaze & Face Detection)
    implementation(libs.mediapipe.tasks.vision)

    // ML Kit Text Recognition (Korean)
    implementation(libs.mlkit.text.recognition)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
