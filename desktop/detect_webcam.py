"""
Real-Time Object Detection Using YOLOv3 - Webcam
Per YOLOv3-Presentation: 45 FPS target, 78.9% mAP (Slide 1-2).
Tech stack: Python 3.8+, PyTorch, OpenCV (Slide 21-22).
"""
import cv2
import time
from ultralytics import YOLO


def main():
    # Step 2: Load pre-trained YOLOv3 (Slide 22 - Implementation)
    print("Loading YOLOv3 model...")
    model = YOLO("yolov3.pt")  # or yolov3u.pt for Ultralytics variant

    cap = cv2.VideoCapture(0)
    if not cap.isOpened():
        print("Error: Could not open webcam.")
        return

    cap.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
    cap.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)

    print("Press 'q' to quit. Real-time object detection running...")
    fps_list = []

    while True:
        t0 = time.perf_counter()
        ret, frame = cap.read()
        if not ret:
            break

        # Step 3 & 4: Run inference (Slide 22)
        results = model.predict(frame, verbose=False)

        # Step 5: Draw results - use first result and plot boxes
        annotated = results[0].plot()  # BGR image with boxes

        elapsed = time.perf_counter() - t0
        fps = 1.0 / elapsed if elapsed > 0 else 0
        fps_list.append(fps)
        if len(fps_list) > 30:
            fps_list.pop(0)
        avg_fps = sum(fps_list) / len(fps_list)
        cv2.putText(
            annotated, f"FPS: {avg_fps:.1f}", (10, 30),
            cv2.FONT_HERSHEY_SIMPLEX, 1, (0, 255, 0), 2
        )

        cv2.imshow("YOLOv3 Real-Time Detection", annotated)
        if cv2.waitKey(1) & 0xFF == ord('q'):
            break

    cap.release()
    cv2.destroyAllWindows()
    print("Done.")


if __name__ == "__main__":
    main()
