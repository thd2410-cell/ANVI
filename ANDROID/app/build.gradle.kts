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
    // 브랜치별 메이저·마이너 버전 — CI 가 release=1.1, develop=1.0 환경변수 주입.
    // 로컬 빌드는 기본 "1.1" 로 동작.
    val appBaseVersion = System.getenv("APP_BASE_VERSION") ?: "1.1"
    // patch 번호 — release 브랜치는 OFFSET 적용해 0부터 시작 (1.1.0, 1.1.1, ...).
    // CI 의 before_script 가 APP_VERSION_PATCH 환경변수를 export. 미설정 시 PIPELINE_IID 그대로.
    val appVersionPatch = System.getenv("APP_VERSION_PATCH")?.toIntOrNull() ?: gitlabVersionCode

    // Release 서명 설정 — local.properties 의 releaseStoreFile/Password/KeyAlias/KeyPassword 가
    // 모두 채워진 빌드 환경에서만 활성화된다. 비어 있으면 release buildType 은 미서명 상태로
    // 빌드되어 CI 등 키 미보유 환경에서도 컴파일은 통과한다 (App Link 검증은 실패).
    val releaseStoreFile = localProperty("releaseStoreFile", "")
    val isReleaseSigningConfigured = releaseStoreFile.isNotBlank()
    signingConfigs {
        if (isReleaseSigningConfigured) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = localProperty("releaseStorePassword", "")
                keyAlias = localProperty("releaseKeyAlias", "anvi")
                keyPassword = localProperty("releaseKeyPassword", "")
            }
        }
    }

    defaultConfig {
        applicationId = "com.ssafy.anvi"
        minSdk = 26
        targetSdk = 35
        versionCode = gitlabVersionCode
        versionName = "$appBaseVersion.$appVersionPatch"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // BASE_URL 은 local.properties 의 apiBaseUrl 값을 우선 사용하고,
        // 없으면 에뮬레이터 기본 주소(10.0.2.2:9090)로 fallback.
        // 실기기 테스트 시 ANDROID/local.properties 에 다음 한 줄 추가:
        //   apiBaseUrl=http://<PC-IP>:9090/
        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"${localProperty("apiBaseUrl", "http://10.0.2.2:8090/")}\""
        )
    }

    buildTypes {
        release {
            if (isReleaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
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
    implementation(libs.okhttp.sse)

    implementation(libs.litert)
    implementation(libs.litert.gpu)

    // CameraX
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    // LiteRT-LM (VLM / Gemma-4 지원) 및 Coroutines
    implementation(libs.litertlm.android)
    implementation(libs.kotlinx.coroutines.android)

    // WorkManager — VLM 모델(2.5GB) 다운로드를 앱 종료 후에도 이어서 진행
    implementation(libs.androidx.work.runtime.ktx)

    // Firebase (Crashlytics & Analytics)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    // MediaPipe (Gaze & Face Detection)
    implementation(libs.mediapipe.tasks.vision)

    // ML Kit - Standalone (100% On-Device)
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
