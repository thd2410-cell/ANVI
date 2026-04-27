# ANVI Stage 2 — Experiment Log

## 개요
- **모델**: YOLO26n (Ultralytics)
- **태스크**: Object Detection (ANVI Cheating Detection)
- **학습 방식**: 2-Stage Fine-tuning (Stage 2 — Full Fine-tuning)
- **결과 폴더**: `runs/anvi_stage2/`
- **출처 가중치**: `runs/anvi_stage1/weights/best.pt` 이어서 학습

## 학습 설정 (args.yaml 발췌)

| 항목 | 값 |
| --- | --- |
| epochs | 50 |
| batch | 32 |
| imgsz | 640 |
| device | GPU 0 |
| workers | 8 |
| optimizer | auto |
| lr0 | 0.001 |
| lrf | 0.01 |
| momentum | 0.937 |
| weight_decay | 0.0005 |
| warmup_epochs | 3.0 |
| patience | 15 |
| freeze | None (전체 레이어 학습) |
| amp | true |
| cos_lr | false |
| close_mosaic | 10 |
| mosaic | 1.0 |
| mixup | 0.0 |
| hsv_h / hsv_s / hsv_v | 0.015 / 0.7 / 0.4 |
| fliplr | 0.5 |
| erasing | 0.4 |
| auto_augment | randaugment |
| box / cls / dfl | 7.5 / 0.5 / 1.5 |
| iou (val) | 0.7 |
| max_det | 300 |
| seed | 0 |
| deterministic | true |

데이터셋: `ANVI_Cheating_Detection-1/data.yaml`

## 학습 시간
- 총 학습 시간: **약 4621.77초 (약 1시간 17분)**
- 총 50 epochs 완주 (early stopping 발동 X)

## 최종 메트릭 (Validation)

### 학습 마지막 epoch (epoch 50)
| Metric | Value |
| --- | --- |
| Precision (B) | 0.9415 |
| Recall (B) | 0.9037 |
| **mAP@50 (B)** | **0.9300** |
| **mAP@50-95 (B)** | **0.7160** |
| val/box_loss | 1.0450 |
| val/cls_loss | 0.4933 |
| val/dfl_loss | 0.0149 |

### 베스트 epoch 요약
| 지표 | Best Value | Epoch |
| --- | --- | --- |
| mAP@50 | **0.9378** | 36 |
| mAP@50-95 | **0.7160** | 50 |
| Precision | **0.9467** | 44 |
| Recall | **0.9141** | 37 |

> 최종 가중치: `weights/best.pt` (Ultralytics가 mAP 기준 best 자동 저장)

## 학습 진행 흐름 (요약)

| Epoch | mAP@50 | mAP@50-95 | train/box_loss | train/cls_loss |
| --- | --- | --- | --- | --- |
| 1 | 0.9051 | 0.6596 | 1.006 | 0.755 |
| 10 | 0.9039 | 0.6408 | 1.077 | 0.706 |
| 20 | 0.9310 | 0.6903 | 0.965 | 0.580 |
| 30 | 0.9326 | 0.7054 | 0.878 | 0.498 |
| 40 (close_mosaic 발동 직후) | 0.9339 | 0.7134 | 0.792 | 0.424 |
| 41 | 0.9343 | 0.7144 | 0.779 | 0.316 (cls loss 급감) |
| 45 | 0.9298 | 0.7150 | 0.715 | 0.287 |
| 50 | 0.9300 | 0.7160 | 0.661 | 0.256 |

특징:
- 초반 3~5 epoch는 LR warmup 영향으로 손실/메트릭이 일시적으로 흔들림.
- Epoch ~15부터 안정화, mAP@50가 0.92~0.93 구간으로 진입.
- `close_mosaic=10` 효과로 epoch 41 시점부터 cls_loss가 0.42 → 0.31로 급감, 메트릭은 plateau 유지.
- 50 epoch 동안 patience(15) 트리거 없이 정상 종료.

## 산출 파일 (이 폴더 기준)
- `args.yaml` — 학습 하이퍼파라미터 원본
- `results.csv` — epoch별 메트릭 raw 로그
- `plots/results.png` — 손실/메트릭 곡선
- `plots/confusion_matrix.png`, `plots/confusion_matrix_normalized.png` — 클래스별 혼동행렬
- `plots/BoxF1_curve.png`, `plots/BoxP_curve.png`, `plots/BoxR_curve.png`, `plots/BoxPR_curve.png` — 박스 PR/F1 곡선
- `plots/labels.jpg` — 라벨 분포
- `val_samples/val_batch{0,1,2}_labels.jpg` / `val_samples/val_batch{0,1,2}_pred.jpg` — 검증 배치 라벨 vs 예측

> 베스트 가중치 `best.pt` 는 레포에 커밋하지 않음 — Google Drive에 보관.
> 학습 도중 디버깅용 `train_batch*.jpg` 도 의도적으로 제외 (.gitignore 정책).

## 결론
- Stage 2 fine-tuning을 50 epoch 완주하여 **mAP@50 ≈ 0.930, mAP@50-95 ≈ 0.716** 달성.
- 베스트 mAP@50(0.9378)은 epoch 36에서 기록, mAP@50-95는 epoch 50에서 최고치 갱신 — 추가 학습 시 소폭 개선 여지 있을 수 있으나 plateau 구간이라 한계 효용 작음.
- Precision(0.94)·Recall(0.90) 균형 양호. 운영 임계값(conf, iou) 튜닝으로 운영 환경 trade-off 조정 권장.
- 다음 단계 후보: (1) 클래스별 mAP 분석 후 약한 클래스 데이터 보강, (2) imgsz 상향(960) 실험, (3) export(ONNX/TensorRT) 후 추론 지연시간 측정.
