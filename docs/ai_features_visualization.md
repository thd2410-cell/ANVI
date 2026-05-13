# ANVI AI 기능 시각화 자료

> 멘토 상담 / 발표 / 산출물 정리용 — 2026-04-27 (2026-05-12 갱신)

---

## 1. AI 기능 한눈에 보기 (Overview Matrix)

| # | 기능 | 모델/엔진 | 위치 | 입력 | 출력 | 처리 빈도 |
|---|------|----------|------|------|------|----------|
| 1 | **신분증 얼굴 검출** | ML Kit Face Detection (IdCardDetector) | 온디바이스 | 카메라 프레임 | 얼굴 bbox + 가이드용 검출 여부 | 30fps |
| 2 | **OCR (신분증 텍스트)** | ML Kit Korean Text Recognition | 온디바이스 | 신분증 비트맵 | 원시 한국어 텍스트 | 캡처 1회 |
| 3 | **OCR 파싱 (이름·생년월일)** | 자체 휴리스틱 (IdentityQueryGenerator) | 온디바이스 | OCR 원문 | 이름 + 생년월일 (정규식 + 블랙리스트) | 캡처 1회 |
| 4 | **얼굴 임베딩 (1:1 매칭)** | ArcFace ResNet-50 (FP16, LiteRT) | 온디바이스 | 정렬된 112×112 비트맵 | 512-d 임베딩 | 캡처 1회 + 라이브 0.5s마다 |
| 5 | **얼굴 검출 + 랜드마크 + eyeOpen** | ML Kit Face Detection | 온디바이스 | 비트맵 | bbox + 5점 랜드마크 + 눈 뜸 확률 | 라이브 매 프레임 |
| 6 | **라이브니스** | BlinkDetector (eyeOpenProbability 기반) | 온디바이스 | 양 눈 뜸 확률 | 깜빡임 사이클 카운트 | 라이브 매 프레임 |
| 7 | **시퀀스 매칭 판정** | SequenceVerifier (cosine 5장 통계) | 온디바이스 | 5 프레임 cosine 점수 | PASS/FAIL | 5 장 누적 후 |
| 8 | **부정행위 객체 검출** | YOLO26n 커스텀 (yolo26n_fp16.tflite) | **온디바이스** (LiteRT) | 카메라 프레임 | 8 클래스 bbox + 신뢰도 | 시험 중 라이브 |
| 9 | **사전점검 — 자세 자동 검증** | 위 YOLO + PostureValidator + StabilityCounter | 온디바이스 | 카메라 프레임 | 5 게이트 + 3초 안정성 + 가이드 멘트 | 30fps (백프레셔 적용) |
| 10 | **사전점검 — 환경 360° 분석** | 위 YOLO + SnapshotAnalysis | 온디바이스 | 12 장 스냅샷 | 부정행위 클래스 검출 결과 | 1회 일괄 |

---

## 2. 전체 인증 파이프라인 (Flow Diagram)

```mermaid
flowchart TD
    Start([응시자 시험 입장]) --> Home[홈 화면<br/>사전점검 4개 카드]

    Home --> ID[신분증 촬영 화면]
    Home --> Env[주변 환경 360° 촬영]
    Home --> Cam[카메라 세팅 — 자세 검증]

    ID --> IdFace[IdCardDetector<br/>ML Kit Face Detection<br/>신분증 안 얼굴 사진 검출]
    ID --> OCR[OcrAnalysisEngine<br/>ML Kit Korean OCR]
    OCR --> Parse[IdentityQueryGenerator<br/>정규식 + 휴리스틱<br/>이름·생년월일 파싱]
    IdFace --> Ref[FaceVerificationPipeline.computeReference<br/>1.5× crop → ArcFace 임베딩 512-d]
    Ref --> RefStore[(FaceReferenceStore<br/>임베딩 in-memory)]

    Parse --> Confirm[OCR 결과 확인 화면]
    Confirm --> Live[얼굴 인증 화면<br/>전면 카메라]

    Live --> MlKit[MlKitFaceDetector<br/>bbox + 5점 랜드마크<br/>+ eyeOpenProbability]
    MlKit --> Gate[FaceQualityGate<br/>면적/yaw/roll/조도/블러]
    Gate --> Align[FaceAligner<br/>양 눈 2점 affine warp → 112×112]
    Align --> Embed[ArcFaceEmbedder<br/>FP16 ResNet-50<br/>→ 512-d L2 정규화]
    Embed --> Cos[cosine similarity]
    RefStore --> Cos

    Cos --> Seq[SequenceVerifier<br/>5장 누적 통계<br/>median/min/std]
    MlKit --> Blink[BlinkDetector<br/>open↔closed 사이클]
    Seq -->|embedding pass| Decide{판정}
    Blink -->|≥ 1회| Decide
    Decide -->|둘 다 PASS| Pass([본인 인증 완료])
    Decide -->|FAIL| Live

    Env --> Env360[EnvironmentScanViewModel<br/>360° 회전 + 12장 캡처<br/>→ YOLO 8 클래스 분석]
    Cam --> Posture[CameraSettingViewModel<br/>YOLO 매 프레임<br/>→ PostureValidator 5 게이트<br/>→ StabilityCounter 3초]

    style Pass fill:#9f9,stroke:#393
    style RefStore fill:#ff9,stroke:#993
    style Embed fill:#9cf,stroke:#369
    style Cos fill:#9cf,stroke:#369
    style OCR fill:#fcf,stroke:#939
    style Parse fill:#fcf,stroke:#939
    style Posture fill:#fc9,stroke:#963
    style Env360 fill:#fc9,stroke:#963
```

---

## 3. 기술 선택 비교표 (Why these models?)

### 3-1. 얼굴 임베딩 (1:1 매칭) 후보 비교

| 후보 | 모델 크기 | 추론 속도 (모바일) | 정확도 | 학습 필요 | 채택 |
|------|----------|-------------------|--------|----------|------|
| OpenCV Haar Cascade | ~2MB | 빠름 | 낮음 | ❌ | ❌ |
| dlib 68-landmark + 자체 기하 비교 | ~95MB | 느림 | 중간 | ❌ | ❌ |
| FaceNet (TFLite) | ~20MB | 중간 | 높음 | ❌ | ❌ |
| MediaPipe Face Landmarker + 자체 기하 비교 | ~3MB | 30fps | 중간 | ❌ | ❌ (분포 불안정) |
| ArcFace ResNet-50 FP32 | ~100MB | 느림 | 매우 높음 | ❌ | ❌ (Play Store 100MB 룰) |
| **ArcFace ResNet-50 FP16** | **~83MB** | 중간 | **매우 높음 (LFW 99.8%)** | ❌ | ✅ |

**선택 이유**: 정확도 손실 거의 없이 Play Store 100MB 룰 통과 + InsightFace 공개 가중치 (Apache-2.0) 그대로 사용 → 자체 학습 비용 0. 검출/랜드마크는 ML Kit Face 가 담당해 별도 모델 부담 없음.

### 3-2. 얼굴 검출 후보 비교 (검출기만)

| 후보 | 모델 크기 | 5점 랜드마크 | eyeOpenProbability | 채택 |
|------|----------|------------|-------------------|------|
| BlazeFace (MediaPipe) | ~3MB | ✅ | ❌ (별도) | △ |
| RetinaFace TFLite | ~5MB | ✅ | ❌ | ❌ (현재 보류) |
| **ML Kit Face Detection** | **0 (Play services 내장)** | **✅** | **✅** | ✅ |

**선택 이유**: 검출 + 5점 랜드마크 (ArcFace 정렬용) + 눈 뜸 확률 (라이브니스 깜빡임용) 을 한 번에 제공. 별도 자산 번들 0.

### 3-3. 텍스트 추출 후보 비교

| 후보 | 한국어 정확도 | 온디바이스 | 후처리 복잡도 | 채택 |
|------|-------------|----------|--------------|------|
| Tesseract | 낮음 | ✅ | 매우 높음 | ❌ |
| Google Vision API | 높음 | ❌ (클라우드) | 낮음 | ❌ (오프라인 필요) |
| **ML Kit Korean Recognition + 자체 정규식 파서** | **높음** | ✅ | 중간 | ✅ |

**선택 이유**: ML Kit OCR 원문을 [`IdentityQueryGenerator`](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/IdentityQueryGenerator.kt) 가 정규식 + 라인 단위 휴리스틱 + 블랙리스트로 파싱. 신분증 라벨 (`이름:`, `주민번호:`) 우선 매칭 + 운전면허 번호 패턴 회피 + 한글 이름 후보 + 날짜 유효성 검증. VLM (Gemma-4) 도 검토했으나 정규식이 충분히 강건해 별도 모델 부담 없는 길로 결정.

### 3-4. 객체 검출 (부정행위 + 자세 검증) 후보 비교

| 후보 | 모델 크기 | 추론 속도 | 클래스 | 채택 |
|------|----------|----------|--------|------|
| YOLO COCO (공개) | ~5MB INT8 | 100~200ms | 80 (person/laptop 등) | ❌ (부정행위 도메인 부재) |
| ANVI 커스텀 8 클래스 (YOLO26n) | **5.4MB FP16** | 100~200ms | 8 (book/cell_phone/earphone/examinee/extra_person/laptop/mask/smartwatch) | ✅ |

**선택 이유**: 시험 응시 컨텍스트 특화 클래스 (응시자 분류, 부정행위 의심 객체) 가 필요. 커스텀 데이터셋으로 fine-tune. 같은 모델을 사전점검 (자세 검증, 환경 360°) + 시험 중 모니터링 세 흐름이 공유.

---

## 4. 핵심 파라미터 / 임계값 한 페이지 요약

```
┌─────────────────────────────────────────────────────────────┐
│ 신분증 얼굴 검출 (IdCardDetector — ML Kit Face)              │
├─────────────────────────────────────────────────────────────┤
│ 성능 모드                 PERFORMANCE_MODE_FAST              │
│ 얼굴 미검출 시            UI 가이드 (사진 영역 안 잡힘)        │
│ 검출 후                   가장 큰 bbox 1.5x crop → ArcFace   │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ ArcFace 임베딩 (FaceVerificationPipeline)                    │
├─────────────────────────────────────────────────────────────┤
│ 모델                      w600k_r50_fp16.tflite (~83MB)      │
│ 입력 정렬                 양 눈 2점 affine warp → 112×112    │
│ 정규화                    (pixel - 127.5) / 128.0, RGB       │
│ 출력 차원                 512 (L2 normalized)                 │
│ 비교                      cosine similarity                   │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 시퀀스 판정 (SequenceVerifier) — FaceVerificationConfig      │
├─────────────────────────────────────────────────────────────┤
│ target                    5 장                                │
│ medianTh                  ≥ 0.32                              │
│ minTh                     ≥ 0.25                              │
│ countTh / countRatio      ≥ 0.30 / 60% (3 장)                 │
│ stdMax                    ≤ 0.15                              │
│ SAMPLE_INTERVAL_NS        500,000,000 (0.5 초 간격)            │
│ MAX_DURATION_MS           8,000 (8 초 타임아웃)                │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 라이브 품질 게이트 (FaceQualityGate)                          │
├─────────────────────────────────────────────────────────────┤
│ 얼굴 면적 비율            0.20 ~ 0.65                         │
│ Yaw (정면 정도)           < 0.30                              │
│ Roll (기울임)             < 12°                               │
│ Luma (조도 평균)          60 ~ 200                            │
│ BlurVar (블러 분산)       ≥ 250                               │
│ (Static — 신분증 안 사진) 면적 0.015~0.85, 더 느슨            │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 라이브니스 (BlinkDetector)                                   │
├─────────────────────────────────────────────────────────────┤
│ openTh                    > 0.70 (눈 뜸 판정)                 │
│ closedTh                  < 0.30 (눈 감음 판정)               │
│ BLINK_REQUIRED            1 회 사이클 (open→closed→open)      │
│ BLINK_DEADLINE_MS         10,000 (10 초 안에)                  │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 사전점검 자세 검증 (PostureValidator + StabilityCounter)      │
├─────────────────────────────────────────────────────────────┤
│ MIN_DETECTION_SCORE       0.30 (게이트 신뢰도 하한)            │
│ EXAMINEE_HEIGHT_MIN/MAX   0.50 ~ 0.95                         │
│ EXAMINEE_TOP_MARGIN       0.05 (머리 잘림 방지)                │
│ LAPTOP_AREA_MIN/MAX       0.05 ~ 0.40                         │
│ 안정성 누적 시간           3.0 초 (sticky unlock)              │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ YOLO 추론 (ObjectDetector — 공용)                            │
├─────────────────────────────────────────────────────────────┤
│ 모델                      yolo26n_fp16.tflite (~5.4MB)        │
│ 입력 텐서                 [1, 640, 640, 3] FLOAT32 (letterbox)│
│ 출력 텐서                 [1, 300, 6] FLOAT32 (NMS 후)        │
│ raw 신뢰도 컷오프         ≥ 0.25                              │
│ 회전 처리                 rotationDegrees = 0 (가로 영상 학습) │
│ 추론 시간                 100~200ms (디바이스별)               │
└─────────────────────────────────────────────────────────────┘
```

---

## 5. Android ↔ AI 모듈 의존성 그래프

```mermaid
graph LR
    subgraph "UI Layer"
        IDScreen[IdentityVerificationScreen]
        FaceScreen[FaceVerificationScreen]
        CamScreen[CameraSettingScreen]
        EnvScreen[EnvironmentCaptureScreen]
    end

    subgraph "ViewModel Layer"
        IDVM[IdentityVerificationViewModel]
        FaceVM[FaceVerificationViewModel]
        CamVM[CameraSettingViewModel]
        EnvVM[EnvironmentScanViewModel]
    end

    subgraph "Core AI - Face"
        IDFD[IdCardDetector<br/>ML Kit Face]
        MKFD[MlKitFaceDetector<br/>+ landmark + eyeOpen]
        FQG[FaceQualityGate<br/>Live/Static]
        FA[FaceAligner<br/>2-pt affine warp]
        AFE[ArcFaceEmbedder<br/>FP16 ResNet-50]
        FVP[FaceVerificationPipeline<br/>facade]
        SV[SequenceVerifier<br/>5장 통계]
        BD[BlinkDetector<br/>liveness]
        FRS[FaceReferenceStore<br/>임베딩 in-memory]
    end

    subgraph "Core AI - OCR"
        OCR[OcrAnalysisEngine<br/>ML Kit Korean]
        IQG[IdentityQueryGenerator<br/>정규식+휴리스틱]
    end

    subgraph "Core AI - Posture"
        OD[ObjectDetector<br/>YOLO26n FP16]
        PV[PostureValidator<br/>5 게이트]
        SC[StabilityCounter<br/>3초 누적]
        PG[PostureGuide<br/>우선순위 멘트]
    end

    IDScreen --> IDVM
    FaceScreen --> FaceVM
    CamScreen --> CamVM
    EnvScreen --> EnvVM

    IDVM --> IDFD
    IDVM --> OCR
    IDVM --> IQG
    IDVM --> FVP

    FaceVM --> FVP
    FaceVM --> SV
    FaceVM --> BD
    FaceVM --> FRS

    FVP --> MKFD
    FVP --> FQG
    FVP --> FA
    FVP --> AFE
    FVP -. reference .-> FRS

    OCR -. raw text .-> IQG

    CamVM --> OD
    CamVM --> PV
    CamVM --> SC
    CamVM --> PG

    EnvVM --> OD

    style AFE fill:#9cf
    style OD fill:#fc9
    style FRS fill:#ff9
    style FVP fill:#9cf
```

---

## 6. AI 처리 타임라인 (Frame-by-Frame)

### 6-1. 얼굴 인증 라이브 매칭

```
시간축 (ns) →   0     500ms   1s    1.5s   2s    2.5s
              ┌──────┬──────┬──────┬──────┬──────┬──────┐
샘플           │ #1   │ #2   │ #3   │ #4   │ #5   │      │
              └──────┴──────┴──────┴──────┴──────┴──────┘

CameraX        ▓     ▓     ▓     ▓     ▓             0.5초 간격
ML Kit Face    ░░░   ░░░   ░░░   ░░░   ░░░           bbox + 랜드마크
QualityGate    ▓     ▓     ▓     ▓     ▓
2pt Align      ▓     ▓     ▓     ▓     ▓
ArcFace        ░░░░░ ░░░░░ ░░░░░ ░░░░░ ░░░░░         512-d
cosine vs ref  ▓     ▓     ▓     ▓     ▓
                                       ▲
                                       └─ 5장 누적 → SequenceVerifier.decide()
                                          + BlinkDetector.isSatisfied()
                                          → MATCHED / MISMATCH emit
```

### 6-2. 사전점검 자세 검증

```
시간축 (ms) →   0    33   66   99   132  165  198  231  264  297  330
              ┌────┬────┬────┬────┬────┬────┬────┬────┬────┬────┬────┐
Frame N        │ #1 │ #2 │ #3 │ #4 │ #5 │ #6 │ #7 │ #8 │ #9 │ #10│#11│
              └────┴────┴────┴────┴────┴────┴────┴────┴────┴────┴────┘

CameraX        ▓▓▓                                                    KEEP_ONLY_LATEST
isProcessing   ▓                                          ▓           AtomicBoolean
YOLO 추론      ░░░░░░░░░░░░░░░░░░                        ░░░░░░░       100~200ms
Validator                       ▓                              ▓     5 게이트
Counter                         ▓                              ▓     accumulate
StateFlow                       ▓                              ▓     UI 갱신

                                ▲
                                └─ frame 1 처리 중 → frame 2~7 자동 드롭
                                   frame 8 도착 → 새 추론 시작
```

---

## 7. 알려진 트러블슈팅 / 정확도 이슈

| ID | 증상 | 원인 | 조치 | 상태 |
|----|------|------|------|------|
| TBS-001 | 본인-본인 cosine median 0.36 (표준 0.6+ 대비 낮음) | 신분증 안 작은 얼굴 + 2점 정렬 한계 + 인쇄 vs 라이브 도메인 갭 | SEQ 임계값을 실측 분포에 맞춰 보수적 조정 | ✅ 적용 |
| TBS-002 | 단일 프레임 스파이크 오탐 | 1 프레임 노이즈 | SequenceVerifier 5 장 누적 + std 상한 | ✅ 적용 |
| TBS-003 | 신분증 안 얼굴 검출 실패 (~3% 면적) | ML Kit Face 작은 얼굴 한계 | 1.5× padding crop 후 재검출 | ✅ 적용 |
| TBS-004 | 타인 분포 미측정 | 본인 vs 본인 만 측정 — FAR 정량 검증 부재 | N×N 매트릭스 측정 + EER 임계값 산출 | ⚠️ 미수행 |
| TBS-005 | 깜빡임 1회로 영상 재생 스푸핑 미차단 | eye-blink 만으로는 부족 | 머리 회전 챌린지 / 3D depth 검토 | ⚠️ 향후 |
| TBS-006 | 사전점검 카메라 세팅 측면 응시자 검출 0 | YOLO 학습 도메인 (정면) 과 시연 시점 (측면) 미스매치 | 측면 영상 fine-tune 진행 중 | 🔄 진행중 |
| TBS-007 | 전면 카메라 셀카 미러링 vs 검출 좌표 불일치 | PreviewView 자동 미러링, ImageAnalysis 원본 | PostureDetectionMarker 가 bbox x 좌표 미러링 보정 | ✅ 적용 |

---

## 8. 정확도 검증 시나리오 (테스트 매트릭스)

| 시나리오 | 기대 결과 | 현재 결과 |
|---------|----------|----------|
| 본인이 본인 신분증으로 인증 | SequenceVerifier PASS + blink ≥ 1 | ✅ 본인 median 0.36 ± 0.01 |
| 타인이 본인 신분증으로 인증 | 차단 | ⚠️ 분포 미측정 (FAR 미정) |
| 신분증 사진 들고 인증 (스푸핑) | 차단 (라이브니스) | ✅ blink 미감지 시 차단 |
| 마스크 착용 후 인증 | yaw / 정면 게이트 실패 → 차단 | — (실측 필요) |
| 안경 착용 후 인증 | PASS 가능해야 함 | — (실측 필요) |
| 어두운 환경 인증 | 품질 게이트 실패 → "조명 어둡습니다" | ✅ |
| 카메라 세팅 — 측면 응시자 + 노트북 | 5 게이트 + 3 초 → 완료 | ⚠️ 측면 모델 학습 대기 |
| 카메라 세팅 — 한 게이트라도 실패 | 대응 가이드 멘트 노출 | ✅ |
| 환경 360° — 부정행위 객체 검출 | 위반 클래스 노출 + 재촬영 강제 | ✅ |

---

## 9. 발표 한 줄 요약 슬라이드

```
╔════════════════════════════════════════════════════════════════════╗
║                                                                      ║
║   ANVI 응시 흐름 = 10개 AI 모듈의 100% 온디바이스 파이프라인           ║
║                                                                      ║
║   [신분증]  ML Kit OCR + 정규식 파서                                  ║
║   [얼굴]    ML Kit Face → ArcFace ResNet-50 FP16 (512-d cosine)      ║
║             + SequenceVerifier (5장 통계) + BlinkDetector (라이브니스) ║
║   [환경]    YOLO26n 커스텀 8 클래스 (360° 12 장 일괄 분석)             ║
║   [자세]    YOLO26n + PostureValidator (5 게이트) + 3초 안정성        ║
║   [모니터]  YOLO26n (시험 중 라이브 부정행위 감지)                     ║
║                                                                      ║
║   ✓ 100% 온디바이스 — 신분증/얼굴 외부 전송 없음                       ║
║   ✓ Play Store 100MB 룰 통과 (FP16 양자화)                            ║
║   ✓ 정확도 LFW 99.8% (ArcFace)                                        ║
║   ✓ 같은 YOLO 모델 3 흐름 공유 — fine-tune 시 통합 영향                ║
║                                                                      ║
╚════════════════════════════════════════════════════════════════════╝
```

---

*이 문서는 발표/멘토 미팅/산출물 제출용 시각 자료입니다.*

**기술 상세:**
- 신원 인증 (OCR + 얼굴): [`identity_verification_overview.md`](identity_verification_overview.md)
- 사전점검 카메라 세팅 (자세 검증): [`camera_setting_implementation.md`](camera_setting_implementation.md)
- YOLO 모델 학습/배포: [`../AI/README.md`](../AI/README.md), [`../AI/docs/class_schema.md`](../AI/docs/class_schema.md)
