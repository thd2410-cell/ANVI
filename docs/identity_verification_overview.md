# ANVI 신원 인증 구현 개요

신분증 OCR 정보 추출 + 신분증 사진과 라이브 카메라 얼굴 대조의 두 축으로 응시자 본인 확인을 수행한다. 모든 추론은 **온디바이스 (Android)** 에서 처리되며 신분증 이미지·생체 정보는 서버로 전송하지 않는다.

---

## 1. 신분증 OCR — 정보 추출

### 모델

| 컴포넌트 | 사용 기술 | 비고 |
|---|---|---|
| 텍스트 인식 | **Google ML Kit Text Recognition (Korean)** |— 한국어 + 영문 동시 인식 |
| 신분증 안 얼굴 검출 | **Google ML Kit Face Detection** |— 신분증 안 사진 영역 박스 추출 |

ML Kit 은 Google Play services 에 내장되어 있어 추가 모델 번들이 필요 없고, 100% 온디바이스에서 실행된다.

### 흐름

```
CameraX 프레임
   │
   ├─ 매 프레임 ── IdCardDetector (ML Kit Face)
   │                  └─ 신분증 안 얼굴 사진 검출 → 가이드 UI 갱신 (사진 영역 인식 여부)
   │
   └─ 셔터 클릭 시점의 캡처 Bitmap
        │
        ├─ OcrAnalysisEngine (ML Kit Text Recognition Korean)
        │     └─ 원시 텍스트 (line 단위)
        │
        └─ IdentityQueryGenerator
              └─ 정규식 + 휴리스틱으로 이름·생년월일 추출
```

### 핵심 컴포넌트

#### 1.1 [`OcrAnalysisEngine`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/OcrAnalysisEngine.kt)

```kotlin
class OcrAnalysisEngine {
    private val recognizer = TextRecognition.getClient(
        KoreanTextRecognizerOptions.Builder().build()
    )

    suspend fun extractText(bitmap: Bitmap, rotationDegrees: Int = 0): String {
        val image = InputImage.fromBitmap(bitmap, rotationDegrees)
        val result = recognizer.process(image).await()
        return result.text
    }
}
```

- ML Kit 의 `KoreanTextRecognizer` 가 비트맵 전체에서 텍스트 블록을 추출
- 결과는 줄바꿈 포함 단일 String — 다음 단계인 정규식 파싱이 라인 단위로 처리

#### 1.2 [`IdCardDetector`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/IdCardDetector.kt)

ML Kit Face Detection 으로 **신분증 안의 얼굴 사진 영역**을 검출. 두 가지 역할:
1. **UI 가이드** — "사진 영역이 잡혔습니다" 표시로 사용자가 신분증을 잘 정렬했는지 안내
2. **얼굴 대조 단계의 reference 임베딩 입력 영역** — 검출된 bbox 주변 1.5배 padding 으로 crop 해서 ArcFace 입력으로 사용 (작은 얼굴 검출 정확도 향상)

#### 1.3 [`IdentityQueryGenerator`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/IdentityQueryGenerator.kt)

OCR 원문 → 이름·생년월일 두 필드로 파싱하는 휴리스틱 모듈.

**1단계: 라벨 매칭 (가장 신뢰도 높음)**
```regex
(?:이름|성명|Name)\s*[:=]\s*([가-힣]{2,4})
(?:생년월일|주민번호|생일|Birth)\s*[:=]\s*\b(\d{6,8})\b
```

**2단계: 라인 단위 휴리스틱 (라벨 없는 신분증 / OCR 오인식 보완)**
- 주민번호 패턴 (`\d{6}\s*[-\s]\s*[1-4]`) 으로 생년월일 줄 위치 식별
- 운전면허 번호 패턴 (`\d{2}-\d{2}-\d{6}-\d{1,2}`) 은 제외 처리
- 주민번호 줄 ±3 라인 범위에서 한글 이름 후보 탐색
- 이름 후보: 한글 2~4자 + 숫자 미포함 + 블랙리스트 (`청장`, `시장`, `광역`, `주민등록`, `운전면허`, `여권` 등) 회피

**3단계: 날짜 유효성 검증** — `mm in 1..12 && dd in 1..31` 로 0월/32일 거부

```
"이름: 홍길동\n주민번호: 990101-1234567" → ("홍길동", "990101")
"홍길동\n[운전면허]\n23-45-678901-2\n990101-1234567" → ("홍길동", "990101")
```

### 보안·개인정보

- 신분증 이미지 자체는 **서버 전송 X** — 이름·생년월일 텍스트만 서버 검증에 사용
- 주민번호 뒷자리는 OCR 후 즉시 폐기 (앞 6자리 = 생년월일만 보관)
- 얼굴 영역은 1:1 매칭에만 사용되고 임베딩(512-d) 만 메모리에 보관, 원본 이미지는 인증 종료 시 폐기

---

## 2. 얼굴 대조 — 신분증 ↔ 라이브 1:1 매칭

### 모델 스택

| 컴포넌트 | 사용 모델 | 자산 / 라이선스 | 역할 |
|---|---|---|---|
| 얼굴 검출 + 5점 랜드마크 + eyeOpenProbability | **ML Kit Face Detection** | Google Play services 내장 | bbox / 양 눈·코·입 랜드마크 / 눈 뜸 확률 |
| 얼굴 임베딩 | **ArcFace ResNet-50 (FP16)** | [`w600k_r50_fp16.tflite`](../ANDROID/app/src/main/assets/) ~83MB · Apache-2.0 (InsightFace `buffalo_l` 변환) | 512-차원 정규화 임베딩 |
| 정렬 | 양 눈 2점 affine warp → 112×112 | 코드만 (`FaceAligner.kt`) | ArcFace 입력 좌표 정합 |
| 라이브니스 | ML Kit eyeOpenProbability 기반 깜빡임 카운트 | (검출기 출력 재사용) | 사진/영상 정적 스푸핑 차단 |

자산 번들 정책 ([README_FACE_ASSETS.md](../ANDROID/app/src/main/assets/README_FACE_ASSETS.md)):
- **Play Store 100MB 룰** 을 지키기 위해 ArcFace 는 INT8 (~25MB) 또는 FP16 (~83MB) 양자화본 사용
- 공개 InsightFace TFLite 사용 (직접 변환 X) → 정확도 LFW 99.8%급 보장
- RetinaFace 는 미적용 — ML Kit Face Detection 으로 충분

### 전체 흐름

```
[ 신분증 단계 ]                          [ 얼굴 인증 단계 ]
   │                                          │
   ▼                                          ▼
 OCR 셔터 클릭 시 Bitmap                CameraX 매 0.5초 프레임
   │                                          │
   ▼                                          ▼
 IdCardDetector (ML Kit)                ML Kit FaceDetector
   │ → 얼굴 bbox 1.5x padding crop            │ → bbox + 랜드마크 + eyeOpenProbability
   ▼                                          ▼
 ML Kit FaceDetector                    FaceQualityGate (Live)
   │ → 랜드마크 (양 눈)                       │ → 면적 0.20~0.65 / yaw / roll / 조도 / 블러
   ▼                                          ▼
 FaceQualityGate (Static)                FaceAligner (눈 2점 → 112×112)
   │ → 신분증 안 작은 얼굴 허용 (면적 ≥ 1.5%) ▼
   ▼                                       ArcFace embed → L2 normalize
 FaceAligner (눈 2점 → 112×112)              │ → 512-d 임베딩
   ▼                                          ▼
 ArcFace embed → L2 normalize           cosine(reference, live) → score
   │ → 512-d reference 임베딩                 │
   ▼                                          ▼
 FaceReferenceStore.embedding ─────────► SequenceVerifier (5장 누적)
                                              │ + BlinkDetector (1회 깜빡임)
                                              ▼
                                         최종 매치 / 거절 결정
```

### 핵심 컴포넌트

#### 2.1 [`MlKitFaceDetector`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/MlKitFaceDetector.kt)

ML Kit Face Detection wrapper. 옵션:
- `PERFORMANCE_MODE_FAST` (실시간 라이브 매칭에 적합)
- `LANDMARK_MODE_ALL` (양 눈, 코, 입 좌표 — 정렬에 필수)
- `CLASSIFICATION_MODE_ALL` (eyeOpenProbability 활성화 — 라이브니스에 사용)
- `setMinFaceSize(0.05f)` (작은 얼굴까지 검출 — 신분증 안 사진 대응)

좌/우 눈은 **subject 기준** 라벨 (LEFT_EYE = 이미지의 오른쪽). 좌표 정렬 시 x 좌표로 좌우 정하지 않고 ML Kit 의 명명 그대로 사용 → 사용자가 고개를 살짝 기울여도 임베딩 일관성 유지.

#### 2.2 [`FaceAligner`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/FaceAligner.kt)

ArcFace 입력 (112×112) 을 위한 2점 affine warp:

```kotlin
val srcPts = floatArrayOf(eye0.x, eye0.y, eye1.x, eye1.y)
val dst = floatArrayOf(38.29f, 51.69f, 73.53f, 51.50f) // ArcFace 표준
matrix.setPolyToPoly(srcPts, 0, dst, 0, 2)
canvas.drawBitmap(source, matrix, paint)
```

5점 alignment 가 정확도는 더 높지만 ML Kit 좌표 정확도와 모바일 비용을 고려해 **2점 정렬** 채택. 신분증 면적 ~27% 기준 본인 cosine 분포 median 0.36 ± 0.01 측정.

#### 2.3 [`ArcFaceEmbedder`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/ArcFaceEmbedder.kt)

LiteRT(TFLite) Interpreter 로 ArcFace ResNet-50 추론.
- 입력: `(1, 3, 112, 112)` NCHW 또는 `(1, 112, 112, 3)` NHWC — 런타임에 텐서 shape 검사로 자동 판별
- 정규화: `(pixel - 127.5) / 128.0`, RGB
- 출력: 512-d float 벡터 → L2 정규화 후 cosine 비교

```kotlin
val similarity = cosine(reference, live)  // ∑ aᵢ × bᵢ (L2 정규화 가정)
```

#### 2.4 [`FaceQualityGate`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/FaceQualityGate.kt)

임베딩 추출 전에 입력 품질을 사전 검사하여 무의미한 매칭을 방지. **Static (신분증)** 과 **Live (라이브 카메라)** 두 프로파일.

| 게이트 | Static (신분증) | Live (카메라) | 거부 메시지 |
|---|---|---|---|
| 얼굴 면적 비율 | 0.015 ~ 0.85 | 0.20 ~ 0.65 | "조금 더 가까이 / 약간 멀리 비춰 주세요" |
| Yaw (정면 정도) | < 0.70 | < 0.30 | "정면을 비춰 주세요" |
| Roll (기울임 도) | < 40° | < 12° | "얼굴을 똑바로 세워 주세요" |
| 조도 (luma 평균) | 25 ~ 245 | 60 ~ 200 | "조명이 어둡습니다 / 너무 밝습니다" |
| 블러 (luma 분산) | ≥ 20 | ≥ 250 | "또렷하게 비춰 주세요" |

Static 이 느슨한 이유: 신분증 안 사진은 작고, 인쇄물 + 빛 반사로 블러가 자연스럽게 큼. Live 는 직접 촬영이라 엄격.

#### 2.5 [`FaceVerificationPipeline`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/FaceVerificationPipeline.kt)

전체 파이프라인 facade. 두 진입점:

**`computeReference(idCardBitmap)` → 512-d 임베딩 (또는 null)**
- 신분증 셔터 단계에서 1회 호출
- 검출 → Static 품질 게이트 → 정렬 → ArcFace embed
- `FaceReferenceStore` 싱글톤에 저장 (다음 단계에서 재사용)

**`matchOnce(frame, reference) → MatchOutcome`**
- 라이브 카메라 매 프레임에서 호출
- 검출 → Live 품질 게이트 → 정렬 → embed → cosine
- 결과: `Score(cosine, faceArea, leftEyeOpen, rightEyeOpen)` 또는 `Rejected(reason)`

#### 2.6 [`SequenceVerifier`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/SequenceVerifier.kt)

단일 프레임 매칭은 노이즈에 약하므로 **N장 누적 후 통계적 판정**:

| 지표 | 임계값 | 의미 |
|---|---|---|
| target | 5장 | 5장 모일 때까지 수집 |
| median | ≥ 0.32 | 50%지점 점수가 임계 이상 |
| min | ≥ 0.25 | 가장 낮은 점수도 절대 하한 통과 |
| count ratio | 60% × target ≥ 0.30 | 절반 이상이 통과 점수 |
| std | ≤ 0.15 | 점수 분산 작아 안정적 |

임계값은 본인-본인 분포 median 0.36 ± 0.01 실측에 맞춰 보수적으로 설정. 표준 ArcFace 분포 (본인 0.6+, 타인 0.3-) 보다 낮은 이유: 신분증 안 작은 얼굴 + 2점 정렬 한계 + 인쇄물 vs 라이브 도메인 갭. 타인 분포 측정 후 보안 마진 재조정 예정.

#### 2.7 [`BlinkDetector`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/BlinkDetector.kt) — 라이브니스

ML Kit `eyeOpenProbability` (0=감음, 1=뜸) 양 눈 평균으로 **OPEN → CLOSED → OPEN** 사이클 카운트:

```kotlin
when (state) {
    OPEN   -> if (avg <= 0.30) state = CLOSED
    CLOSED -> if (avg >= 0.70) { state = OPEN; count++ }
}
```

진입 후 10초 안에 1회 이상 깜빡여야 통과 — 정지 사진 / 영상 재생으로의 스푸핑 차단.

### 임계값 / 설정

전체 임계값은 [`FaceVerificationConfig`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/face/FaceVerificationConfig.kt) 한 곳에서 관리. 실측 후 튜닝 흔적까지 코드 주석으로 남김.

```kotlin
SAMPLE_INTERVAL_NS = 500_000_000L  // 라이브 프레임 0.5초 간격 샘플링
MAX_DURATION_MS    = 8_000L        // 8초 안에 SEQ_TARGET 미달 시 타임아웃
SEQ_TARGET         = 5             // 누적 표본 수
SEQ_MEDIAN_TH      = 0.32f         // median ≥ 임계
SEQ_MIN_TH         = 0.25f         // min ≥ 절대 하한
SEQ_COUNT_TH       = 0.30f         // 통과 점수 임계
SEQ_COUNT_RATIO    = 0.6f          // 통과 표본 비율
SEQ_STD_MAX        = 0.15f         // 분산 상한
BLINK_REQUIRED     = 1             // 깜빡임 1회 필요
BLINK_DEADLINE_MS  = 10_000L       // 진입 후 10초 안에
```

---

## 3. 통합 파이프라인 (사용자 관점)

```
[ 신분증 OCR 화면 ]
   ├─ 신분증 정렬 가이드 (IdCardDetector 가이드 박스)
   ├─ 셔터 → ML Kit OCR + IdentityQueryGenerator → 이름 / 생년월일
   └─ 셔터 → IdCardDetector crop → ArcFace embed → reference 저장
                                                              ▼
[ OCR 결과 확인 화면 ]
   └─ 사용자가 추출 결과 확인 / 재촬영
                                                              ▼
[ 얼굴 인증 화면 ]
   ├─ 라이브 카메라 (전면)
   ├─ 매 0.5초 — ML Kit Face → Quality Gate → ArcFace → cosine
   ├─ SequenceVerifier — 5장 누적 후 통계적 판정
   ├─ BlinkDetector — 깜빡임 1회 필수 (라이브니스)
   └─ 8초 타임아웃 / SEQ 통과 시 매치 성공
                                                              ▼
[ 매치 성공 화면 ]
   └─ 이름·생년월일·매칭 결과 요약 → 시험 진입
```

---

## 4. 기술 선택 이유 요약

| 선택 | 대안 | 선택 이유 |
|---|---|---|
| **ML Kit OCR (Korean)** | Tesseract / Cloud Vision API | 100% 온디바이스, 한국어 특화, Google Play services 번들로 추가 자산 0 |
| **ML Kit Face Detection** | RetinaFace / MediaPipe BlazeFace | 5점 랜드마크 + eyeOpenProbability 동시 제공 — 정렬 + 라이브니스 한 번에 해결, 내장이라 APK 크기 0 |
| **ArcFace ResNet-50 FP16** | FaceNet / MobileFaceNet | LFW 99.8%급 정확도, InsightFace 공개 가중치 (Apache-2.0) 그대로 사용 → 자체 학습 비용 0 |
| **FP16 (~83MB)** | INT8 (~25MB) / FP32 (~90MB) | 정확도 거의 손실 없음 + Play Store 100MB 룰 통과 가능 (App Bundle 압축 시) |
| **2점 정렬** | 5점 / dense alignment | ML Kit 정확도 + 모바일 비용 절충, 본인-본인 median 0.36 실측으로 검증 |
| **SequenceVerifier (5장 통계)** | 단일 프레임 임계 비교 | 카메라 노이즈 / 일시적 가림에 robust, 분산 상한으로 일관성도 검증 |
| **eyeOpenProbability 깜빡임 카운트** | 3D depth / IR / 머리 회전 챌린지 | ML Kit 출력 재사용으로 추가 모델 0, 사진/영상 스푸핑 차단 충분 |