#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <mutex>
#include <thread>
#include <algorithm>
#include "llama.h"

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "DroidForgeAI", __VA_ARGS__)

static llama_model * g_model = nullptr;
static llama_context * g_ctx = nullptr;
static std::mutex g_mutex;

extern "C" JNIEXPORT jboolean JNICALL
Java_com_droidforge_imageai_NativeLlama_loadModel(JNIEnv *env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(g_mutex);
    const char * file = env->GetStringUTFChars(path, nullptr);
    if (!file) return JNI_FALSE;
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    llama_backend_init();
    auto mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    g_model = llama_model_load_from_file(file, mp);
    env->ReleaseStringUTFChars(path, file);
    if (!g_model) { LOGE("Model load failed"); return JNI_FALSE; }
    auto cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 512;
    cp.n_threads = std::max(2u, std::thread::hardware_concurrency() > 2 ? 4u : 2u);
    cp.n_threads_batch = cp.n_threads;
    g_ctx = llama_init_from_model(g_model, cp);
    if (!g_ctx) {
        llama_model_free(g_model);
        g_model = nullptr;
        LOGE("Context creation failed");
        return JNI_FALSE;
    }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_droidforge_imageai_NativeLlama_generateSvg(JNIEnv *env, jobject, jstring userPrompt) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_ctx) return env->NewStringUTF("");
    const char * raw = env->GetStringUTFChars(userPrompt, nullptr);
    if (!raw) return env->NewStringUTF("");
    std::string prompt =
        "<|im_start|>system\nYou create valid standalone SVG illustrations. "
        "Return only SVG markup, no markdown fences or explanation. "
        "Use viewBox='0 0 1024 1024', include accessible colors and vector shapes. "
        "Do not include scripts, external resources, foreignObject, or event handlers.<|im_end|>\n"
        "<|im_start|>user\nCreate an SVG illustration for this description: ";
    prompt += raw;
    prompt += "<|im_end|>\n<|im_start|>assistant\n";
    env->ReleaseStringUTFChars(userPrompt, raw);

    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    std::vector<llama_token> tokens(prompt.size() + 16);
    int32_t n = llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(),
                               tokens.data(), (int32_t)tokens.size(), true, true);
    if (n < 0) {
        tokens.resize((size_t)-n);
        n = llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(),
                           tokens.data(), (int32_t)tokens.size(), true, true);
    }
    if (n <= 0 || n > (int32_t)llama_n_ctx(g_ctx) - 256) return env->NewStringUTF("");
    tokens.resize(n);
    llama_memory_clear(llama_get_memory(g_ctx), true);
    auto batch = llama_batch_get_one(tokens.data(), n);
    if (llama_decode(g_ctx, batch) != 0) return env->NewStringUTF("");

    auto sp = llama_sampler_chain_default_params();
    llama_sampler * sampler = llama_sampler_chain_init(sp);
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.92f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.25f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    for (int i = 0; i < 1800; ++i) {
        llama_token token = llama_sampler_sample(sampler, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) break;
        char piece[4096];
        int32_t count = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, true);
        if (count > 0) output.append(piece, (size_t)count);
        if (output.find("</svg>") != std::string::npos) break;
        batch = llama_batch_get_one(&token, 1);
        if (llama_decode(g_ctx, batch) != 0) break;
    }
    llama_sampler_free(sampler);

    auto start = output.find("<svg");
    auto end = output.rfind("</svg>");
    if (start == std::string::npos || end == std::string::npos || end <= start) {
        return env->NewStringUTF("");
    }
    output = output.substr(start, end + 6 - start);
    return env->NewStringUTF(output.c_str());
}
