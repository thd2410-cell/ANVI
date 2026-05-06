"""
RetinaFace MobileNet 0.25 PyTorch (.pth) → ONNX 변환 스크립트.

biubug6/Pytorch_Retinaface 의 모델 정의를 사용한다.

사용법:
    git clone https://github.com/biubug6/Pytorch_Retinaface.git tools/Pytorch_Retinaface
    wget https://huggingface.co/py-feat/retinaface/resolve/main/mobilenet0.25_Final.pth \
        -O tools/onnx/mobilenet0.25_Final.pth

    python tools/convert_retinaface.py \
        --weights tools/onnx/mobilenet0.25_Final.pth \
        --output tools/onnx/retinaface_mnet.onnx \
        --pytorch-retinaface tools/Pytorch_Retinaface

출력 ONNX 스펙:
    input  : shape (1, 3, H, W)  — RGB, [0, 1] 정규화 (BGR mean 빼는 건 추론 시 처리)
    output : 3개의 head — bbox (1, anchors, 4), classifications (1, anchors, 2), landmarks (1, anchors, 10)

이후 멘토님께 ONNX 만 전달하면 TFLite 변환 가능.
"""

from __future__ import annotations

import argparse
import os
import sys
from collections import OrderedDict


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser()
    p.add_argument("--weights", required=True, help="입력 .pth 가중치 경로")
    p.add_argument("--output", required=True, help="출력 .onnx 경로")
    p.add_argument(
        "--pytorch-retinaface",
        required=True,
        help="biubug6/Pytorch_Retinaface 레포가 클론된 폴더 경로",
    )
    p.add_argument("--input-size", type=int, default=640, help="입력 해상도 (정사각, 기본 640)")
    p.add_argument("--opset", type=int, default=12, help="ONNX opset 버전")
    return p.parse_args()


def remove_module_prefix(state_dict):
    """nn.DataParallel 로 학습된 경우 'module.' prefix 제거."""
    new_state = OrderedDict()
    for k, v in state_dict.items():
        new_state[k[7:] if k.startswith("module.") else k] = v
    return new_state


def main() -> None:
    args = parse_args()

    # biubug6 레포의 모델 정의를 import 가능하게 sys.path 추가
    if not os.path.isdir(args.pytorch_retinaface):
        print(f"Pytorch_Retinaface 레포 폴더 없음: {args.pytorch_retinaface}", file=sys.stderr)
        print("  먼저 다음 명령으로 클론하세요:", file=sys.stderr)
        print("  git clone https://github.com/biubug6/Pytorch_Retinaface.git tools/Pytorch_Retinaface", file=sys.stderr)
        sys.exit(1)
    sys.path.insert(0, args.pytorch_retinaface)

    import torch
    from data import cfg_mnet  # type: ignore  # biubug6 레포 내부
    from models.retinaface import RetinaFace  # type: ignore

    print(f"[1/3] 모델 정의 로드 (cfg=cfg_mnet, MobileNet 0.25)")
    cfg = cfg_mnet
    cfg["pretrain"] = False  # 가중치는 나중에 로드하므로 초기화 시 프리트레인 로드 방지
    # ONNX export 시에는 학습용 컴포넌트(BN momentum 등)가 영향 없도록 phase='test'
    net = RetinaFace(cfg=cfg, phase="test")

    print(f"[2/3] 가중치 로드: {args.weights}")
    state = torch.load(args.weights, map_location="cpu")
    state = remove_module_prefix(state)
    net.load_state_dict(state, strict=True)
    net.eval()

    print(f"[3/3] ONNX export → {args.output}")
    os.makedirs(os.path.dirname(args.output) or ".", exist_ok=True)
    dummy = torch.randn(1, 3, args.input_size, args.input_size, dtype=torch.float32)
    torch.onnx.export(
        net,
        dummy,
        args.output,
        input_names=["input"],
        output_names=["bbox", "conf", "landmark"],
        opset_version=args.opset,
        do_constant_folding=True,
    )

    # 검증
    import onnx

    model = onnx.load(args.output)
    onnx.checker.check_model(model)
    size_mb = os.path.getsize(args.output) / 1024 / 1024
    print(f"[3/3] 완료 — {args.output} ({size_mb:.1f}MB)")
    print()
    print("출력 ONNX 스펙 요약:")
    print(f"  input  shape=(1, 3, {args.input_size}, {args.input_size})  NCHW float32")
    print("  outputs:")
    print("    - bbox     : (1, anchors, 4)")
    print("    - conf     : (1, anchors, 2)   softmax 통과 전")
    print("    - landmark : (1, anchors, 10)  (lex,ley, rex,rey, nx,ny, mlx,mly, mrx,mry)")
    print()
    print("→ 멘토님께 위 ONNX 파일을 TFLite 변환 요청하시면 됩니다.")


if __name__ == "__main__":
    main()
