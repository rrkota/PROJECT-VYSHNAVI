# Real-Time Object Detection Using YOLOv3 — PROJECT-VYSHNAVI

**Presentation:** YOLOv3-Presentation (1).pdf  
**Team:** P. Hansika, K. Vyshnavi, Y. Sri Vidya  
**Goal:** 45 FPS (desktop), 78.9% mAP; 15 FPS on mobile (Slide 1–2, 24).

---

## Project layout

| Folder      | Platform | Tech stack | Use |
|------------|----------|------------|-----|
| **desktop/** | Laptop/PC | Python 3.8+, PyTorch, OpenCV, Ultralytics YOLOv3 | Run on your laptop first |
| **android/** | Android phone | Kotlin, CameraX, TensorFlow Lite | Build APK and run on your phone |

---

## 1. Test on laptop (desktop)

```bash
cd C:\Users\kravi\Desktop\PROJECT-VYSHNAVI\desktop
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
python detect_webcam.py
```

- **Webcam:** `python detect_webcam.py`  
- **Image:** `python detect_image.py path\to\image.jpg`  
- **Video:** `python detect_video.py path\to\video.mp4`  

First run downloads YOLOv3 weights (~236 MB). Target: ~45 FPS on GPU, ~10 FPS on CPU (Slide 21).

---

## 2. Run on Android phone

1. Open **Android Studio** → **File → Open** → `C:\Users\kravi\Desktop\PROJECT-VYSHNAVI\android`
2. Connect your phone (USB debugging on), then click **Run**
3. Optional: add a TFLite model to `android/app/src/main/assets/` for on-device detection (see `android/README.md` and `android/app/src/main/assets/README_MODEL.txt`)

APK for install without Android Studio: **Build → Build APK(s)** → use `app/build/outputs/apk/debug/app-debug.apk`.

---

## Tech stack (from presentation)

- **Slide 21:** Python 3.8+, PyTorch 1.9+, TensorFlow 2.6+, OpenCV 4.5+, NumPy, Pandas; Android Studio for APK  
- **Slide 22:** `torch`, `opencv`, load YOLOv3, resize 416×416, inference, draw boxes  
- **Slide 24:** Desktop = PyTorch + OpenCV + yolov3.weights; Mobile = YOLOv5-nano, TFLite, 15 FPS on 480p  

All code follows this stack and the presentation flow.
