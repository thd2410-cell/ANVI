# 얼굴 인증 자산 (BlazeFace + MobileFaceNet)

이 폴더에 다음 두 파일을 추가해야 빌드 후 얼굴 1:1 인증이 동작합니다.
파일이 없으면 `FaceVerificationPipeline` 초기화가 예외를 던지고, 라이브 단계는
"신분증을 먼저 촬영해 주세요" 안내만 표시됩니다 (앱 자체는 정상 기동).

## 1. `face_detector.tflite` (~250KB)

MediaPipe Tasks Vision 의 **BlazeFace short-range** 모델.

다운로드: https://developers.google.com/mediapipe/solutions/vision/face_detector#models
- "Face detection (short-range)" 항목의 `.tflite` 파일
- 파일명을 `face_detector.tflite` 로 저장

라이선스: Apache-2.0 (MediaPipe Tasks Models)

## 2. `mobile_face_net.tflite` (~5MB)

ArcFace 손실로 학습된 192-dim 임베딩 모델.

다운로드: https://github.com/syaringan357/Android-MobileFaceNet-MTCNN-FaceAntiSpoofing
- 직접 링크: https://raw.githubusercontent.com/syaringan357/Android-MobileFaceNet-MTCNN-FaceAntiSpoofing/master/app/src/main/assets/MobileFaceNet.tflite
- 다운로드 후 파일명을 `mobile_face_net.tflite` 로 저장 (밑줄 표기)

> 같은 레포의 `pnet/rnet/onet.tflite` 는 MTCNN 검출용으로 우리는 BlazeFace를 쓰므로 **불필요**.
> `FaceAntiSpoofing.tflite` 는 사진 들이밀기 방어용으로 M5(옵션) 단계에서 추가 검토.

### 모델 입출력 스펙 (중요)
이 `MobileFaceNet.tflite` 는 **batch=2** 형태로 학습되었습니다:
- 입력 shape: `(2, 112, 112, 3)` — 두 장씩 묶어 추론
- 출력 shape: `(2, 192)` — 두 임베딩 동시 출력

`MobileFaceNetEmbedder` 에서는 같은 이미지를 두 슬롯에 복제하고 `output[0]` 만 사용하는 방식으로 처리합니다 (코드 주석 참고). 향후 batch=1 변환본을 사용하려면 `EMBED_DIM` 과 입력 버퍼 크기만 조정.

라이선스: MIT (`docs/licenses/` 에 사본 보관 권장)

## 동작 검증

자산 배치 후 빌드 → 신분증 촬영 → 얼굴 인증 화면 진입.

- Logcat 태그 `IdentityVM`: `reference 임베딩: 추출 성공 (dim=192)` 확인
- Logcat 태그 `FaceVerificationVM`: `시퀀스 판정 — passed=true ...` 확인
- `dim=192` 가 아니면 모델이 다른 출력 차원을 사용한다는 뜻 — `FaceVerificationConfig.EMBED_DIM` 갱신 필요

## 임계값 튜닝

`core/ai/face/FaceVerificationConfig.kt` 의 `SEQ_*` 상수가 시퀀스 판정 기준.
실제 데이터 30케이스 그리드 서치 후 최종 확정.
