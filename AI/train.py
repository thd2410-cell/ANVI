# ~/anvi/train.py
"""
ANVI 프로젝트 — YOLO26n 2-Stage Fine-tuning
- Stage 1: Backbone freeze, 20 epochs
- Stage 2: Unfreeze all, 50 epochs, lower LR
- 최종: validation set으로 클래스별 mAP 출력
"""
import os

# 할당받은 GPU만 사용 (공용 서버 필수)
os.environ["CUDA_VISIBLE_DEVICES"] = "0"

from ultralytics import YOLO

# ====== 경로 설정 ======
DATA = "/home/j-k14s301/datasets/anvi/ANVI_Cheating_Detection-1/data.yaml"
PROJECT_DIR = "/home/j-k14s301/anvi/runs"
# =======================


# ==========================================
# Stage 1 — Backbone Freeze (20 epochs)
# ==========================================
print("=" * 60)
print("🚀 Stage 1 — Backbone Freeze Fine-tuning")
print("=" * 60)

model = YOLO("yolo26n.pt")   # COCO pretrained 가중치 (자동 다운로드)

results_stage1 = model.train(
    data=DATA,
    epochs=20,
    imgsz=640,
    batch=32,                # H200 140GB. OOM 나면 16으로 낮춤
    device=0,                # CUDA_VISIBLE_DEVICES 마스킹 후 논리 0번 = 물리 GPU 0번
    workers=8,

    # Fine-tuning 핵심
    pretrained=True,
    freeze=10,               # backbone 첫 10개 레이어 freeze
    lr0=0.01,                # 기본 초기 LR
    patience=10,             # early stopping

    # 증강 (Roboflow에서 이미 적용한 걸 고려해 약하게)
    mosaic=1.0,
    mixup=0.0,

    # 출력 관리
    project=PROJECT_DIR,
    name="anvi_stage1",
    exist_ok=True,           # 같은 이름 폴더 있어도 덮어쓰기
    plots=True,
)

print(f"\n✅ Stage 1 완료 → {results_stage1.save_dir}")


# ==========================================
# Stage 2 — Unfreeze All (50 epochs, lower LR)
# ==========================================
print("\n" + "=" * 60)
print("🚀 Stage 2 — Full Fine-tuning")
print("=" * 60)

stage1_best = f"{results_stage1.save_dir}/weights/best.pt"
model = YOLO(stage1_best)    # Stage 1 best에서 이어가기

results_stage2 = model.train(
    data=DATA,
    epochs=50,
    imgsz=640,
    batch=32,
    device=0,
    workers=8,

    freeze=None,             # 전체 레이어 학습
    lr0=0.001,               # Stage 1보다 10배 낮춤
    patience=15,

    mosaic=1.0,
    mixup=0.0,

    project=PROJECT_DIR,
    name="anvi_stage2",
    exist_ok=True,
    plots=True,
)

print(f"\n✅ Stage 2 완료 → {results_stage2.save_dir}")
best_pt = f"{results_stage2.save_dir}/weights/best.pt"
print(f"📦 최종 best.pt: {best_pt}")


# ==========================================
# 최종 검증 — 클래스별 mAP 확인
# ==========================================
print("\n" + "=" * 60)
print("📊 최종 검증 (validation set)")
print("=" * 60)

best_model = YOLO(best_pt)
metrics = best_model.val(data=DATA, imgsz=640, device=0)

print(f"\n전체 mAP50:    {metrics.box.map50:.4f}")
print(f"전체 mAP50-95: {metrics.box.map:.4f}")
print(f"\n클래스별 mAP50:")
for i, name in best_model.names.items():
    print(f"  {name:15s}: {metrics.box.maps[i]:.4f}")

print("\n🎉 모든 단계 완료!")