# 사전점검 카메라 세팅

응시자가 시험 시작 전에 폰을 거치대에 고정하고, 응시자 + 노트북이 한 프레임에 안정적으로 들어오는지 AI 가 실시간으로 검증해 자세를 교정하는 단계.

## 1. 사용 기술 / 모델

| 컴포넌트 | 사용 기술 | 자산 / 비고 |
|---|---|---|
| 카메라 프리뷰 + 프레임 스트림 | **CameraX** (PreviewView + ImageAnalysis) | `androidx.camera.*` |
| 객체 검출 | **YOLO26n 커스텀 모델** (LiteRT/TFLite) | `yolo26n_fp16.tflite` — 측면 응시자 + 노트북 + 부정행위 6 클래스 |
| 추론 엔진 | **TensorFlow Lite (LiteRT)** Interpreter | `org.tensorflow.lite.Interpreter` |
| 자세 평가 / 카운터 | 자체 Kotlin 모듈 (`PostureValidator`, `StabilityCounter`, `PostureGuide`) | 외부 의존성 없음 |
| UI 프레임워크 | **Jetpack Compose** + `graphicsLayer` 가로 회전 | Material3 |
| 화면 방향 제어 | `ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE` + `WindowInsetsControllerCompat` immersive | `core-ktx` |

YOLO 모델 [클래스 스키마](../AI/docs/class_schema.md):
```
0: book   1: cell_phone   2: earphone   3: examinee
4: extra_person   5: laptop   6: mask   7: smartwatch
```

이 중 카메라 세팅 단계는 `examinee` (3) + `laptop` (5) + `extra_person` (4) 만 사용. 나머지 부정행위 클래스는 시험 중 모니터링 흐름이 활용 (같은 모델 공유).

---

## 2. 사용자 흐름

```
홈 화면 — 사전 점검 카드 4 개 중 "카메라 세팅" 클릭
   │
   ▼
[Ready Phase]
   ┌─────────────────────────────────────────┐
   │ 전면 카메라 풀스크린 (셀카처럼 자기 모습)   │
   │ 가운데 안내 박스 + "시작하기" 버튼          │
   │  1. 응시자 측면에 폰을 거치               │
   │  2. 카메라 각도 30~45°                   │
   │  3. 응시자 + 노트북이 한 프레임             │
   └─────────────────────────────────────────┘
   │ "시작하기" 클릭 → viewModel.start()
   ▼
[Detecting Phase] — AI 자동 분석 시작
   ┌─────────────────────────────────────────┐
   │  ┌─                ─┐                    │
   │   응시자                  ← AF 브래킷 + 라벨
   │                                          │
   │  └─                ─┘                    │
   │                                          │
   │       ┌───── 자세교정 완료 ─────┐         │ ← 통과 시 페이드인
   │       └────────────────────────┘         │
   │       [● 응시자]  [● 노트북]  [● 안정성]   │ ← 펄스 → ✓
   └─────────────────────────────────────────┘
   │ 좌상단 홈 버튼 (5 게이트 모두 통과 + 3초 안정성 → onCompletedHomeClick)
   ▼
홈 화면 복귀 — 카메라 세팅 카드에 ✓ 완료 배지 + 초록 테두리
```

---

## 3. AI 검출 파이프라인 (매 프레임)

```
CameraX ImageAnalysis (KEEP_ONLY_LATEST 백프레셔)
   │ ImageProxy → Bitmap + rotationDegrees
   ▼
CameraSettingViewModel.onFrame(bitmap, rotation)
   │
   │ ① started 가드 (시작하기 클릭 전이면 즉시 반환)
   │ ② AtomicBoolean isProcessing 가드 (추론 중 새 프레임 드롭)
   │
   ▼
withContext(Dispatchers.Default)
   │
   ▼
detector.detectBlocking(bitmap, rotationDegrees = 0)
   │  • YOLO26n FP16 추론 (640×640 letterbox + 0~1 정규화)
   │  • rotationDegrees = 0 — 학습 데이터(가로 영상 프레임)와 동일 orientation
   │  • 출력: List<DetectionResult> (score ≥ 0.25, [0,1] 정규화 bbox)
   ▼
PostureValidator.validate(detections)
   │  5 게이트 평가:
   │   ① EXAMINEE_DETECTED   응시자 1명만, extra_person 0명
   │   ② EXAMINEE_HEIGHT     bbox 높이 50% ~ 95%
   │   ③ EXAMINEE_HEAD_VISIBLE   bbox.top ≥ 5% (머리 잘림 방지)
   │   ④ LAPTOP_DETECTED     노트북 1개+
   │   ⑤ LAPTOP_AREA         bbox 면적 5% ~ 40%
   ▼
StabilityCounter.update(allPassed)
   │  • 모두 통과 시 시작 시각 기록 / 시간 누적
   │  • 한 게이트라도 실패 시 progress 즉시 0 리셋
   │  • 3 초 도달 시 unlocked = true (이후 sticky — 사용자 검토 시간 확보)
   ▼
PostureGuide.pick(result)
   │  실패 사유 우선순위 1 개 멘트로 매핑 (8 종 + HoldSteady)
   │  예: NO_EXAMINEE → "자리에 앉아 주세요"
   │      EXAMINEE_TOO_SMALL → "카메라를 응시자 쪽으로 좀 더 가까이 두세요"
   ▼
CameraSettingUiState 갱신
   │  passedGates / failureReasons / examineeBbox / laptopBbox
   │  + stabilityProgress / stabilitySeconds
   │  + isReady / guideMessage
   │  + 파생 속성 isExamineeUpperOk / isLaptopOk / isStabilityOk / 측정값
   ▼
StateFlow 구독자 (Compose 화면) 자동 재구성 → 칩/마커/배너 갱신
```

---

## 4. 통과 기준 — 5 게이트 + 3 초 안정성

| 게이트 | 통과 조건 | 화면 체크리스트 |
|---|---|---|
| EXAMINEE_DETECTED | `examinee` (cls 3) 신뢰도 ≥ 0.30, `extra_person` 0 명 | **응시자** |
| EXAMINEE_HEIGHT | bbox 높이 0.50 ~ 0.95 (`PostureConfig.EXAMINEE_HEIGHT_MIN/MAX`) | **응시자** |
| EXAMINEE_HEAD_VISIBLE | bbox top ≥ 0.05 (`PostureConfig.EXAMINEE_TOP_MARGIN`) | **응시자** |
| LAPTOP_DETECTED | `laptop` (cls 5) 1 개+ | **노트북** |
| LAPTOP_AREA | bbox 면적 0.05 ~ 0.40 (`PostureConfig.LAPTOP_AREA_MIN/MAX`) | **노트북** |
| (안정성) | 위 5 게이트 동시 통과 상태가 **3.0 초 연속** | **안정성** |

체크리스트 ✅ 매핑:
- **응시자 상체 ✓** = EXAMINEE_DETECTED + EXAMINEE_HEIGHT + EXAMINEE_HEAD_VISIBLE
- **노트북 ✓** = LAPTOP_DETECTED + LAPTOP_AREA
- **안정성 ✓** = StabilityCounter.progress ≥ 1.0

---

## 5. 가이드 멘트 우선순위 (PostureGuide)

여러 게이트가 동시에 실패해도 **한 줄 가이드만** 표시. 우선순위 = "고치는 게 다른 항목의 전제가 되는 순서":

| # | 실패 사유 | 멘트 |
|---|---|---|
| 1 | NO_EXAMINEE | "자리에 앉아 주세요" |
| 2 | EXTRA_PERSON | "주변 사람이 화면에 보이지 않도록 해 주세요" |
| 3 | EXAMINEE_TOO_SMALL | "카메라를 응시자 쪽으로 좀 더 가까이 두세요" |
| 4 | EXAMINEE_HEAD_CUT | "카메라를 살짝 아래로 기울여 머리까지 보이게 해 주세요" |
| 5 | EXAMINEE_TOO_LARGE | "카메라를 응시자에서 살짝 멀리 두세요" |
| 6 | NO_LAPTOP | "노트북이 같이 보이도록 카메라 각도를 조정해 주세요" |
| 7 | LAPTOP_TOO_SMALL | "카메라를 노트북 쪽으로 조금 옮겨 주세요" |
| 8 | LAPTOP_TOO_LARGE | "카메라가 노트북에 너무 가깝습니다 — 살짝 멀리 두세요" |
| — | (모두 통과) | "좋습니다. 이대로 3초 유지해 주세요" (HoldSteady) |

---

## 6. 백프레셔 처리 (중요)

YOLO 추론은 ~100~200ms 소요. CameraX 가 매 33ms 마다 프레임을 주면 큐가 쌓일 위험.

```
CameraSettingViewModel.onFrame() {
    if (!started) return                                  // ① start() 전이면 무시
    if (!isProcessing.compareAndSet(false, true)) return  // ② 추론 중이면 드롭

    viewModelScope.launch {
        try {
            // YOLO 추론 + Validator + Counter + Guide
        } finally {
            isProcessing.set(false)                       // ③ 완료 후 다음 프레임 받을 준비
        }
    }
}
```

+ CameraX `ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST` 가 입력 측에서 1차로 드롭, ViewModel 에서 2차로 안전 보장.

---

## 7. 화면 이탈 시 자동 정리

```kotlin
DisposableEffect(Unit) {
    onDispose { viewModel.reset() }
}
```

`reset()` 호출 시:
- `started = false` → 새 프레임 무시
- `stabilityCounter.reset()` → 진행도/unlocked 모두 초기화
- `_uiState.value = CameraSettingUiState()` → UI 초기화

→ Story 5 의 AC "도중 뒤로 가면 완료 상태가 변하지 않는다 (재진입 시 다시 검증 필요)" 충족.

홈 화면 측의 `isCameraSettingCompleted` 상태는 사용자가 **"완료" 흐름으로 빠져나온 경우만** true 가 되고, 뒤로 가기 / 홈 버튼 (미완료) 흐름에서는 변경 없음.

---

## 8. 같은 모델, 세 흐름 공유

```
                  ┌─ assets/yolo26n_fp16.tflite (단일 5.4MB) ─┐
                  │   • 8 클래스 (book/cell_phone/.../laptop) │
                  │   • Input  [1,640,640,3] FLOAT32          │
                  │   • Output [1,300,6]   FLOAT32 (NMS 후)   │
                  └───────────────────────────────────────────┘
                                    ▲
              ┌─────────────────────┼─────────────────────┐
              │                     │                     │
   사전점검 — 자세 교정         사전점검 — 환경 360°       시험 중 — 라이브 모니터링
   (이 문서)                                              (proctoring)
   examinee + laptop            8 클래스 전부              부정행위 6 클래스
   PostureValidator             SnapshotAnalysis          ProctoringPipeline
```

→ AI 모델 fine-tune (예: 측면 학습 데이터 추가) 시 세 흐름 모두 영향. 부정행위 클래스 회귀 안 일어나는지 반드시 mAP 비교 검증 필요

---

## 9. 임계값 튜닝 포인트 한 페이지

```kotlin
MIN_DETECTION_SCORE       = 0.30f   // 게이트 평가에 쓰는 검출 신뢰도 하한
EXAMINEE_HEIGHT_MIN       = 0.50f   // 응시자 bbox 높이 비율 하한
EXAMINEE_HEIGHT_MAX       = 0.95f   // 응시자 bbox 높이 비율 상한
EXAMINEE_TOP_MARGIN       = 0.05f   // 머리 잘림 방지 — bbox.top 의 화면 위쪽 마진
LAPTOP_AREA_MIN           = 0.05f   // 노트북 bbox 면적 비율 하한
LAPTOP_AREA_MAX           = 0.40f   // 노트북 bbox 면적 비율 상한
```

- 안정성 누적 시간 (기본 3000ms).
- raw 신뢰도 컷오프 0.25 (모델 출력 단계).