# Real-Time Object Detection — Android (YOLOv3 / YOLOv5-nano)

**Per Slide 24:** YOLOv5-nano, TensorFlow Lite, 15 FPS on 480p (e.g. POCO C65).

## Run on your phone

### 1. Open in Android Studio

1. Install [Android Studio](https://developer.android.com/studio).
2. **File → Open** → select folder:  
   `C:\Users\kravi\Desktop\PROJECT-VYSHNAVI\android`
3. Let Gradle sync (first time may download SDK and dependencies).

### 2. Add launcher icon (if missing)

If the project has no launcher icon, Android Studio may warn. Use **File → New → Image Asset** to add an icon, or temporarily use a built-in drawable in `AndroidManifest.xml` for testing.

### 3. Add TFLite model (required for detection)

- The app loads `detect.tflite` from assets (no cache). Model must have TFLite Model Metadata.
- Run from the `android` folder: `.\download_tflite_model.ps1` to download a compatible model.
- Or see `HOW_TO_ADD_TFLITE.txt` in the project root and `app/src/main/assets/README_MODEL.txt`.

Without a valid model, the app shows the camera preview and a status message.

### 4. Build and run on device

1. Enable **Developer options** and **USB debugging** on your Android phone.
2. Connect the phone via USB.
3. In Android Studio, choose your device in the run dropdown and click **Run** (green play).

APK output (for sharing/install without Android Studio):

- **Build → Build Bundle(s) / APK(s) → Build APK(s)**  
- APK path: `app/build/outputs/apk/debug/app-debug.apk`

## Tech stack (from presentation)

- **Language:** Kotlin  
- **Camera:** CameraX  
- **ML:** TensorFlow Lite (add your .tflite model)  
- **Target:** 15 FPS on 480p, 2–4 GB RAM (Slide 21–24)
