# ANVI AI

ANVI 프로젝트의 부정행위 탐지 모델 학습/배포 파이프라인.

## 구성

- **모델**: Ultralytics YOLO26n (COCO pretrained → ANVI 8 classes fine-tuning)
- **클래스**: book, cell_phone, earphone, examinee, extra_person, laptop, mask, smartwatch
- **데이터셋 관리**: Roboflow (외부, 본 레포에는 메타정보만)
- **배포 형태**: TFLite (Android 온디바이스)

## 환경 설정

### 1. Conda 가상환경

\`\`\`bash
conda create -n yolo python=3.11 -y
conda activate yolo
\`\`\`

### 2. PyTorch (CUDA 12.8)

\`\`\`bash
pip install torch torchvision --index-url https://download.pytorch.org/whl/cu128
\`\`\`

### 3. 나머지 패키지

\`\`\`bash
cd AI
pip install -r requirements.txt
\`\`\`

### 4. 환경변수

\`\`\`bash
cp .env.example .env
# .env 편집 — Roboflow API Key, 데이터셋 경로 등 입력
\`\`\`

## 실행

### 데이터셋 다운로드 (Roboflow)
\`\`\`bash
python scripts/download_from_roboflow.py
python scripts/generate_data_yaml.py
\`\`\`

### 학습
\`\`\`bash
python train.py
\`\`\`

### 웹캠 실시간 테스트 (노트북 PoC)
1. Google Drive에서 `best.pt` 를 받아 `AI/weights/best.pt` 에 둔다.
2. 실행:
\`\`\`bash
python scripts/webcam_test.py
# 옵션 예시
python scripts/webcam_test.py --weights weights/best.pt --conf 0.4 --cam 0 --mirror
python scripts/webcam_test.py --source path/to/video.mp4 --save
\`\`\`
키: `q` 종료 / `s` 스냅샷 / `p` 일시정지 / `r` 녹화 토글
녹화 파일은 `C:\Users\SSAFY\Downloads\anvi_YYYYMMDD_HHMMSS.mp4` 로 저장됩니다 (`--record-dir`로 변경 가능).

### LiteRT(.tflite) 변환 — 안드로이드 배포용 (학습 서버 전용)

학습 서버(GPU, 데이터셋 보유)에서 실행. 생성된 .tflite 는 **scp/rsync 로 다운받아 `ANDROID/app/src/main/assets/` 에 수동 배치**.

기본 경로 (`AI/scripts/export_litert.py` 상단 상수):
- `--weights` 기본: `/home/j-k14s301/anvi/runs/anvi_stage2_v2/weights/best.pt`
- `--data` 기본: `/home/j-k14s301/datasets/anvi/ANVI_Cheating_Detection-2/data.yaml`
- `--out` 기본: `<weights_dir>/best_<mode>.tflite`

\`\`\`bash
# INT8 양자화 (기본·권장 — 가장 작고 빠름)
python AI/scripts/export_litert.py --validate

# 다른 모드
python AI/scripts/export_litert.py --mode fp16
python AI/scripts/export_litert.py --mode fp32
python AI/scripts/export_litert.py --mode dynamic   # 데이터셋 없이 INT8

# 다른 가중치/출력 경로 지정
python AI/scripts/export_litert.py --weights /path/to/best.pt --out /path/to/out.tflite
\`\`\`

| 모드 | 크기 | 정확도 손실 | 캘리브레이션 데이터 |
| --- | --- | --- | --- |
| int8 (기본) | ~1.5MB | 1~2%p | 필요 (data.yaml) |
| fp16 | ~5.4MB | 거의 없음 | 불필요 |
| fp32 | ~6MB | 없음 | 불필요 |
| dynamic | ~1.8MB | 3~5%p | 불필요 |

첫 실행 시 Ultralytics 가 TF 관련 패키지를 자동 설치 (~500MB). 자동 설치 실패 시:
\`\`\`bash
pip install tensorflow onnx2tf sng4onnx onnx_graphsurgeon tflite_support
\`\`\`

변환 완료 후 로컬로 다운받아 안드로이드 asset 갱신:
\`\`\`bash
# 로컬에서 (예시) — 현재 운영 모델은 FP16
scp j-k14s301@<server>:/home/j-k14s301/anvi/runs/anvi_stage2_v2/weights/best_fp16.tflite \
    ANDROID/app/src/main/assets/yolo26n_fp16.tflite
\`\`\`

> ⚠️ 파일명은 안드로이드 `ObjectDetector.modelPath` 기본값과 일치해야 함. 양자화 모드 변경 시
> ① 새 파일을 적절한 이름 (`yolo26n_fp16.tflite` / `yolo26n_int8.tflite`) 으로 export
> ② `ObjectDetector.kt` 의 `modelPath` 와 `PostureValidator` 의 주석을 같이 갱신.

## 모델 가중치 공유

학습된 `best.pt` 및 `best_fp16.tflite` (또는 `best_int8.tflite`) 는 본 레포에 커밋하지 않습니다.

업로드:
[Google Drive](https://drive.google.com/drive/folders/1wLSjsiEPrCmY-onnlbDso_8wlHGtC8-M?usp=drive_link)

## 실험 기록

[docs/experiment_log.md](AI/experiment_log.md)

## 클래스 정의

[docs/class_schema.md](docs/class_schema.md)