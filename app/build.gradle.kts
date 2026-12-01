plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}
android {
 namespace = "com.droidforge.imageai"
 compileSdk = 35
 ndkVersion = "27.0.12077973"
 defaultConfig {
  applicationId = "com.droidforge.imageai"
  minSdk = 28
  targetSdk = 35
  versionCode = 2
  versionName = "0.2.0"
  ndk { abiFilters += listOf("arm64-v8a") }
  externalNativeBuild {
   cmake { cppFlags += listOf("-std=c++17"); arguments += listOf("-DANDROID_STL=c++_shared", "-DANDROID_PLATFORM=android-28", "-DCMAKE_BUILD_TYPE=Release", "-DGGML_CPU_KLEIDIAI=ON") }
  }
 }
 buildFeatures { compose = true }
 externalNativeBuild {
  cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" }
 }
 compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
 implementation(composeBom)
 implementation("androidx.activity:activity-compose:1.10.1")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.foundation:foundation")
 implementation("com.caverock:androidsvg-aar:1.4")
 debugImplementation("androidx.compose.ui:ui-tooling")
}
