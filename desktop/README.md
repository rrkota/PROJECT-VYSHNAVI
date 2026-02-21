# Real-Time Object Detection Using YOLOv3 — Desktop

**Project:** Presented by P. Hansika, K. Vyshnavi, Y. Sri Vidya  
**Goal:** 45 FPS, 78.9% mAP (per presentation).  
**Tech stack:** Python 3.8+, PyTorch, OpenCV, NumPy (Slide 21–22).

## Quick start (laptop)

### 1. Create virtual environment (recommended)

```bash
cd C:\Users\kravi\Desktop\PROJECT-VYSHNAVI\desktop
python -m venv venv
venv\Scripts\activate
```

### 2. Install dependencies

```bash
pip install -r requirements.txt
```

### 3. Run

- **Webcam (real-time):**  
  `python detect_webcam.py`
- **Image file:**  
  `python detect_image.py path\to\photo.jpg`
- **Video file:**  
  `python detect_video.py path\to\video.mp4`

Press **q** to quit webcam/video. First run will download YOLOv3 weights (~236 MB).

## Hardware (from presentation)

- **GPU:** 45 FPS (e.g. NVIDIA RTX 3080)
- **CPU:** ~10 FPS
- **RAM:** 16 GB recommended  
- **Storage:** ~500 MB for model

## Folder structure

```
desktop/
  requirements.txt   # Python deps
  detect_webcam.py   # Live webcam
  detect_image.py    # Single image
  detect_video.py    # Video file
  README.md
```
