# Experiments

ANVI 모델 튜닝 실험 기록 보관소.

## 폴더 규칙

각 실험은 다음 네이밍 규칙으로 한 폴더씩 만든다:

```
{stage}_{version}_{YYYY-MM-DD}/
```

예: `stage2_v1_2026-04-27/`

## 폴더 구조 (표준)

```
experiments/<run-name>/
  experiment_log.md     # 설정·메트릭·결론 — 사람이 읽는 요약
  args.yaml             # Ultralytics 학습 하이퍼파라미터 원본
  results.csv           # epoch별 메트릭 raw 로그
  plots/                # 학습 곡선, 혼동행렬, PR/F1 곡선, 라벨 분포 등 PNG
  val_samples/          # validation 배치 라벨 vs 예측 jpg (정성 검증용)
```

## 커밋 정책 (.gitignore 와 연동)

✅ 커밋:
- `experiment_log.md`, `args.yaml`, `results.csv`
- `plots/*.png`, `plots/*.jpg`
- `val_samples/*.jpg`

❌ 커밋 금지:
- `*.pt`, `weights/` — 가중치는 Google Drive에 업로드
- `train_batch*.jpg` — 학습 도중 디버그용 대용량 덤프

## 신규 실험 추가 절차

1. 학습 종료 후 Ultralytics 결과 폴더(`runs/<name>/`)에서 필요한 파일을 복사:
   ```bash
   RUN=runs/anvi_stageX
   DST=AI/experiments/stageX_vN_YYYY-MM-DD
   mkdir -p "$DST/plots" "$DST/val_samples"
   cp "$RUN/args.yaml" "$RUN/results.csv" "$DST/"
   cp "$RUN"/*.png "$RUN"/labels.jpg "$DST/plots/"
   cp "$RUN"/val_batch*.jpg "$DST/val_samples/"
   ```
2. `experiment_log.md` 작성 — 기존 실험을 템플릿으로 복사 후 수치/결론만 갱신.
3. `best.pt` 는 Google Drive에 업로드, 링크를 `experiment_log.md` 상단 메타에 기재.
