"""
ArcFace ResNet-50 ONNX → TFLite INT8 변환 스크립트.

사용법:
    python tools/convert_arcface.py \
        --onnx tools/onnx/w600k_r50.onnx \
        --output ANDROID/app/src/main/assets/arcface_r50_int8.tflite

자세한 내용은 docs/arcface_conversion_guide.md 참고.
"""

from __future__ import annotations

import argparse
import os
import shutil
import sys
import tempfile
from pathlib import Path

import numpy as np


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser()
    p.add_argument("--onnx", required=True, help="입력 ONNX 파일 경로")
    p.add_argument("--output", required=True, help="출력 TFLite 파일 경로")
    p.add_argument(
        "--rep-dir",
        default=None,
        help="representative dataset 폴더 (얼굴 jpg/png). 미지정 시 노이즈 100장 사용",
    )
    p.add_argument(
        "--input-format",
        choices=["nhwc", "nchw"],
        default="nchw",
        help="ONNX 입력 레이아웃. InsightFace 기본은 NCHW.",
    )
    p.add_argument(
        "--input-size",
        type=int,
        default=112,
        help="모델 입력 한 변 크기 (기본 112)",
    )
    return p.parse_args()


def onnx_to_savedmodel(onnx_path: str, savedmodel_dir: str) -> None:
    import onnx
    from onnx_tf.backend import prepare

    print(f"[1/3] ONNX 로드: {onnx_path}")
    model = onnx.load(onnx_path)
    onnx.checker.check_model(model)

    print("[1/3] TF SavedModel 변환 중 ...")
    tf_rep = prepare(model)
    tf_rep.export_graph(savedmodel_dir)
    print(f"[1/3] SavedModel 저장: {savedmodel_dir}")


def representative_dataset_factory(
    input_size: int,
    input_format: str,
    rep_dir: str | None,
):
    """TFLite INT8 calibration용 representative dataset generator."""
    import tensorflow as tf

    def to_nhwc(img: np.ndarray) -> np.ndarray:
        # img: (H, W, 3) float32 in [-1, 1]
        if input_format == "nchw":
            return np.transpose(img, (2, 0, 1))[None, ...]
        return img[None, ...]

    def gen():
        if rep_dir is not None and os.path.isdir(rep_dir):
            paths = [
                os.path.join(rep_dir, f)
                for f in os.listdir(rep_dir)
                if f.lower().endswith((".jpg", ".jpeg", ".png"))
            ]
            print(f"[2/3] representative dataset: 실제 이미지 {len(paths)}장")
            for p in paths[:200]:
                raw = tf.io.read_file(p)
                img = tf.image.decode_image(raw, channels=3, expand_animations=False)
                img = tf.image.resize(img, [input_size, input_size])
                img = (tf.cast(img, tf.float32) - 127.5) / 128.0
                yield [to_nhwc(img.numpy()).astype(np.float32)]
        else:
            print("[2/3] representative dataset: 노이즈 100장 (실제 이미지 권장)")
            rng = np.random.default_rng(42)
            for _ in range(100):
                noise = rng.standard_normal((input_size, input_size, 3)).astype(np.float32) * 0.5
                noise = np.clip(noise, -1.0, 1.0)
                yield [to_nhwc(noise).astype(np.float32)]

    return gen


def savedmodel_to_tflite_int8(
    savedmodel_dir: str,
    output_path: str,
    input_size: int,
    input_format: str,
    rep_dir: str | None,
) -> None:
    import tensorflow as tf

    print("[2/3] TFLite INT8 변환 중 ...")
    converter = tf.lite.TFLiteConverter.from_saved_model(savedmodel_dir)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.representative_dataset = representative_dataset_factory(
        input_size=input_size, input_format=input_format, rep_dir=rep_dir
    )
    converter.target_spec.supported_ops = [
        tf.lite.OpsSet.TFLITE_BUILTINS_INT8,
    ]
    converter.inference_input_type = tf.float32
    converter.inference_output_type = tf.float32

    try:
        tflite_bytes = converter.convert()
    except Exception as e:
        print("[2/3] INT8 변환 실패 — Float32 fallback 시도 ...", file=sys.stderr)
        print(f"  사유: {e}", file=sys.stderr)
        converter = tf.lite.TFLiteConverter.from_saved_model(savedmodel_dir)
        tflite_bytes = converter.convert()

    Path(output_path).parent.mkdir(parents=True, exist_ok=True)
    with open(output_path, "wb") as f:
        f.write(tflite_bytes)
    print(f"[2/3] TFLite 저장: {output_path}  ({len(tflite_bytes) / 1024 / 1024:.1f}MB)")


def verify(output_path: str) -> None:
    import tensorflow as tf

    print("[3/3] 입출력 shape 검증 ...")
    interpreter = tf.lite.Interpreter(model_path=output_path)
    interpreter.allocate_tensors()
    in_details = interpreter.get_input_details()
    out_details = interpreter.get_output_details()
    print(f"  input  shape={in_details[0]['shape']} dtype={in_details[0]['dtype'].__name__}")
    print(f"  output shape={out_details[0]['shape']} dtype={out_details[0]['dtype'].__name__}")
    print("[3/3] 완료")


def main() -> None:
    args = parse_args()
    if not os.path.isfile(args.onnx):
        print(f"입력 ONNX 파일 없음: {args.onnx}", file=sys.stderr)
        sys.exit(1)

    with tempfile.TemporaryDirectory() as tmp:
        savedmodel_dir = os.path.join(tmp, "savedmodel")
        try:
            onnx_to_savedmodel(args.onnx, savedmodel_dir)
            savedmodel_to_tflite_int8(
                savedmodel_dir=savedmodel_dir,
                output_path=args.output,
                input_size=args.input_size,
                input_format=args.input_format,
                rep_dir=args.rep_dir,
            )
            verify(args.output)
        finally:
            if os.path.isdir(savedmodel_dir):
                shutil.rmtree(savedmodel_dir, ignore_errors=True)


if __name__ == "__main__":
    main()
