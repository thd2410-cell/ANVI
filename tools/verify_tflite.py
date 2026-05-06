"""
변환된 TFLite 모델 동작 검증 스크립트.

ArcFace ResNet-50 / RetinaFace MobileNet 0.25 둘 다 검증 가능.
입출력 shape, dtype, 더미 입력 추론, 동일인/타인 cosine 유사도 비교까지 자동 확인.

사용법:
    # ArcFace 검증 (단일 모델 추론 테스트)
    python tools/verify_tflite.py --model arcface --tflite arcface_r50_int8.tflite

    # ArcFace 정확도 검증 (동일인/타인 이미지 페어로 cosine 분리 마진 확인)
    python tools/verify_tflite.py --model arcface --tflite arcface_r50_int8.tflite \
        --same-pair tests/me_a.jpg tests/me_b.jpg \
        --diff-pair tests/me_a.jpg tests/other_a.jpg

    # RetinaFace 검증
    python tools/verify_tflite.py --model retinaface --tflite retinaface_mnet.tflite \
        --image tests/sample_face.jpg
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

import numpy as np


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser()
    p.add_argument("--model", choices=["arcface", "retinaface"], required=True)
    p.add_argument("--tflite", required=True, help="검증할 TFLite 파일 경로")
    p.add_argument("--image", help="단일 이미지 추론 (RetinaFace 검출 결과 확인용)")
    p.add_argument("--same-pair", nargs=2, help="동일인 두 이미지 (ArcFace cosine 유사도 확인)")
    p.add_argument("--diff-pair", nargs=2, help="타인 두 이미지 (ArcFace cosine 유사도 확인)")
    return p.parse_args()


def load_interpreter(tflite_path: str):
    import tensorflow as tf

    interp = tf.lite.Interpreter(model_path=tflite_path)
    interp.allocate_tensors()
    in_details = interp.get_input_details()
    out_details = interp.get_output_details()
    print(f"[load] {tflite_path}  ({Path(tflite_path).stat().st_size / 1024 / 1024:.1f}MB)")
    for d in in_details:
        print(f"  input  : name={d['name']}  shape={d['shape']}  dtype={d['dtype'].__name__}")
    for d in out_details:
        print(f"  output : name={d['name']}  shape={d['shape']}  dtype={d['dtype'].__name__}")
    return interp, in_details, out_details


def preprocess_arcface(image_path: str) -> np.ndarray:
    """112x112 RGB, [-1, 1] 정규화. 입력은 NHWC (1, 112, 112, 3) 또는 NCHW (1, 3, 112, 112) — 모델 spec 보고 결정."""
    from PIL import Image

    img = Image.open(image_path).convert("RGB").resize((112, 112))
    arr = (np.asarray(img, dtype=np.float32) - 127.5) / 128.0  # HWC
    return arr


def to_layout(arr_hwc: np.ndarray, expected_shape) -> np.ndarray:
    """모델 input shape 보고 NHWC 또는 NCHW 로 transpose."""
    # expected_shape 예: [1,112,112,3] (NHWC) 또는 [1,3,112,112] (NCHW)
    if expected_shape[1] == 3 and expected_shape[-1] != 3:
        # NCHW
        return np.transpose(arr_hwc, (2, 0, 1))[None, ...]
    return arr_hwc[None, ...]


def l2_normalize(v: np.ndarray) -> np.ndarray:
    n = np.linalg.norm(v) + 1e-10
    return v / n


def cosine(a: np.ndarray, b: np.ndarray) -> float:
    return float(np.dot(l2_normalize(a), l2_normalize(b)))


def verify_arcface(args) -> None:
    interp, in_details, out_details = load_interpreter(args.tflite)
    in_shape = in_details[0]["shape"]
    out_shape = out_details[0]["shape"]

    print()
    print("[arcface] 더미 입력 추론 테스트")
    dummy = np.zeros(in_shape, dtype=np.float32)
    interp.set_tensor(in_details[0]["index"], dummy)
    interp.invoke()
    out = interp.get_tensor(out_details[0]["index"])
    print(f"  output shape={out.shape}  dtype={out.dtype}  norm={np.linalg.norm(out):.3f}")
    if list(out_shape) != [1, 512]:
        print(f"  ⚠️ 예상 (1, 512) 가 아닙니다 — 모델 출력 차원 확인 필요", file=sys.stderr)

    def embed(path: str) -> np.ndarray:
        arr = preprocess_arcface(path)
        x = to_layout(arr, in_shape).astype(np.float32)
        interp.set_tensor(in_details[0]["index"], x)
        interp.invoke()
        return interp.get_tensor(out_details[0]["index"])[0]

    if args.same_pair:
        print()
        print(f"[arcface] 동일인 페어: {args.same_pair[0]} vs {args.same_pair[1]}")
        e1 = embed(args.same_pair[0])
        e2 = embed(args.same_pair[1])
        s = cosine(e1, e2)
        print(f"  cosine 유사도 = {s:.4f}  (기대: 0.5+)")

    if args.diff_pair:
        print()
        print(f"[arcface] 타인 페어: {args.diff_pair[0]} vs {args.diff_pair[1]}")
        e1 = embed(args.diff_pair[0])
        e2 = embed(args.diff_pair[1])
        s = cosine(e1, e2)
        print(f"  cosine 유사도 = {s:.4f}  (기대: 0.3-)")

    if not args.same_pair and not args.diff_pair:
        print()
        print("[arcface] 동일인/타인 이미지를 주시면 cosine 분리 마진까지 자동 검증합니다.")
        print("  사용 예: --same-pair tests/me_a.jpg tests/me_b.jpg --diff-pair tests/me_a.jpg tests/other.jpg")


def verify_retinaface(args) -> None:
    interp, in_details, out_details = load_interpreter(args.tflite)
    in_shape = in_details[0]["shape"]

    print()
    print("[retinaface] 더미 입력 추론 테스트")
    dummy = np.zeros(in_shape, dtype=np.float32)
    interp.set_tensor(in_details[0]["index"], dummy)
    interp.invoke()
    print(f"  outputs:")
    for d in out_details:
        out = interp.get_tensor(d["index"])
        print(f"    {d['name']}  shape={out.shape}  dtype={out.dtype}")

    expected_outputs = {"bbox", "conf", "landmark"}
    actual = {d["name"].split(":")[0].split("/")[-1] for d in out_details}
    missing = expected_outputs - actual
    if missing and len(out_details) != 3:
        print(f"  ⚠️ 출력 head 가 3 개가 아닙니다 — bbox/conf/landmark 모두 있는지 확인 필요", file=sys.stderr)

    if args.image:
        print()
        print(f"[retinaface] 실제 이미지 추론: {args.image}")
        from PIL import Image

        img = Image.open(args.image).convert("RGB").resize((in_shape[2], in_shape[3]) if in_shape[1] == 3 else (in_shape[1], in_shape[2]))
        arr = np.asarray(img, dtype=np.float32)
        # RetinaFace 학습 시 BGR + mean subtraction. 검증용으론 [0,1] 정규화도 OK
        arr = arr / 255.0
        x = to_layout(arr, in_shape).astype(np.float32)
        interp.set_tensor(in_details[0]["index"], x)
        interp.invoke()
        for d in out_details:
            out = interp.get_tensor(d["index"])
            print(f"    {d['name']}  shape={out.shape}  min={out.min():.3f}  max={out.max():.3f}  mean={out.mean():.3f}")
        print()
        print("  ※ 후처리(anchor decode + NMS)는 안드로이드 측에서 처리하므로 여기선 raw 출력만 확인")


def main() -> None:
    args = parse_args()
    if not Path(args.tflite).is_file():
        print(f"TFLite 파일 없음: {args.tflite}", file=sys.stderr)
        sys.exit(1)

    if args.model == "arcface":
        verify_arcface(args)
    else:
        verify_retinaface(args)


if __name__ == "__main__":
    main()
