# ~/anvi/scripts/extract_frames.py
import cv2
from pathlib import Path

VIDEO_DIR = Path("/home/j-k14s301/datasets/raw_videos")
OUTPUT_DIR = Path("/home/j-k14s301/datasets/team_capture/images")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

FRAME_INTERVAL = 15   # 30fps 영상에서 0.5초마다 1장 = 분당 120장

for video_path in VIDEO_DIR.glob("*.mp4"):
    cap = cv2.VideoCapture(str(video_path))
    stem = video_path.stem
    i, saved = 0, 0
    while True:
        ret, frame = cap.read()
        if not ret: break
        if i % FRAME_INTERVAL == 0:
            out = OUTPUT_DIR / f"{stem}_f{saved:04d}.jpg"
            cv2.imwrite(str(out), frame)
            saved += 1
        i += 1
    cap.release()
    print(f"✅ {stem}: {saved}장 추출")