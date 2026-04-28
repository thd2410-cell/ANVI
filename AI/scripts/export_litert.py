"""
ANVI — best.pt → LiteRT(.tflite) 변환 (GPU 서버 전용)

학습 서버(Linux, GPU)에서 실행해 fine-tuned YOLO26n 가중치를
안드로이드 온디바이스 추론용 LiteRT(.tflite) 파일로 변환한다.
INT8 양자화가 기본이며 fp16/fp32/dynamic 도 선택 가능.

생성된 .tflite 파일은 사용자가 수동으로 다운로드하여
ANDROID/app/src/main/assets/ 로 옮긴다 (자동 복사 없음).

사용 예 (학습 서버):
    python AI/scripts/export_litert.py --validate
    python AI/scripts/export_litert.py --mode fp16
    python AI/scripts/export_litert.py --mode dynamic
    python AI/scripts/export_litert.py --weights /path/to/other/best.pt --out /path/to/out.tflite

첫 실행 시 Ultralytics 가 TF 관련 패키지를 자동 설치 (~500MB).
실패하면: pip install tensorflow onnx2tf sng4onnx onnx_graphsurgeon tflite_support
"""
from __future__ import annotations

import argparse
import hashlib
import shutil
import sys
import time
from pathlib import Path

# 학습 서버 기본 경로 (train.py 의 PROJECT_DIR + name 와 일치)
DEFAULT_WEIGHTS = "/home/j-k14s301/anvi/runs/anvi_stage2_v2/weights/best.pt"
DEFAULT_DATA = "/home/j-k14s301/datasets/anvi/ANVI_Cheating_Detection-2/data.yaml"


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description="ANVI best.pt → LiteRT(.tflite) 변환")
    p.add_argument("--weights", type=str, default=DEFAULT_WEIGHTS,
                   help=f"입력 PyTorch 가중치 (기본: {DEFAULT_WEIGHTS})")
    p.add_argument("--mode", type=str, default="int8",
                   choices=["int8", "fp16", "fp32", "dynamic"],
                   help="양자화 모드 (기본: int8)")
    p.add_argument("--data", type=str, default=DEFAULT_DATA,
                   help="INT8 캘리브레이션용 data.yaml (int8 모드에서만 사용)")
    p.add_argument("--imgsz", type=int, default=640, help="추론 입력 크기")
    p.add_argument("--device", type=str, default="0",
                   help="export 디바이스 ('0', 'cpu' 등)")
    p.add_argument("--out", type=str, default=None,
                   help="출력 .tflite 경로 (기본: <weights_dir>/best_<mode>.tflite)")
    p.add_argument("--validate", action="store_true",
                   help="변환 후 PyTorch 모델과 추론 결과 비교")
    return p.parse_args()


def step(idx: int, total: int, msg: str) -> None:
    print(f"[{idx}/{total}] {msg}")


def export_model(model, mode: str, data: str, imgsz: int, device: str) -> Path:
    if mode == "int8":
        result = model.export(format="tflite", int8=True, data=data,
                              imgsz=imgsz, device=device)
    elif mode == "fp16":
        result = model.export(format="tflite", half=True,
                              imgsz=imgsz, device=device)
    elif mode == "fp32":
        result = model.export(format="tflite",
                              imgsz=imgsz, device=device)
    elif mode == "dynamic":
        result = model.export(format="tflite", int8=True, data=None,
                              imgsz=imgsz, device=device)
    else:
        raise ValueError(f"지원하지 않는 mode: {mode}")
    return Path(result)


def sha256_of(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def fmt_size(n: int) -> str:
    for unit in ("B", "KB", "MB", "GB"):
        if n < 1024:
            return f"{n:.1f}{unit}"
        n /= 1024
    return f"{n:.1f}TB"


def find_sample_image(data_yaml: str | None) -> Path | None:
    if not data_yaml:
        return None
    try:
        import yaml
    except ImportError:
        return None
    p = Path(data_yaml)
    if not p.exists():
        return None
    cfg = yaml.safe_load(p.read_text(encoding="utf-8"))
    base = Path(cfg.get("path", p.parent)).expanduser()
    if not base.is_absolute():
        base = (p.parent / base).resolve()
    val_split = cfg.get("val") or cfg.get("test") or cfg.get("train")
    if val_split is None:
        return None
    val_dir = (base / val_split).resolve()
    if val_dir.is_file():
        val_dir = val_dir.parent
    for ext in ("*.jpg", "*.jpeg", "*.png"):
        for img in val_dir.rglob(ext):
            return img
    return None


def validate_outputs(pt_path: Path, tflite_path: Path, sample: Path,
                     imgsz: int, device: str) -> None:
    from ultralytics import YOLO
    print(f"  검증 이미지: {sample}")
    pt_model = YOLO(str(pt_path))
    tfl_model = YOLO(str(tflite_path))

    pt_res = pt_model.predict(source=str(sample), imgsz=imgsz, device=device,
                              verbose=False)[0]
    tfl_res = tfl_model.predict(source=str(sample), imgsz=imgsz, device=device,
                                verbose=False)[0]

    pt_n = len(pt_res.boxes) if pt_res.boxes is not None else 0
    tfl_n = len(tfl_res.boxes) if tfl_res.boxes is not None else 0
    pt_conf = float(pt_res.boxes.conf.mean()) if pt_n else 0.0
    tfl_conf = float(tfl_res.boxes.conf.mean()) if tfl_n else 0.0

    print(f"  PyTorch    : boxes={pt_n}, mean_conf={pt_conf:.4f}")
    print(f"  TFLite({tflite_path.stem.split('_')[-1]}): boxes={tfl_n}, mean_conf={tfl_conf:.4f}")
    print(f"  Δ boxes={abs(pt_n - tfl_n)}, Δ mean_conf={abs(pt_conf - tfl_conf):.4f}")
    if abs(pt_n - tfl_n) > 2 or abs(pt_conf - tfl_conf) > 0.1:
        print("  ⚠️  차이가 큼 — 캘리브레이션 데이터 부족 또는 양자화 손실 의심")
    else:
        print("  ✅ 정합성 OK")


def main() -> None:
    args = parse_args()

    weights = Path(args.weights)
    if not weights.exists():
        sys.exit(
            f"[ERROR] 가중치 없음: {weights}\n"
            f"        --weights 로 학습 서버 내 best.pt 절대경로를 지정하세요."
        )

    if args.mode == "int8":
        if not Path(args.data).exists():
            sys.exit(
                f"[ERROR] INT8 캘리브레이션용 data.yaml 없음: {args.data}\n"
                f"        --data 로 경로 지정 또는 --mode dynamic 으로 캘리브레이션 생략"
            )

    out_path = Path(args.out) if args.out else weights.parent / f"{weights.stem}_{args.mode}.tflite"
    out_path.parent.mkdir(parents=True, exist_ok=True)

    print(f"=== ANVI LiteRT export ===")
    print(f"  weights : {weights}")
    print(f"  mode    : {args.mode}")
    if args.mode == "int8":
        print(f"  data    : {args.data}")
    print(f"  imgsz   : {args.imgsz}")
    print(f"  device  : {args.device}")
    print(f"  out     : {out_path}")
    print()

    total = 4 if args.validate else 3

    step(1, total, "PyTorch 모델 로드")
    try:
        from ultralytics import YOLO
    except ImportError:
        sys.exit("[ERROR] ultralytics 미설치 — pip install ultralytics")
    model = YOLO(str(weights))

    step(2, total, f"export 시작 ({args.mode}) — 첫 실행은 TF 패키지 자동 설치로 수 분 소요")
    t0 = time.time()
    try:
        produced = export_model(model, args.mode, args.data, args.imgsz, args.device)
    except ImportError as e:
        sys.exit(
            f"[ERROR] export 실패 — 의존성 누락: {e}\n"
            f"        pip install tensorflow onnx2tf sng4onnx onnx_graphsurgeon tflite_support"
        )
    print(f"  export 산출 경로: {produced}")
    print(f"  소요 시간: {time.time() - t0:.1f}s")

    if produced.resolve() != out_path.resolve():
        shutil.move(str(produced), str(out_path))
    size = out_path.stat().st_size

    step(3, total, f"출력 정리 완료 — {out_path} ({fmt_size(size)})")
    print(f"  SHA256: {sha256_of(out_path)}")

    if args.validate:
        step(4, total, "정합성 검증 (PyTorch vs LiteRT)")
        sample = find_sample_image(args.data if args.mode == "int8" else None)
        if sample is None:
            print("  ⚠️  검증용 sample 이미지를 찾지 못함 — 검증 스킵")
        else:
            validate_outputs(weights, out_path, sample, args.imgsz, args.device)

    print()
    print("=== 요약 ===")
    print(f"  입력  : {weights}")
    print(f"  모드  : {args.mode}")
    print(f"  출력  : {out_path} ({fmt_size(size)})")
    print(f"  다음  : scp/rsync 로 다운받아 ANDROID/app/src/main/assets/ 로 수동 이동")
    print("  완료 ✅")


if __name__ == "__main__":
    main()
