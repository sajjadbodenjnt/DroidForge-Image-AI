# DroidForge Image AI

Android Studio project for an offline-first image creation app.

## Implemented in the current MVP
- Kotlin + Jetpack Compose Android interface.
- Offline local SVG illustration renderer (landscape, flower, city, robot scene templates).
- In-app SVG preview.
- Export SVG, PNG, and WebP using AndroidSVG rasterization.
- User-initiated Qwen2.5-Coder-1.5B-Instruct Q4_K_M GGUF download with Android DownloadManager and progress display.
- Model is stored in the app-specific external files directory; no storage permission is needed.
- GitHub Actions workflow builds a debug APK and uploads it as an artifact.

## Important current limitations
The Qwen GGUF **download manager is implemented, but native llama.cpp inference is not yet integrated**. Downloading the model does not yet enable AI-generated SVG. Current generation still uses deterministic local SVG templates and keyword matching. Diffusion-based photorealistic image generation is not implemented.

The selected Qwen model file is approximately 1.12 GB. First download requires internet; after download, the model file remains on the device. Model source: https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF

## Build
Open this repository in Android Studio and sync Gradle, or run:
```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```
Requires Android SDK platform 35 and JDK 17+.

## CI
Pushes to `main` trigger `.github/workflows/android.yml`. The workflow generates the Gradle wrapper, builds `app-debug.apk`, and uploads it as a GitHub Actions artifact.

Application ID: `com.droidforge.imageai`
