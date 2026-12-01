# DroidForge Image AI

Android Studio project for an offline-first vector image creation app.

## Current features
- Kotlin + Jetpack Compose Android interface.
- Offline SVG template renderer for landscape, flower, city, and robot scenes.
- Qwen2.5-Coder-1.5B-Instruct Q4_K_M GGUF download through Android DownloadManager.
- JNI bridge and CMake configuration that fetch llama.cpp and build an arm64-v8a native inference library.
- Load the downloaded GGUF into llama.cpp and request SVG markup from the Qwen code model.
- In-app SVG preview and SVG, PNG, WebP export.

## Important limitations / verification
- The native llama.cpp integration has been added to source, but a successful Android NDK build and on-device model inference have **not yet been verified**. Treat it as experimental until the CI build and a real phone test pass.
- Qwen2.5-Coder is a text/code model, not a diffusion image model. It can generate vector SVG markup; it does not create photorealistic raster images like a dedicated diffusion model.
- Model file is approximately 1.12 GB. First download requires internet; after download, the file remains in app-specific storage. The app also needs enough free RAM to load the model and context.
- Native build currently targets arm64-v8a only. CMake fetches llama.cpp from its upstream master branch; pin an upstream commit before a production release.

## Build
Open the repository in Android Studio and sync Gradle, or run:
```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```
Requires Android SDK platform 35, JDK 17+, NDK 27.0.12077973, and CMake 3.22.1.

## CI
Pushes to `main` trigger `.github/workflows/android.yml`. The workflow builds the debug APK and uploads it as a GitHub Actions artifact if the build succeeds.

Application ID: `com.droidforge.imageai`
