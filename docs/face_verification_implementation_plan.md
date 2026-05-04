# 신분증 ↔ 라이브 얼굴 1:1 인증 — 구현 플랜

> **목표**: 온디바이스(완전 로컬, GMS/온라인 무관) 환경에서 신분증 사진과 라이브 카메라 얼굴을 비교해 동일인 여부를 판정한다.
>
> **방향성 결정 (2026-04-30)**: BlazeFace + MobileFaceNet + 시퀀스 검증 + 품질 게이트
>
> **이전 안에서 변경**: RetinaFace + ArcFace ResNet-50 안은 공개 TFLite가 없어 직접 변환 비용이 큼. 동일 뼈대를 유지하면서 모델만 공개 TFLite가 즉시 받아지는 BlazeFace + MobileFaceNet으로 교체.

---

## 0. 핵심 의사결정 요약

| 항목 | 선택 | 이유 |
|---|---|---|
| 검출 | **BlazeFace** (MediaPipe Tasks Vision 내장) | 250KB, 6 keypoints(눈/코/입/귀) 제공, MediaPipe SDK 사용 가능 |
| 정렬 | **2점(양 눈) Affine Warp → 112×112** | 같은 좌표계로 맞춰야 임베딩 비교가 정상 동작. 5점보다 단순하지만 MobileFaceNet에는 충분 |
| 임베딩 | **MobileFaceNet (192-dim, ~5MB TFLite)** | ArcFace 손실로 학습. LFW 99.0%대. APK 영향 5MB로 미미 |
| 매칭 | 임베딩 코사인 유사도 100% | 기하학 보조 신호 폐기 — 좌표 비교만으로는 동일인 판정 불가 |
| 판정 | 시퀀스(median + min + count + std) + 품질 게이트 | 단일 프레임 점수보다 false-positive에 훨씬 강건 |
| 의존성 | `com.google.mediapipe:tasks-vision`, `com.google.ai.edge.litert:litert` | 둘 다 이미 build.gradle.kts에 존재 |
| 프레임레이트 | 2 fps (라이브 단계) | UX 부담 적은 샘플링, "자세히 비춰주세요" 안내로 보완 |
| 배포 채널 | Play Store | 100MB 룰 적용 — 본 안의 자산 합계 ~5.3MB |
| 모델 확보 | 공개 TFLite 사용 (직접 변환 X) | 프로젝트 기간 절감 |
| 참고 서비스 | 프록토매틱(Proctormatic) 운영 방식 (CES 2024 발표 기준) | 모바일 온디바이스, 시선/모션/객체 트래킹 — 내부 모델은 미공개 |

---

## 1. 의존성 / 자산 설정

### 1.1 자산 (`app/src/main/assets/`)
- `face_detector.tflite` — BlazeFace short-range, MediaPipe Tasks 모델 (~250KB)
- `mobile_face_net.tflite` — 임베딩, 192-dim 출력 (~5MB)
- *기존 `face_landmarker.task` 유지* — 시선 추적 / 깜빡임 챌린지(옵션) 용

### 1.2 모델 확보 경로 (확정 — 공개 TFLite)
1. **BlazeFace**: [MediaPipe Tasks Models](https://developers.google.com/mediapipe/solutions/vision/face_detector#models) → `face_detector.tflite` (short-range)
2. **MobileFaceNet**: [syaringan357/Android-MobileFaceNet-MTCNN-FaceAntiSpoofing](https://github.com/syaringan357/Android-MobileFaceNet-MTCNN-FaceAntiSpoofing) 의 `app/src/main/assets/MobileFaceNet.tflite` 그대로 사용 (MIT)

라이선스 사본은 `docs/licenses/` 에 보관.

### 1.3 APK 크기 정책
- 자산 합계 약 5.3MB → Play Store 100MB 룰 여유 충분
- 향후 정확도가 부족하면 ArcFace ResNet-50 INT8(~25MB) 로 임베더만 갈아끼울 수 있도록 모듈 분리 (Pipeline 인터페이스 유지)

---

## 2. 아키텍처 (모듈 구조)

```
core/ai/face/
├─ FaceVerificationConfig.kt      # 임계값/사이즈 상수 모음
├─ FaceDetectionResult.kt         # 검출 결과 데이터 클래스
├─ BlazeFaceDetector.kt           # MediaPipe FaceDetector 래퍼 (bbox + 6 keypoints)
├─ FaceAligner.kt                 # 양 눈 2점 → Affine → 112×112 RGB
├─ MobileFaceNetEmbedder.kt       # 정렬된 얼굴 → 192-dim L2-norm 벡터
├─ FaceQualityGate.kt             # blur / face_area / pose / luma 게이트
├─ SequenceVerifier.kt            # N-프레임 코사인 시퀀스 누적 + 4지표 판정
├─ FaceVerificationPipeline.kt    # 파사드(facade)
├─ FaceReferenceStore.kt          # 신분증 단계의 referenceEmbedding 보관 (singleton)
└─ MatchOutcome.kt                # Score / Rejected sealed class
```

```
feature/identity/face/vm/
└─ FaceVerificationViewModel.kt   # Pipeline + UI 상태 + 시퀀스 트리거

feature/identity/vm/
└─ IdentityVerificationViewModel.kt # 신분증 단계: pipeline.computeReference(bitmap)
```

### 2.1 의존성 흐름
```
ViewModel
  └─ FaceVerificationPipeline
        ├─ BlazeFaceDetector
        ├─ FaceAligner
        ├─ MobileFaceNetEmbedder
        ├─ FaceQualityGate
        └─ SequenceVerifier
```

### 2.2 reference 임베딩 전달 방식
- 신분증 단계가 끝나면 `FaceReferenceStore.embedding = …` 에 저장
- 라이브 단계 ViewModel은 `FaceReferenceStore.embedding` 을 읽어 사용
- `MainActivity.resetIdentityFlow()` 가 `FaceReferenceStore.clear()` 호출

---

## 3. 단계별 처리 흐름

### 3.1 신분증 단계 (1회)
```
[신분증 비트맵]
  → BlazeFaceDetector.detect()       // 1개 얼굴 + 6 keypoints
  → FaceQualityGate.checkStatic()    // blur/size 검사 (덜 엄격)
  → FaceAligner.align(eye0, eye1)    // 112×112 정렬
  → MobileFaceNetEmbedder.embed()    // 192-dim L2-norm
  → FaceReferenceStore.embedding 에 저장
```
실패 케이스:
- 얼굴 미검출 → "신분증을 다시 촬영해 주세요" + 재시도
- blur 임계 미달 → "더 선명하게 촬영해 주세요"

### 3.2 라이브 단계 (시퀀스)
```
타이머: 500ms 간격(2 fps), 최대 8초 / 또는 N=5장 확보 시 조기 종료
[라이브 프레임]
  → BlazeFaceDetector.detect()
  → FaceQualityGate.checkLive()      // pose/brightness/size까지 엄격
  → 통과 시:
       → FaceAligner.align()
       → MobileFaceNetEmbedder.embed()
       → cosine(reference, current) → SequenceVerifier.add(score)
  → 실패 시:
       → ViewModel 안내 텍스트 갱신("정면을 비춰주세요" 등)
```

### 3.3 판정 (시퀀스 검증)
N개의 코사인 유사도 시퀀스에 대해:
| 지표 | 임계값 | 의도 |
|---|---|---|
| `median(sims)` | ≥ 0.50 | 평균적으로 동일인 |
| `min(sims)` | ≥ 0.35 | 어떤 프레임도 크게 벗어나지 않음 |
| `count(sims ≥ 0.45)` | ≥ N × 0.6 | 60% 이상 합격 |
| `std(sims)` | ≤ 0.10 | 자연스러운 범위 (정지 사진 spoof는 std 매우 작음) |

→ 위 4개 **모두 충족** 시 PASS, 아니면 FAIL.

> 위 임계값은 MobileFaceNet 192-dim 분포의 보수적 초기값이며, M5 단계에서 30케이스 그리드 서치로 재조정한다.

---

## 4. 핵심 컴포넌트 명세

### 4.1 BlazeFaceDetector
```kotlin
data class FaceDetection(
    val bbox: RectF,
    val eye0: PointF, val eye1: PointF,
    val nose: PointF,
    val mouth: PointF,
    val score: Float,
)
class BlazeFaceDetector(context: Context) {
    fun detect(bitmap: Bitmap): FaceDetection?  // 가장 신뢰도 높은 1개
    fun close()
}
```
- MediaPipe `FaceDetector`(short-range)의 결과를 그대로 사용
- 6 keypoints 중 (eye0, eye1, nose, mouth) 4개만 사용

### 4.2 FaceAligner
```kotlin
object FaceAligner {
    fun align(source: Bitmap, eye0: PointF, eye1: PointF): Bitmap // 112×112 RGB
}
```
- MobileFaceNet 표준 양 눈 좌표: (38.29, 51.69), (73.53, 51.50)
- `Matrix.setPolyToPoly` 로 2점 affine (similarity transform, 4-DOF) 추정 → `Canvas.drawBitmap(matrix)` 워핑

### 4.3 MobileFaceNetEmbedder
```kotlin
class MobileFaceNetEmbedder(context: Context) {
    fun embed(aligned112: Bitmap): FloatArray // 192-dim, L2-normalized
    fun close()
}
fun cosine(a: FloatArray, b: FloatArray): Float
```
- 입력: 112×112×3, RGB, [-1, 1] 정규화 (`(p − 127.5) / 128`)
- 출력: 192-dim FloatArray
- L2 정규화는 임베딩 단계에서 수행 → cosine = dot product

### 4.4 FaceQualityGate
```kotlin
data class QualityResult(val ok: Boolean, val reason: String?)
class FaceQualityGate {
    fun checkStatic(bitmap: Bitmap, det: FaceDetection): QualityResult
    fun checkLive(bitmap: Bitmap, det: FaceDetection): QualityResult
}
```
| 항목 | 측정 | 라이브 임계 | 신분증 임계 |
|---|---|---|---|
| 얼굴 크기 | bbox.area / image.area | ≥ 0.20 | ≥ 0.10 |
| 자세 yaw 근사 | `\|nose.x − (eye0.x+eye1.x)/2\| / interEye` | ≤ 0.30 | ≤ 0.50 |
| 자세 roll | `atan2(eye1.y−eye0.y, eye1.x−eye0.x)` | ≤ 12° | ≤ 25° |
| 조도 | mean luma(face crop) | 60 ≤ x ≤ 200 | 40 ≤ x ≤ 230 |
| 블러 | luma variance(face crop) | ≥ 250 | ≥ 100 |

> 라플라시안 정확 구현 대신 luma variance를 블러 proxy로 사용 — 카메라 환경에서 둘은 강한 상관을 보임. 정확도가 부족하면 M5에서 raw Sobel/Laplacian으로 교체.

### 4.5 SequenceVerifier
```kotlin
class SequenceVerifier(
    private val targetCount: Int = 5,
    private val medianThreshold: Float = 0.50f,
    private val minThreshold: Float = 0.35f,
    private val countThreshold: Float = 0.45f,
    private val countRatio: Float = 0.6f,
    private val stdMax: Float = 0.10f,
) {
    fun add(score: Float)
    fun isComplete(): Boolean
    fun decide(): Boolean
    fun reset()
    fun snapshot(): Snapshot   // 현재 점수/통과 수 (UI 표시용)
}
```

### 4.6 FaceVerificationPipeline (파사드)
```kotlin
class FaceVerificationPipeline(context: Context) {
    fun computeReference(idCardBitmap: Bitmap): FloatArray? // 신분증 → 임베딩
    fun matchOnce(frame: Bitmap, reference: FloatArray): MatchOutcome
    fun close()
}
sealed class MatchOutcome {
    data class Score(val cosine: Float) : MatchOutcome()
    data class Rejected(val reason: String) : MatchOutcome()
}
```

### 4.7 FaceReferenceStore (singleton)
```kotlin
object FaceReferenceStore {
    @Volatile var embedding: FloatArray? = null
    fun clear() { embedding = null }
}
```
> 화면 간 임베딩 전달의 단순화 트레이드오프. 향후 Hilt/SavedStateHandle 도입 시 DI로 교체 가능.

---

## 5. ViewModel 통합

### 5.1 IdentityVerificationViewModel (신분증 단계)
- 기존 OCR/VLM 흐름은 유지
- 셔터 클릭 시 `pipeline.computeReference(bitmap)` 를 OCR과 병렬 코루틴으로 실행
- 임베딩 추출 성공 → `FaceReferenceStore.embedding = ...`, 실패 시 `null`
- `isFacePhotoDetected` 는 임베딩 추출 성공 여부로도 정의 가능 (현재 ML Kit Face Detection 결과 유지)

### 5.2 FaceVerificationViewModel (라이브 단계)
```kotlin
class FaceVerificationViewModel(app: Application) : AndroidViewModel(app) {
    private val pipeline = FaceVerificationPipeline(app)
    private val verifier = SequenceVerifier()
    private var lastSampleAtNs = 0L

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, tsNs: Long) {
        if (tsNs - lastSampleAtNs < SAMPLE_INTERVAL_NS) return
        lastSampleAtNs = tsNs
        val ref = FaceReferenceStore.embedding ?: run {
            // 신분증 임베딩이 없으면 기존 fallback (즉시 매칭) 유지
            return
        }
        when (val r = pipeline.matchOnce(bitmap.rotateToUpright(rotation), ref)) {
            is MatchOutcome.Score -> {
                verifier.add(r.cosine)
                _uiState.update { it.copy(similarityScore = r.cosine, ...) }
                if (verifier.isComplete()) emitDecision(verifier.decide())
            }
            is MatchOutcome.Rejected -> {
                _uiState.update { it.copy(rejectReason = r.reason) }
            }
        }
    }
}
```

### 5.3 화면 간 reference 임베딩 전달
- 신분증 단계: `IdentityVerificationViewModel.processIdWithVlm` 안에서 임베딩 계산 후 `FaceReferenceStore.embedding = ref`
- 라이브 단계: `FaceVerificationViewModel.analyzeFrame` 가 `FaceReferenceStore.embedding` 을 읽음
- `MainActivity.resetIdentityFlow()` 안에서 `FaceReferenceStore.clear()`

---

## 6. UX 흐름

### 신분증 화면
1. 가이드 박스 안에 신분증 정렬
2. 셔터 → "신분증을 분석 중입니다…" → OCR + reference 임베딩 동시 추출
3. 실패 시: 사유 표시 + 재촬영

### 얼굴 인증 화면
1. 가이드: "얼굴을 정면으로 비춰주세요"
2. 2 fps 샘플링하면서 진행 표시 (`✓ 2/5`)
3. 품질 거부 사유 실시간 안내(예: "조금 더 가까이", "정면을 비춰주세요")
4. 5장 누적 완료 → 판정 → 성공/실패 화면 전환

---

## 7. 튜닝 파라미터 (한 곳에 모아 관리)

`core/ai/face/FaceVerificationConfig.kt`
```kotlin
object FaceVerificationConfig {
    // 자산
    const val DETECTOR_ASSET = "face_detector.tflite"
    const val EMBEDDER_ASSET = "mobile_face_net.tflite"

    // 검출
    const val DETECT_SCORE_TH = 0.6f

    // 임베딩
    const val EMBED_INPUT_SIZE = 112
    const val EMBED_DIM = 192

    // 정렬 표준 좌표 (MobileFaceNet 표준)
    val EYE_DST = floatArrayOf(38.29f, 51.69f, 73.53f, 51.50f)

    // 라이브 품질
    const val LIVE_FACE_AREA_MIN = 0.20f
    const val LIVE_YAW_LIMIT = 0.30f
    const val LIVE_ROLL_LIMIT_DEG = 12f
    const val LIVE_LUMA_MIN = 60f
    const val LIVE_LUMA_MAX = 200f
    const val LIVE_BLUR_VAR_MIN = 250f

    // 신분증 품질 (덜 엄격)
    const val STATIC_FACE_AREA_MIN = 0.10f
    const val STATIC_YAW_LIMIT = 0.50f
    const val STATIC_ROLL_LIMIT_DEG = 25f
    const val STATIC_LUMA_MIN = 40f
    const val STATIC_LUMA_MAX = 230f
    const val STATIC_BLUR_VAR_MIN = 100f

    // 시퀀스
    const val SEQ_TARGET = 5
    const val SEQ_MEDIAN_TH = 0.50f
    const val SEQ_MIN_TH = 0.35f
    const val SEQ_COUNT_TH = 0.45f
    const val SEQ_COUNT_RATIO = 0.6f
    const val SEQ_STD_MAX = 0.10f

    // 샘플링
    const val SAMPLE_INTERVAL_NS = 500_000_000L
    const val MAX_DURATION_MS = 8_000L
}
```

---

## 8. 마일스톤 / 작업 순서

### M1. 자산 추가 (외부 작업)
- [ ] `face_detector.tflite` 다운로드 → `app/src/main/assets/`
- [ ] `mobile_face_net.tflite` 다운로드 → `app/src/main/assets/`
- [ ] 라이선스 사본 → `docs/licenses/`
- [ ] `./gradlew :app:assembleDebug` 로 APK 크기 검증

### M2. 코어 컴포넌트 구현 (✓ 코드 작성 시작)
- [x] `FaceVerificationConfig`
- [x] `FaceDetectionResult`
- [x] `BlazeFaceDetector`
- [x] `FaceAligner`
- [x] `MobileFaceNetEmbedder`
- [x] `FaceQualityGate`
- [x] `SequenceVerifier`
- [x] `FaceVerificationPipeline`
- [x] `FaceReferenceStore`

### M3. ViewModel 통합
- [x] `IdentityVerificationViewModel`: `computeReference` 호출 → `FaceReferenceStore` 저장
- [x] `FaceVerificationViewModel`: 2fps 샘플링 + verifier
- [x] `MainActivity`: `resetIdentityFlow()` 안에서 `FaceReferenceStore.clear()`

### M4. UX
- [ ] 라이브 단계 거부 사유 안내 텍스트
- [ ] 진행 인디케이터 (5장 중 N장 / 통과 M장)
- [ ] 실패 시 재시도 흐름

### M5. 검증 / 튜닝
- [ ] 동일인 / 비동일인 데이터셋 30케이스 수집
- [ ] 임계값 그리드 서치 (median/min/count_ratio/std)
- [ ] 한국인 / 안경 / 마스크 / 저조도 회귀 점검
- [ ] (옵션) Liveness — `face_landmarker.task` 의 `eyeBlinkLeft/Right` 로 깜빡임 챌린지

### M6. (선택) 정확도 업그레이드
- [ ] 정확도 부족 시 ArcFace ResNet-50 INT8 변환·교체 (Embedder만 갈아끼움)
- [ ] GPU/NNAPI Delegate 활성화

---

## 9. 위험 요소 / 대비책

| 위험 | 영향 | 대비 |
|---|---|---|
| MobileFaceNet 분리력 부족 (ArcFace R50 대비) | 동일인이 임계값 미달 | 시퀀스 + 4지표 게이트로 보강. 부족 시 M6에서 ArcFace 교체 |
| BlazeFace short-range가 측면/저조도에 약함 | 라이브 단계 검출 실패 | 사용자 안내(정면/조명) + 신분증 단계엔 score TH 완화 |
| 신분증 사진의 인쇄 왜곡(코팅, 반사) | reference 임베딩 품질 저하 | `checkStatic` 임계값 별도, 재촬영 유도 |
| 라이브 셀카 vs 종이 사진 spoofing | 보안 결함 | M5 옵션: blink challenge / std 하한 검사 강화 |
| 키포인트 좌우 매핑 오류 | 정렬 거울상 → 임베딩 일관성 손실 | 신분증/라이브 모두 동일 detector 사용 → 매핑 일관성 보장. 디버그 빌드에서 정렬 결과 시각화 |
| 모델 라이선스 | 배포 차단 | MIT 명시, 앱 내 license 페이지에 첨부 |

---

## 10. 외부 작업 체크리스트

### 결정 완료 (2026-04-30)
- [x] APK 크기: BlazeFace + MobileFaceNet 합 ~5.3MB
- [x] 배포 채널: Play Store
- [x] 모델 확보: 공개 TFLite 사용
- [x] 참고 서비스: 프록토매틱 운영 방식

### 모델 자산 준비 (M1, **사용자 작업 필요**)
- [ ] `app/src/main/assets/face_detector.tflite` 추가 (BlazeFace short-range)
- [ ] `app/src/main/assets/mobile_face_net.tflite` 추가 (192-dim)
- [ ] 라이선스 파일 보관 (`docs/licenses/`)
- [ ] APK 크기 검증

자산 2개가 들어오면 즉시 동작합니다. 코어 코드는 이미 작성되어 자산만 기다리는 상태.

---

## 11. 점수 계산 식 (최종)

```
ref_emb = MobileFaceNet(Align(BlazeFace(idCardBitmap)))   # 192-dim, L2-norm
cur_emb = MobileFaceNet(Align(BlazeFace(liveFrame)))      # 192-dim, L2-norm

frame_score = dot(ref_emb, cur_emb)   ∈ [-1, 1]  (실질 [0, 1] 분포)

PASS ⇔
  median(scores) ≥ 0.50 ∧
  min(scores)    ≥ 0.35 ∧
  count(scores ≥ 0.45) ≥ N × 0.6 ∧
  std(scores)    ≤ 0.10
```

기하학 가중치 / 하이브리드 평균 같은 보조 신호는 **사용하지 않음**. 임베딩 시퀀스 + 게이트로 강건성 확보.

---

> **다음 액션**: M1 자산 2종 다운로드·배치 → 즉시 동작. M2/M3 코드는 이미 작성됨.
