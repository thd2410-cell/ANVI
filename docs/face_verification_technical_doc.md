# 얼굴 인증 기능 기술 문서

> 작성일: 2026-04-27  
> 목적: 멘토 기술 상담 — 정확도 이슈 트러블슈팅

---

## 목차

1. [기능 개요](#1-기능-개요)
2. [기술 선택 이유](#2-기술-선택-이유)
3. [전체 구현 흐름](#3-전체-구현-흐름)
4. [핵심 알고리즘 상세](#4-핵심-알고리즘-상세)
5. [주요 파라미터 및 임계값](#5-주요-파라미터-및-임계값)
6. [트러블슈팅 이력](#6-트러블슈팅-이력)
7. [현재 정확도 문제 분석](#7-현재-정확도-문제-분석)
8. [멘토님께 의논하고 싶은 사항](#8-멘토님께-의논하고-싶은-사항)

---

## 1. 기능 개요

**목적:** 온라인 시험 응시 전, 수험생이 본인인지 확인하는 사전 인증 절차

**2단계 인증 구조:**

```
[1단계] 신분증 촬영
  └─ ID 카드 인식 → 얼굴 랜드마크 추출 → 기준 프로파일 저장

[2단계] 실시간 얼굴 인증
  └─ 라이브 카메라 → 얼굴 랜드마크 추출 → 기준 프로파일과 유사도 비교 → 통과/실패
```

---

## 2. 기술 선택 이유

### 2-1. MediaPipe Face Landmarker 선택 이유

| 후보 | 탈락 이유 |
|------|----------|
| OpenCV Haar Cascade | 정확도 낮음, 각도 민감 |
| dlib | Android 네이티브 포팅 복잡, 무거움 |
| FaceNet (TFLite) | 모델 파일 크기 ~20MB, 온디바이스 실시간 처리 어려움 |
| **MediaPipe Face Landmarker** | **Google 공식 지원, 468개 랜드마크, LIVE_STREAM 모드, 경량(~3MB), 비동기 처리** |

MediaPipe를 선택한 핵심 이유:
- 468개 랜드마크 + 52개 블렌드쉐이프(표정 파라미터)를 동시에 제공
- `LIVE_STREAM` 모드로 메인 스레드 비blocking 비동기 처리 가능
- Android GPU/NPU 위임(delegate) 지원으로 30fps 처리 가능

### 2-2. 신경망 임베딩(FaceNet/ArcFace) 대신 기하학적 특징벡터를 선택한 이유

딥러닝 임베딩 방식(FaceNet, ArcFace)이 정확도는 더 높지만, 아래 이유로 제외:

1. **모델 용량**: FaceNet ~20MB, ArcFace ~100MB → 앱 용량 이슈
2. **추론 속도**: 온디바이스 실시간 30fps 달성 어려움
3. **학습 데이터**: 별도 학습 없이 즉시 사용 가능해야 함 (대회/프로젝트 기간 제약)
4. **의존성**: TFLite 모델 파일 직접 관리 필요

대신 MediaPipe가 이미 추출한 468개 랜드마크 좌표를 이용해 **11개 기하학적 거리 특징벡터**를 계산하는 방식을 채택.

### 2-3. OCR + VLM 조합 선택 이유

신분증에서 이름/생년월일 추출 시:

| 후보 | 이유 |
|------|------|
| ML Kit Text Recognition만 사용 | 한국어 OCR 결과가 줄바꿈, 노이즈 포함 — 이름·생년월일 파싱 로직 하드코딩 필요 |
| **ML Kit OCR + Gemma-4 VLM** | **OCR 원문 텍스트를 VLM에 전달해 자연어로 "이름만 추출해줘" → 정규식 없이 유연하게 파싱** |

VLM(Gemma-4)을 LiteRT-LM으로 온디바이스 실행해 서버 통신 없이 처리.

---

## 3. 전체 구현 흐름

### 3-1. 1단계: 신분증 기준 프로파일 생성

```
카메라 프레임 입력
    │
    ▼
[YOLO 기반 객체 검출] ← ID 카드 경계 인식
    │  area 0.15~0.60 범위일 때만 처리 (너무 멀거나 가까우면 가이드 표시)
    ▼
[MediaPipe Face Landmarker]
    │  신분증 사진에서 468개 얼굴 랜드마크 추출
    ▼
[FaceIdentityAnalyzer.extractProfile()]
    │  11개 기하학적 거리 계산 → 정규화 → Float 벡터
    ▼
[기준 프로파일 저장] (메모리/로컬 보관)
    │
    ▼
[ML Kit OCR] → [Gemma-4 VLM]
    │  이름, 생년월일 추출
    ▼
수험생 등록 완료
```

**관련 파일:**
- [IdentityVerificationViewModel.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/feature/identity/vm/IdentityVerificationViewModel.kt)
- [FaceIdentityAnalyzer.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/FaceIdentityAnalyzer.kt)
- [OcrAnalysisEngine.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/OcrAnalysisEngine.kt)
- [VlmInferenceEngine.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/VlmInferenceEngine.kt)

### 3-2. 2단계: 실시간 얼굴 인증

```
전면 카메라 프레임 (30fps)
    │
    ▼
[FaceAnalysisEngine] — LIVE_STREAM 비동기 처리
    │  MediaPipe 468 랜드마크 + 블렌드쉐이프 추출
    │
    ├─▶ [GazeDetector] — 시선 방향 감지 (정면/상단/하단/좌/우)
    │
    └─▶ [FaceIdentityAnalyzer.getSimilarity()]
            │  현재 프레임의 11개 특징 계산 → 기준 프로파일과 유사도 산출
            ▼
        [FaceVerificationViewModel]
            │
            ├─ similarity >= 0.60f → UI에 "READY" 표시
            ├─ similarity >= 0.90f → matchingFrameCount++
            │      10프레임 연속 유지 → MATCHED 이벤트 발생 (자동 캡처)
            └─ similarity < 0.90f → matchingFrameCount = 0 (리셋)
```

**관련 파일:**
- [FaceAnalysisEngine.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/FaceAnalysisEngine.kt)
- [FaceVerificationViewModel.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/feature/identity/face/vm/FaceVerificationViewModel.kt)
- [GazeDetector.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/core/ai/GazeDetector.kt)
- [FaceVerificationScreen.kt](../ANDROID/app/src/main/java/com/ssafy/anvi/feature/identity/face/presentation/FaceVerificationScreen.kt)

---

## 4. 핵심 알고리즘 상세

### 4-1. 특징벡터 추출 (11개 기하학적 거리)

MediaPipe 468개 랜드마크 중 핵심 12개 포인트를 선택:

| 인덱스 | 위치 |
|-------|------|
| 10 | 이마 |
| 152 | 턱 끝 |
| 1 | 코끝 |
| 33 | 왼쪽 눈 |
| 263 | 오른쪽 눈 |
| 105 | 왼쪽 눈썹 |
| 334 | 오른쪽 눈썹 |
| 61 | 입 왼쪽 끝 |
| 291 | 입 오른쪽 끝 |
| 102 | 코 왼쪽 |
| 331 | 코 오른쪽 |
| 0, 17 | 입술 위/아래 |

**11개 거리 특징 (모두 얼굴 너비로 정규화):**

```
feature[0]  = dist(왼쪽눈, 코끝)      / face_width   (가중치 1.5)
feature[1]  = dist(오른쪽눈, 코끝)    / face_width   (가중치 1.5)
feature[2]  = dist(입좌, 입우)        / face_width   (가중치 1.2)
feature[3]  = dist(이마, 턱)          / face_width   (가중치 2.0) ← 최고 중요
feature[4]  = dist(코끝, 턱)          / face_width   (가중치 1.5)
feature[5]  = dist(왼쪽눈, 왼쪽눈썹) / face_width   (가중치 1.0)
feature[6]  = dist(오른쪽눈, 오른눈썹)/ face_width  (가중치 1.0)
feature[7]  = dist(코좌, 코우)        / face_width   (가중치 1.0)
feature[8]  = dist(코끝, 입술위)      / face_width   (가중치 1.2)
feature[9]  = dist(입술위, 입술아래)  / face_width   (가중치 0.8)
feature[10] = dist(왼쪽눈, 오른쪽눈) / face_width   (가중치 1.0)

face_width = dist(왼쪽눈, 오른쪽눈)  ← 정규화 기준
```

### 4-2. 유사도 계산 공식

```kotlin
// 1. 가중치 적용 유클리디안 거리
val weightedDist = sqrt(
    features.indices.sumOf { i ->
        ((ref[i] - cur[i]) * weights[i]).pow(2)
    }
)

// 2. 비선형 지수 매핑 (0~1 범위)
val similarity = 1.0f / (1.0f + (weightedDist * 1.8f).pow(2))

// penalty factor = 1.8f
// (원래 2.5f였으나 카메라 왜곡 + 2D-3D 차이 보정을 위해 1.8f로 완화)
```

**공식의 의미:**
- `weightedDist = 0` → similarity = 1.0 (완전 일치)
- `weightedDist → ∞` → similarity → 0.0
- penalty factor가 클수록 조금만 달라져도 점수가 급격히 떨어짐

### 4-3. 시선 감지 (Liveness 보조)

MediaPipe 블렌드쉐이프 52개 중 시선 관련 8개 사용:

```kotlin
upScore    = (eyeLookUpLeft + eyeLookUpRight) / 2 > 0.35f → "상단 주시"
downScore  = (eyeLookDownLeft + eyeLookDownRight) / 2 > 0.45f → "하단 주시"
rightScore = (eyeLookInLeft + eyeLookOutRight) / 2 - 
             (eyeLookOutLeft + eyeLookInRight) / 2 > 0.45f → "우측 주시"
leftScore  = 반대 방향 > 0.45f → "좌측 주시"
기본값     = "정면 주시"
```

현재는 UI에 표시만 하고, **liveness 판단 조건으로는 사용하지 않음** (가이드 용도만).

---

## 5. 주요 파라미터 및 임계값

| 파라미터 | 값 | 역할 |
|---------|-----|------|
| `INTERNAL_THRESHOLD` | 0.60f | 이 값 이상이어야 UI에 "READY" 표시 |
| `AUTO_CAPTURE_THRESHOLD` | 0.90f | 자동 캡처 트리거 유사도 |
| `REQUIRED_MATCHING_FRAMES` | 10 프레임 | 연속으로 90% 이상 유지해야 인증 통과 (약 0.3~0.5초) |
| `penalty factor` | 1.8f | 유사도 공식의 민감도 조절 (낮을수록 관대) |
| ID 카드 면적 하한 | 0.15f | 화면 대비 카드 면적 최소값 (너무 멀면 거부) |
| ID 카드 면적 상한 | 0.60f | 화면 대비 카드 면적 최대값 (너무 가까우면 거부) |
| YOLO 신뢰도 임계값 | 0.4f | ID 카드 검출 최소 신뢰도 |
| MediaPipe 얼굴 수 | 1 | 단일 얼굴만 처리 |

---

## 6. 트러블슈팅 이력

### TBS-001: penalty factor 2.5f → 1.8f 완화

**현상:** 동일 인물임에도 유사도가 60~70% 수준에 머물러 90% 자동 캡처 불가능

**원인 분석:**
1. **카메라 왜곡**: 모바일 전면 카메라의 광각/어안(fisheye) 왜곡으로 얼굴 비율 변형
2. **2D vs 3D 차이**: 신분증 = 평면 사진 (정면 고정), 라이브 = 3D 얼굴 (미세 각도 존재)
3. **조명 차이**: 신분증 촬영 환경 vs 실시간 카메라 환경의 그림자 차이

**조치:** penalty factor를 2.5f → 1.8f로 낮춰 동일 인물이 90%를 쉽게 달성하도록 완화

**부작용 (미해결):** 타인도 80% 이상 나올 가능성 증가 → 보안 수준 저하 우려

---

### TBS-002: 단일 프레임 스파이크로 인한 오탐 방지

**현상:** 순간적으로 90% 이상 찍혔다가 바로 떨어지는 경우, 인증이 통과되어버리는 오탐 발생

**원인:** 얼굴이 정면으로 잠깐 정렬될 때 1프레임만으로 캡처 트리거

**조치:** 연속 10프레임(약 0.3~0.5초) 동안 90% 유지 시에만 MATCHED 이벤트 발생
```kotlin
if (similarity >= 0.90f) matchingFrameCount++
else matchingFrameCount = 0  // 한 번이라도 떨어지면 리셋

if (matchingFrameCount >= 10) emit(MATCHED)
```

---

### TBS-003: 신분증에서 얼굴 랜드마크 인식 실패

**현상:** 신분증 사진이 작거나 인쇄 품질이 낮을 경우 MediaPipe가 얼굴을 감지 못함

**원인:** MediaPipe Face Landmarker는 실제 사람 얼굴 이미지에 최적화되어 있어, 저해상도 인쇄물에 취약

**현재 상태:** 미해결 — 특정 신분증에서 여전히 간헐적 감지 실패 발생

---

### TBS-004: VLM(Gemma-4) 초기 로딩 시간

**현상:** 신분증 스캔 화면 진입 시 VLM 모델 로딩에 3~5초 소요, UX 저해

**원인:** Gemma-4 모델 파일이 수백 MB로, 온디바이스 로딩 시간 필요

**조치:** 화면 진입 시 로딩 인디케이터 표시, 백그라운드 프리로딩 적용

---

## 7. 현재 정확도 문제 분석

### 문제 정의

**증상:** 동일 인물임에도 유사도가 일관되게 낮게 나옴 (60~80% 수준), 90% 자동 캡처가 잘 안 됨

### 의심 원인 목록

#### 원인 A. 기하학적 특징벡터의 근본적 한계

현재 11개 포인트 기반 기하학적 거리는 다음 상황에 매우 취약:

| 상황 | 영향 |
|------|------|
| 얼굴 고개를 5도만 돌려도 | 이마~턱 거리가 달라짐 (정면 가정 기반이라) |
| 카메라 거리 변화 | 정규화 기준(eye_width)이 달라져 다른 비율 추출 |
| 카메라 왜곡 | 주변부 랜드마크 좌표 왜곡 |
| 신분증 인쇄 품질 | 랜드마크 정확도 저하 |

**핵심 문제:** 기하학적 특징은 **pose-invariant하지 않음** — 얼굴 각도가 조금만 달라도 같은 사람 다른 벡터가 나옴

#### 원인 B. 정규화 기준의 불안정성

```
face_width = dist(왼쪽눈, 오른쪽눈)
```
- 카메라 거리가 달라지면 pixel 단위 distance가 바뀜
- 눈 사이 거리로 나누어 스케일 불변성을 얻으려 했으나, 눈 사이 거리 자체가 각도에 민감

#### 원인 C. 신분증 vs 라이브 카메라 도메인 갭

| 구분 | 신분증 | 라이브 카메라 |
|------|-------|--------------|
| 이미지 타입 | 인쇄된 2D 평면 사진 | 3D 실물 |
| 조명 | 스튜디오 조명 | 현재 환경 조명 |
| 해상도 | 인쇄 해상도 | 카메라 해상도 |
| 각도 | 반드시 정면 | 약간의 각도 허용 |
| MediaPipe 정확도 | 인쇄물 → 낮음 | 실물 → 높음 |

이 도메인 갭이 **기준 프로파일(신분증)의 랜드마크 품질 저하**로 이어짐

#### 원인 D. 유사도 스케일링 공식의 민감도

```
similarity = 1 / (1 + (dist * 1.8)^2)
```
- `dist = 0.5` 이면 → `similarity = 1 / (1 + 0.81) = 0.55` (55%)
- `dist = 0.3` 이면 → `similarity = 1 / (1 + 0.29) = 0.78` (78%)
- `dist = 0.1` 이면 → `similarity = 1 / (1 + 0.032) = 0.97` (97%)

미세한 거리 차이가 유사도 점수에 큰 영향 → penalty factor 튜닝이 어려움

---

## 8. 멘토님께 의논하고 싶은 사항

### Q1. 기하학적 특징벡터 vs 딥러닝 임베딩, 현실적인 대안은?

현재 구현이 정확도 한계에 부딪혔는데, **온디바이스 실시간** 조건을 유지하면서 정확도를 올릴 방법이 있을까요?

- FaceNet TFLite (~5MB 경량 버전) 사용 가능한지?
- MobileFaceNet 같은 경량 임베딩 모델 선택지?
- 혹은 현재 기하학적 방식에서 개선할 수 있는 포인트가 있는지?

### Q2. 신분증(2D 사진) vs 라이브 카메라(3D 얼굴) 도메인 갭 해소 방법

같은 MediaPipe 모델로 두 도메인에서 추출한 특징벡터를 직접 비교하는 것 자체가 잘못된 접근인지?

- 신분증 이미지를 전처리(CLAHE, 업스케일 등)해서 MediaPipe 랜드마크 품질을 올릴 수 있는지?
- 아니면 아예 다른 비교 방법(예: 전체 얼굴 이미지 유사도)이 더 적합한지?

### Q3. Pose-invariant 특징 추출

현재 방식은 얼굴이 정면이 아니면 특징이 달라지는 문제가 있음. MediaPipe가 제공하는 3D 랜드마크(z 좌표)를 활용해 각도 보정을 하면 효과가 있을지?

### Q4. Liveness Detection 강화 필요성

현재는 시선 방향만 감지하고 실제 liveness challenge(눈 깜빡임, 고개 끄덕임 등)가 없음.

- 정확도 문제 해결과 별개로, 사진 스푸핑 방어를 위해 liveness challenge를 추가해야 하는지?
- MediaPipe 블렌드쉐이프를 활용한 눈 깜빡임 감지(`eyeBlinkLeft/Right`)는 구현 복잡도가 낮을 것 같은데, 이 정도면 충분한지?

### Q5. penalty factor 튜닝의 과학적 방법

현재 1.8f은 경험적으로 조정한 값임. 실제 데이터 없이 이 값을 적절히 설정할 방법이 있는지, 또는 이 파라미터를 제거하고 공식 자체를 바꾸는 게 맞는지?

---

## 부록: 파일 구조 요약

```
ANDROID/app/src/main/java/com/ssafy/anvi/
├── core/ai/
│   ├── FaceAnalysisEngine.kt        # MediaPipe 래퍼, LIVE_STREAM 설정
│   ├── FaceIdentityAnalyzer.kt      # 핵심: 11개 특징 추출 + 유사도 계산
│   ├── GazeDetector.kt              # 블렌드쉐이프 기반 시선 방향
│   ├── OcrAnalysisEngine.kt         # ML Kit Korean OCR
│   ├── VlmInferenceEngine.kt        # Gemma-4 온디바이스 추론
│   └── IdentityQueryGenerator.kt    # VLM 프롬프트 생성
└── feature/identity/
    ├── vm/IdentityVerificationViewModel.kt   # 1단계: 신분증 처리
    └── face/
        ├── vm/FaceVerificationViewModel.kt   # 2단계: 라이브 인증 로직
        └── presentation/FaceVerificationScreen.kt  # UI
```

---

*이 문서는 2026-04-27 기준 구현 상태를 반영합니다.*
