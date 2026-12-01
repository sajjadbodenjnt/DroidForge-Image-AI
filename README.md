# DroidForge Image AI

An Android Studio project for an offline prompt-to-vector illustration app.

## First MVP includes
- Kotlin + Jetpack Compose Android interface.
- Offline local keyword-based prompt classification.
- SVG scenes for landscapes, flowers, cities, and robots.
- In-app SVG preview.
- Save SVG through Android's document picker.
- No network permission is requested.

## Important limitations
This is an early functional vector-art MVP, **not yet a neural image-generation model**. Qwen2.5-Coder inference, automatic model download/management, genuine free-form prompt-to-SVG generation, PNG/WebP export, and diffusion-based photorealistic generation are not implemented yet.

## Build
The repository includes Gradle wrapper properties but not the wrapper JAR. On a machine with Gradle installed, run:
```bash
gradle wrapper --gradle-version 8.9
gradle assembleDebug
```
Requires Android SDK platform 35 and JDK 17+.

Application ID: `com.droidforge.imageai`
