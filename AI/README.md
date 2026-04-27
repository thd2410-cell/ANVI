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

### TFLite 변환 (Android 배포용)
\`\`\`bash
python export_tflite.py
\`\`\`

## 모델 가중치 공유

학습된 `best.pt` 및 `best_int8.tflite`는 본 레포에 커밋하지 않습니다.

업로드:
[Google Drive](https://drive.google.com/drive/folders/1wLSjsiEPrCmY-onnlbDso_8wlHGtC8-M?usp=drive_link)

## 실험 기록

실험별 폴더에 `experiment_log.md` + `args.yaml` + `results.csv` + `plots/` + `val_samples/` 박제.
폴더 규칙·신규 실험 추가 절차는 [experiments/README.md](experiments/README.md) 참고.

- [stage2_v1_2026-04-27](experiments/stage2_v1_2026-04-27/experiment_log.md) — YOLO26n Stage2 full fine-tuning, 50ep, mAP@50 0.930

## 클래스 정의

[docs/class_schema.md](docs/class_schema.md)