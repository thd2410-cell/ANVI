"""
ANVI — Webcam Realtime Inference Test

노트북 웹캠으로 학습된 YOLO26n best.pt를 실시간 추론하는 테스트 스크립트.

사용 예:
    python scripts/webcam_test.py
    python scripts/webcam_test.py --weights weights/best.pt --conf 0.4 --cam 0
    python scripts/webcam_test.py --source path/to/video.mp4   # 영상 파일도 가능
    python scripts/webcam_test.py --save                       # 시작과 동시에 녹화
    python scripts/webcam_test.py --record-dir recordings      # 녹화 저장 폴더 변경

키 조작:
    q / ESC   종료
    s         현재 프레임 캡처 (screenshots/ 에 저장)
    p         일시정지 / 재개
    r         녹화 시작 / 중지 (토글) — 매번 새 mp4 파일 생성
"""
from __future__ import annotations

import argparse
import sys
import time
from datetime import datetime
from pathlib import Path

import cv2
from ultralytics import YOLO


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description="ANVI webcam realtime inference")
    p.add_argument("--weights", type=str, default="weights/best.pt",
                   help="YOLO .pt 가중치 경로")
    p.add_argument("--source", type=str, default=None,
                   help="비디오 파일 경로 (지정 시 --cam 무시)")
    p.add_argument("--cam", type=int, default=0,
                   help="웹캠 인덱스 (기본 0)")
    p.add_argument("--conf", type=float, default=0.35, help="confidence 임계값")
    p.add_argument("--iou", type=float, default=0.5, help="NMS IoU 임계값")
    p.add_argument("--imgsz", type=int, default=640, help="추론 입력 크기")
    p.add_argument("--device", type=str, default=None,
                   help="추론 디바이스 (예: 'cpu', '0', 'cuda:0'). 미지정 시 자동")
    p.add_argument("--width", type=int, default=1280, help="웹캠 캡처 너비")
    p.add_argument("--height", type=int, default=720, help="웹캠 캡처 높이")
    p.add_argument("--save", action="store_true",
                   help="시작과 동시에 녹화 시작 (실행 중 r 키로도 토글 가능)")
    p.add_argument("--record-dir", type=str,
                   default=r"C:\Users\SSAFY\Downloads",
                   help=r"녹화 mp4 저장 폴더 (기본 C:\Users\SSAFY\Downloads)")
    p.add_argument("--codec", type=str, default="mp4v",
                   help="VideoWriter FourCC 코덱 (예: mp4v, avc1, XVID)")
    p.add_argument("--mirror", action="store_true",
                   help="웹캠 좌우 반전 (셀카 모드)")
    return p.parse_args()


def open_capture(args: argparse.Namespace) -> cv2.VideoCapture:
    if args.source:
        cap = cv2.VideoCapture(args.source)
        if not cap.isOpened():
            sys.exit(f"[ERROR] 비디오 열기 실패: {args.source}")
        return cap

    # Windows에서 DSHOW 백엔드가 안정적
    backend = cv2.CAP_DSHOW if sys.platform.startswith("win") else cv2.CAP_ANY
    cap = cv2.VideoCapture(args.cam, backend)
    if not cap.isOpened():
        sys.exit(f"[ERROR] 웹캠 열기 실패: index={args.cam}")

    cap.set(cv2.CAP_PROP_FRAME_WIDTH, args.width)
    cap.set(cv2.CAP_PROP_FRAME_HEIGHT, args.height)
    cap.set(cv2.CAP_PROP_FPS, 30)
    return cap


class Recorder:
    """토글 가능한 mp4 녹화기. 매 시작마다 타임스탬프 파일을 생성한다."""

    def __init__(self, out_dir: Path, codec: str, fps: float, size: tuple[int, int]):
        self.out_dir = out_dir
        self.fourcc = cv2.VideoWriter_fourcc(*codec)
        self.fps = fps if fps and fps > 1 else 25.0
        self.size = size
        self.writer: cv2.VideoWriter | None = None
        self.path: Path | None = None
        self.start_t: float | None = None
        self.frames: int = 0

    @property
    def active(self) -> bool:
        return self.writer is not None

    def start(self) -> None:
        if self.active:
            return
        self.out_dir.mkdir(parents=True, exist_ok=True)
        ts = datetime.now().strftime("%Y%m%d_%H%M%S")
        self.path = self.out_dir / f"anvi_{ts}.mp4"
        self.writer = cv2.VideoWriter(str(self.path), self.fourcc, self.fps, self.size)
        if not self.writer.isOpened():
            self.writer = None
            print(f"[ERROR] VideoWriter 열기 실패 — codec/사이즈 확인: {self.path}")
            return
        self.start_t = time.time()
        self.frames = 0
        print(f"[REC] 녹화 시작 → {self.path} ({self.size[0]}x{self.size[1]} @ {self.fps:.1f}fps)")

    def write(self, frame) -> None:
        if not self.active:
            return
        h, w = frame.shape[:2]
        if (w, h) != self.size:
            frame = cv2.resize(frame, self.size)
        self.writer.write(frame)
        self.frames += 1

    def stop(self) -> None:
        if not self.active:
            return
        self.writer.release()
        dur = time.time() - (self.start_t or time.time())
        print(f"[REC] 녹화 종료 → {self.path} ({self.frames} frames, {dur:.1f}s)")
        self.writer = None
        self.path = None
        self.start_t = None
        self.frames = 0

    def toggle(self) -> None:
        self.stop() if self.active else self.start()


def main() -> None:
    args = parse_args()

    weights_path = Path(args.weights)
    if not weights_path.exists():
        sys.exit(
            f"[ERROR] 가중치 파일을 찾을 수 없음: {weights_path.resolve()}\n"
            f"        Google Drive에서 best.pt 를 받아 위 경로에 두거나 --weights 로 지정하세요."
        )

    print(f"[INFO] 모델 로드: {weights_path}")
    model = YOLO(str(weights_path))
    class_names = model.names
    print(f"[INFO] 클래스: {class_names}")

    cap = open_capture(args)
    src_desc = args.source or f"webcam #{args.cam}"
    print(f"[INFO] 입력 소스: {src_desc}")

    src_w = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)) or args.width
    src_h = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT)) or args.height
    src_fps = cap.get(cv2.CAP_PROP_FPS) or 25.0
    recorder = Recorder(Path(args.record_dir), args.codec, src_fps, (src_w, src_h))
    if args.save:
        recorder.start()

    win = "ANVI Webcam Test (q:quit  s:snapshot  p:pause  r:rec)"
    cv2.namedWindow(win, cv2.WINDOW_NORMAL)

    paused = False
    last_t = time.time()
    fps_ema = 0.0
    frame_idx = 0
    annotated = None

    snap_dir = Path("screenshots")

    try:
        while True:
            if not paused:
                ok, frame = cap.read()
                if not ok or frame is None:
                    print("[INFO] 입력 종료")
                    break
                if args.mirror:
                    frame = cv2.flip(frame, 1)

                results = model.predict(
                    source=frame,
                    conf=args.conf,
                    iou=args.iou,
                    imgsz=args.imgsz,
                    device=args.device,
                    verbose=False,
                )
                annotated = results[0].plot()

                now = time.time()
                inst_fps = 1.0 / max(now - last_t, 1e-6)
                last_t = now
                fps_ema = inst_fps if fps_ema == 0 else 0.9 * fps_ema + 0.1 * inst_fps

                n_det = len(results[0].boxes) if results[0].boxes is not None else 0
                hud = f"FPS {fps_ema:5.1f} | det {n_det} | conf>={args.conf:.2f}"
                cv2.putText(annotated, hud, (10, 28),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 255, 0), 2, cv2.LINE_AA)

                if recorder.active:
                    elapsed = time.time() - (recorder.start_t or time.time())
                    rec_hud = f"REC {elapsed:5.1f}s ({recorder.frames}f)"
                    cv2.circle(annotated, (src_w - 230, 22), 8, (0, 0, 255), -1)
                    cv2.putText(annotated, rec_hud, (src_w - 210, 28),
                                cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 0, 255), 2, cv2.LINE_AA)
                    recorder.write(annotated)

                cv2.imshow(win, annotated)
                frame_idx += 1

            key = cv2.waitKey(1) & 0xFF
            if key == ord("q") or key == 27:  # q or ESC
                break
            elif key == ord("p"):
                paused = not paused
                print(f"[INFO] {'pause' if paused else 'resume'}")
            elif key == ord("s") and annotated is not None:
                snap_dir.mkdir(parents=True, exist_ok=True)
                fp = snap_dir / f"snap_{int(time.time())}.jpg"
                cv2.imwrite(str(fp), annotated)
                print(f"[INFO] 캡처 저장: {fp}")
            elif key == ord("r"):
                recorder.toggle()
    finally:
        cap.release()
        recorder.stop()
        cv2.destroyAllWindows()


if __name__ == "__main__":
    main()
