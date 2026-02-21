"""
Real-Time Object Detection Using YOLOv3 - Image file
Per presentation: load image, run inference, draw boxes (Slide 22).
"""
import sys
import cv2
from ultralytics import YOLO


def main():
    if len(sys.argv) < 2:
        print("Usage: python detect_image.py <path_to_image.jpg>")
        print("Example: python detect_image.py photo.jpg")
        return

    image_path = sys.argv[1]
    img = cv2.imread(image_path)
    if img is None:
        print(f"Error: Could not read image: {image_path}")
        return

    print("Loading YOLOv3 model...")
    model = YOLO("yolov3.pt")

    results = model.predict(img, verbose=False)
    annotated = results[0].plot()

    out_path = image_path.rsplit(".", 1)[0] + "_detected.jpg"
    cv2.imwrite(out_path, annotated)
    print(f"Saved: {out_path}")

    cv2.imshow("YOLOv3 Detection", annotated)
    print("Press any key to close.")
    cv2.waitKey(0)
    cv2.destroyAllWindows()


if __name__ == "__main__":
    main()
