# ~/anvi/scripts/dedupe.py
from imagededup.methods import PHash
from pathlib import Path

IMG_DIR = "/home/j-k14s301/datasets/team_capture/images"

phasher = PHash()
encodings = phasher.encode_images(image_dir=IMG_DIR)
duplicates = phasher.find_duplicates(encoding_map=encodings, max_distance_threshold=5)

# 중복 제거
removed = 0
for img, dups in duplicates.items():
    for dup in dups:
        dup_path = Path(IMG_DIR) / dup
        if dup_path.exists():
            dup_path.unlink()
            removed += 1
print(f"✅ {removed}장 중복 제거")