# ANVI AI 기능 시각화 자료

> 멘토 상담 / 발표 / 산출물 정리용 — 2026-04-27

---

## 1. AI 기능 한눈에 보기 (Overview Matrix)

| # | 기능 | 모델/엔진 | 위치 | 입력 | 출력 | 처리 빈도 |
|---|------|----------|------|------|------|----------|
| 1 | **신분증 검출** | YOLO (ObjectDetector) | 온디바이스 | 카메라 프레임 | 카드 bbox + 신뢰도 | 30fps |
| 2 | **얼굴 랜드마크** | MediaPipe Face Landmarker | 온디바이스 | 비트맵 | 468 포인트 + 블렌드쉐이프 | 30fps |
| 3 | **신원 비교** | 자체 기하학 분석 (FaceIdentityAnalyzer) | 온디바이스 | 랜드마크 2개 셋 | 유사도 0~1 | 30fps |
| 4 | **시선 감지** | MediaPipe 블렌드쉐이프 | 온디바이스 | 블렌드쉐이프 | 5방향 분류 | 30fps |
| 5 | **OCR** | ML Kit Korean Text Recognition | 온디바이스 | 신분증 비트맵 | 원시 한국어 텍스트 | 캡처 1회 |
| 6 | **VLM 정제** | Gemma-4 (LiteRT-LM) | 온디바이스 | OCR 원문 | 이름 + 생년월일 | 캡처 1회 |
| 7 | **부정행위 검출** | YOLO26n (커스텀) | 서버 | 시험 영상 | 8클래스 분류 | 서버 일괄 |

---

## 2. 전체 인증 파이프라인 (Flow Diagram)

```mermaid
flowchart TD
    Start([응시자 시험 입장]) --> ID[신분증 촬영 화면]

    ID --> YOLO[YOLO ObjectDetector<br/>카드 영역 검출]
    YOLO -->|면적 0.15~0.6| MP1[MediaPipe<br/>얼굴 랜드마크 추출]
    YOLO -->|면적 < 0.15| Far[가이드: 가까이]
    YOLO -->|면적 > 0.6| Close[가이드: 멀리]
    Far --> ID
    Close --> ID

    MP1 --> Profile[FaceIdentityAnalyzer<br/>11개 기하 특징 추출]
    MP1 --> OCR[ML Kit OCR<br/>한국어 텍스트 추출]

    OCR --> VLM[Gemma-4 VLM<br/>이름·생년월일 정규화]
    Profile --> Ref[(기준 프로파일<br/>List Float×11)]

    VLM --> Confirm[OCR 결과 확인 화면]
    Confirm --> Live[얼굴 인증 화면<br/>전면 카메라]

    Live --> MP2[MediaPipe<br/>실시간 랜드마크]
    MP2 --> Cur[현재 프로파일 추출]
    Cur --> Sim[유사도 계산<br/>가중 거리 + 비선형 매핑]
    Ref --> Sim

    Sim -->|≥90% 10프레임 연속| Pass([본인 인증 완료])
    Sim -->|< 90%| Live

    MP2 --> Gaze[GazeDetector<br/>시선 방향]
    Gaze -.표시.-> Live

    style Pass fill:#9f9,stroke:#393
    style Ref fill:#ff9,stroke:#993
    style YOLO fill:#9cf,stroke:#369
    style MP1 fill:#9cf,stroke:#369
    style MP2 fill:#9cf,stroke:#369
    style VLM fill:#fcf,stroke:#939
    style OCR fill:#fcf,stroke:#939
```

---

## 3. 기술 선택 비교표 (Why these models?)

### 3-1. 얼굴 검출/임베딩 후보 비교

| 후보 | 모델 크기 | 추론 속도 (모바일) | 정확도 | 학습 필요 | 채택 여부 |
|------|----------|-------------------|--------|----------|----------|
| OpenCV Haar Cascade | ~2MB | 빠름 | 낮음 | ❌ | ❌ |
| dlib 68-landmark | ~95MB | 느림 | 중간 | ❌ | ❌ |
| FaceNet (TFLite) | ~20MB | 중간 | **높음** | ❌ | ❌ (앱 용량) |
| ArcFace | ~100MB | 느림 | **매우 높음** | ❌ | ❌ (용량) |
| **MediaPipe Face Landmarker** | **~3MB** | **30fps** | **중간(랜드마크)** | ❌ | ✅ |

**선택 이유**: 경량 + 30fps 실시간 + 468 랜드마크 + 블렌드쉐이프 동시 제공 → 기하학적 비교 + 시선/표정 감지 동시에 활용 가능

### 3-2. 텍스트 추출 후보 비교

| 후보 | 한국어 정확도 | 온디바이스 | 후처리 복잡도 | 채택 |
|------|-------------|----------|--------------|------|
| Tesseract | 낮음 | ✅ | 매우 높음 | ❌ |
| Google Vision API | 높음 | ❌ (클라우드) | 낮음 | ❌ (오프라인 필요) |
| **ML Kit Korean Recognition** | **높음** | ✅ | 중간 | ✅ |
| **+ Gemma-4 후처리** | **매우 높음** | ✅ | **낮음** | ✅ |

**선택 이유**: ML Kit 단독으로는 줄바꿈/노이즈 처리 어려움 → VLM이 자연어로 정제하면 정규식 하드코딩 불필요

---

## 4. 핵심 파라미터 / 임계값 한 페이지 요약

```
┌─────────────────────────────────────────────────────────────┐
│ 신분증 검출 (YOLO)                                            │
├─────────────────────────────────────────────────────────────┤
│ confidence 임계값         > 0.4f                              │
│ 화면 점유 면적            0.15f ~ 0.60f                       │
│   • < 0.15f → "TOO_FAR" 가이드                                │
│   • > 0.60f → "TOO_CLOSE" 가이드                              │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 얼굴 랜드마크 (MediaPipe)                                     │
├─────────────────────────────────────────────────────────────┤
│ 모드                      LIVE_STREAM (비동기)                │
│ 검출 얼굴 수              1                                   │
│ 블렌드쉐이프              ON (52개)                            │
│ 랜드마크 수               468                                  │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 유사도 계산                                                   │
├─────────────────────────────────────────────────────────────┤
│ 공식                      sim = 1 / (1 + (dist × 1.8)²)       │
│ penalty factor            1.8f  (원래 2.5f → 완화)            │
│ 내부 기준선               0.60f (READY 표시)                  │
│ 자동 캡처 임계값          0.90f                               │
│ 연속 프레임 요구          10 frames (~0.3-0.5초)              │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ 시선 감지 (블렌드쉐이프)                                      │
├─────────────────────────────────────────────────────────────┤
│ upScore 임계값            > 0.35f → "상단"                    │
│ downScore 임계값          > 0.45f → "하단"                    │
│ 좌/우 임계값              ±0.45f → "좌측"/"우측"              │
│ 기본값                   "정면 주시"                          │
└─────────────────────────────────────────────────────────────┘
```

---

## 5. 11개 기하학적 특징벡터 시각화

```
            (10) 이마 ●
                     │
        (105)●─●─●(334)
        눈썹L         눈썹R
            │         │
       (33)●─────────●(263)  ← 정규화 기준 (faceWidth)
       왼눈           오른눈
            ╲       ╱
       (102)●  (1) ●  ●(331)  코좌-코끝-코우
            ╲   │   ╱
             ╲  │  ╱
              ╲ │ ╱
       (61)●───●(0)───●(291)  입좌-입위-입우
                │
               ●(17)          입아래
                │
                │
            (152)●            턱
```

**11개 특징과 가중치:**

| # | 거리 | 가중치 | 의미 |
|---|------|-------|------|
| 1 | 왼쪽눈 ↔ 코끝 | 1.5 | 눈-코 비율 (좌) |
| 2 | 오른쪽눈 ↔ 코끝 | 1.5 | 눈-코 비율 (우) |
| 3 | 입좌 ↔ 입우 | 1.2 | 입 너비 |
| 4 | 이마 ↔ 턱 | **2.0** ⭐ | 얼굴 전체 높이 |
| 5 | 코끝 ↔ 턱 | 1.5 | 하관 길이 |
| 6 | 왼눈 ↔ 왼쪽 눈썹 | 1.0 | 눈썹 높이 (좌) |
| 7 | 오른눈 ↔ 오른쪽 눈썹 | 1.0 | 눈썹 높이 (우) |
| 8 | 코좌 ↔ 코우 | 1.0 | 코 너비 |
| 9 | 코끝 ↔ 입위 | 1.2 | 인중 길이 |
| 10 | 입위 ↔ 입아래 | 0.8 | 입술 두께 |
| 11 | 왼눈 ↔ 오른눈 | 1.0 | 미간 (정규화 기준) |

---

## 6. Android ↔ AI 모듈 의존성 그래프

```mermaid
graph LR
    subgraph "UI Layer"
        IDScreen[IdentityVerificationScreen]
        FaceScreen[FaceVerificationScreen]
    end

    subgraph "ViewModel Layer"
        IDVM[IdentityVerificationViewModel]
        FaceVM[FaceVerificationViewModel]
    end

    subgraph "Core AI Layer"
        FAE[FaceAnalysisEngine<br/>MediaPipe Wrapper]
        FIA[FaceIdentityAnalyzer<br/>11-feature Geometry]
        GD[GazeDetector<br/>Blendshape-based]
        OCR[OcrAnalysisEngine<br/>ML Kit Korean]
        VLM[VlmInferenceEngine<br/>Gemma-4 LiteRT-LM]
        IQG[IdentityQueryGenerator<br/>Prompt + Parsing]
        OD[ObjectDetector<br/>YOLO Card]
    end

    IDScreen --> IDVM
    FaceScreen --> FaceVM

    IDVM --> OD
    IDVM --> FAE
    IDVM --> FIA
    IDVM --> OCR
    IDVM --> VLM
    IDVM --> IQG

    FaceVM --> FAE
    FaceVM --> FIA
    FaceVM --> GD

    FAE -. result .-> FIA
    FAE -. result .-> GD
    OCR -. raw text .-> IQG
    IQG -. prompt .-> VLM
    VLM -. response .-> IQG

    style FIA fill:#ff9
    style VLM fill:#fcf
    style FAE fill:#9cf
```

---

## 7. AI 처리 타임라인 (Frame-by-Frame)

```
시간축 (ms) →    0    33   66   99   132  165  198  231  264  297  330
              ┌─────┬─────┬─────┬─────┬─────┬─────┬─────┬─────┬─────┬─────┐
Frame N       │ #1  │ #2  │ #3  │ #4  │ #5  │ #6  │ #7  │ #8  │ #9  │ #10 │
              └─────┴─────┴─────┴─────┴─────┴─────┴─────┴─────┴─────┴─────┘

CameraX       ▓▓▓▓▓▓ 비트맵 캡처
회전 보정      ▓ rotateToUpright
MediaPipe     ░░░░░░░░░░░░░ 비동기 추론 (LIVE_STREAM)
콜백 수신                    ▓ onResult
유사도 계산                  ▓ getSimilarity
UI 업데이트                   ▓ StateFlow.update

                                    ▲
                                    └─ 90% 이상이면
                                       matchingFrameCount++
                                       (10프레임 연속 시 자동 캡처)
```

---

## 8. 알려진 트러블슈팅 / 정확도 이슈

| ID | 증상 | 원인 | 조치 | 상태 |
|----|------|------|------|------|
| TBS-001 | 동일 인물 유사도 60~70% | 카메라 어안 왜곡 + 2D-3D 차이 | penalty 2.5f → 1.8f | ✅ 적용 |
| TBS-002 | 단일 프레임 스파이크 오탐 | 1프레임 노이즈 | 10프레임 연속 조건 추가 | ✅ 적용 |
| TBS-003 | 신분증 얼굴 인식 실패 | 인쇄 품질 저하 | — | ⚠️ 미해결 |
| TBS-004 | VLM 초기 로딩 3~5초 | Gemma-4 모델 크기 | 백그라운드 프리로드 | ✅ 적용 |
| TBS-005 | 유사도 5% 고정 | 디버깅 중 (reference profile 품질 의심) | 로그 추가 | 🔍 진단중 |
| TBS-006 | 8자리/구분자 생년월일 파싱 실패 | 정규식 6자리만 매칭 | 다단계 폴백 + VLM 프롬프트 개선 | ✅ 적용 |

---

## 9. 정확도 검증 시나리오 (테스트 매트릭스)

| 시나리오 | 기대 결과 | 현재 결과 |
|---------|----------|----------|
| 본인이 본인 신분증으로 인증 | sim ≥ 90%, 통과 | ⚠️ 5% 고정 (디버깅 중) |
| 타인이 본인 신분증으로 인증 | sim < 60%, 차단 | — |
| 신분증 사진 들고 인증 (스푸핑) | sim < 60%, 차단 | — |
| 마스크 착용 후 인증 | sim < 60% (마스크 경고) | — |
| 안경 착용 후 인증 | sim ≥ 90% (가능해야) | — |
| 어두운 환경 인증 | 검출 실패 → 가이드 | — |

---

## 10. 발표 한 줄 요약 슬라이드 (최종)

```
╔══════════════════════════════════════════════════════════════╗
║                                                                ║
║   ANVI 본인 인증 = 7개 AI 모듈의 온디바이스 파이프라인          ║
║                                                                ║
║   ┌──────┐  ┌──────┐  ┌──────┐  ┌──────┐  ┌──────┐           ║
║   │ YOLO │→ │ MP   │→ │ FIA  │→ │ OCR  │→ │ VLM  │           ║
║   │ Card │  │Marks │  │Match │  │ Text │  │Parse │           ║
║   └──────┘  └──────┘  └──────┘  └──────┘  └──────┘           ║
║                                                                ║
║   ✓ 100% 온디바이스 (개인정보 외부 전송 없음)                   ║
║   ✓ 30fps 실시간 처리                                           ║
║   ✓ 468 랜드마크 기반 11-feature 기하학 비교                    ║
║   ✓ Gemma-4 VLM으로 한국어 OCR 정제                             ║
║                                                                ║
╚══════════════════════════════════════════════════════════════╝
```

---

*이 문서는 발표/멘토 미팅/산출물 제출용 시각 자료입니다.*
*기술 상세는 [face_verification_technical_doc.md](face_verification_technical_doc.md) 참조.*
