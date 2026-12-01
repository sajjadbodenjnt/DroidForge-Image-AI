# DroidForge Image AI

Android Studio project for an offline-first AI-assisted vector illustration app.

## Included in source
- Jetpack Compose Android UI with prompt and style selection.
- Local offline SVG template fallback (landscape, flower, city, robot).
- Qwen2.5-Coder-1.5B-Instruct Q4_K_M GGUF download manager.
- JNI bridge to llama.cpp for loading the GGUF and generating SVG markup.
- CMake/NDK configuration for arm64-v8a, Android API 28+, and KleidiAI CPU kernels.
- SVG preview and SVG, PNG, WebP export.
- Basic safety validation rejects script tags, foreignObject, event handlers, and external resource references in generated SVG.
- GitHub Actions workflow builds a debug APK and uploads it as an artifact on successful runs.

## Important limitations
- The native integration is source-code complete as an initial implementation, but it is **not yet verified by a successful CI APK build or a real-device inference test**. Do not treat this as a release-ready APK until both checks pass.
- Qwen2.5-Coder is a text/code model, not a diffusion image model. It can generate vector SVG markup; it cannot produce photorealistic images like a dedicated diffusion model.
- The GGUF is approximately 1.12 GB. First download requires internet. Loading needs additional RAM for the model, context, and Android itself.
- The app currently targets arm64-v8a only.
- CMake currently fetches llama.cpp from upstream master. Pin a tested upstream commit before production release.

## Build
Requirements: Android Studio, JDK 17+, Android SDK platform 35, NDK 27.0.12077973, CMake 3.22.1.

From the project root:
```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

The APK, if the build succeeds, is at:
`app/build/outputs/apk/debug/app-debug.apk`

## Run
1. Install the debug APK on an arm64-v8a Android device (Android 9/API 28 or newer).
2. Download the Qwen GGUF model from inside the app.
3. Tap **Load AI Model** and wait for loading to finish.
4. Enter a description and tap **Generate with Qwen AI**.
5. Export the resulting SVG as SVG, PNG, or WebP.

If the model is not loaded, **Generate Vector** uses the local template fallback.

Application ID: `com.droidforge.imageai`
