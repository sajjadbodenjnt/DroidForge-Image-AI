package com.droidforge.imageai

/**
 * JNI bridge for llama.cpp. The GGUF must be downloaded before loading.
 * Model loading and generation must run on a background dispatcher.
 */
object NativeLlama {
    init { System.loadLibrary("droidforge_llama") }

    external fun loadModel(absolutePath: String): Boolean
    external fun generateSvg(prompt: String): String
}
