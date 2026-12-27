# AI RoadGuard – Android starter v0.2

## Implemented in this stage
- Kotlin + Jetpack Compose Android app shell
- English/Urdu UI language toggle for core navigation and scan guidance
- CameraX rear-camera preview and still-photo capture
- Manual image selection from the device
- Fused Location Provider last-known GPS coordinate retrieval after capture
- TensorFlow Lite model-loading boundary and honest model-availability status

## Important limitations
This is a development starter, not a production-ready road-damage detector.
No trained `roadguard.tflite` model is included. The app will not claim pothole/crack detections until a trained model, matching preprocessing, and output decoder are integrated and validated. The current GPS capture uses the device's last-known location; production needs a fresh-location request, accuracy/time metadata, permission rationale, and background-location design only if legally and operationally necessary. Camera scanning is foreground-only.

## Open in Android Studio
1. Extract the ZIP.
2. Open the `AI_RoadGuard_Android_Starter` folder in Android Studio.
3. Allow Gradle sync and install Android SDK 35 if prompted.
4. Run on a physical Android device; camera/GPS features require device permissions.

## Next required milestone
Select or train a detection model and document its input/output tensor format. Then implement:
- frame preprocessing and inference with TensorFlow Lite
- bounding-box/class/confidence decoding
- confidence thresholds and duplicate suppression
- severity rubric validated against labeled images
- local persistence and map-backed report upload

## Research evaluation
Measure precision, recall, F1-score, mAP@0.5, inference latency, model size, battery consumption, and GPS error. Separate model detection from human-verified maintenance reports.
