"""
Real-Time Object Detection Using YOLOv3 - Video file
Per Slide 24: Point at video file, get real-time output.
"""
import sys
import cv2
import time
from ultralytics import YOLO


def main():
    if len(sys.argv) < 2:
        print("Usage: python detect_video.py <path_to_video.mp4>")
        return

    video_path = sys.argv[1]
    cap = cv2.VideoCapture(video_path)
    if not cap.isOpened():
        print(f"Error: Could not open video: {video_path}")
        return

    print("Loading YOLOv3 model...")
    model = YOLO("yolov3.pt")

    fps_list = []
    print("Press 'q' to quit.")

    while True:
        t0 = time.perf_counter()
        ret, frame = cap.read()
        if not ret:
            break

        results = model.predict(frame, verbose=False)
        annotated = results[0].plot()

        elapsed = time.perf_counter() - t0
        fps = 1.0 / elapsed if elapsed > 0 else 0
        fps_list.append(fps)
        if len(fps_list) > 30:
            fps_list.pop(0)
        avg_fps = sum(fps_list) / len(fps_list)
        cv2.putText(annotated, f"FPS: {avg_fps:.1f}", (10, 30),
                    cv2.FONT_HERSHEY_SIMPLEX, 1, (0, 255, 0), 2)

        cv2.imshow("YOLOv3 Video Detection", annotated)
        if cv2.waitKey(1) & 0xFF == ord('q'):
            break

    cap.release()
    cv2.destroyAllWindows()
    print("Done.")


if __name__ == "__main__":
    main()
