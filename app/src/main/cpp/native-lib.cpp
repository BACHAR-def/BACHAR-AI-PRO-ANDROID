#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>

#include "llama.h"

static llama_model * model = nullptr;
static llama_context * ctx = nullptr;
static const llama_vocab * vocab = nullptr;
static llama_sampler * sampler = nullptr;
static llama_batch_ext * batch = nullptr;

static std::mutex engine_mutex;
static bool backend_ready = false;

static void release_engine() {
    if (batch) {
        llama_batch_ext_free(batch);
        batch = nullptr;
    }
    if (sampler) {
        llama_sampler_free(sampler);
        sampler = nullptr;
    }
    if (ctx) {
        llama_free(ctx);
        ctx = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }
    vocab = nullptr;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_org_bachar_aipro_MainActivity_loadModel(
        JNIEnv * env, jobject thiz, jstring path) {

    std::lock_guard<std::mutex> lock(engine_mutex);

    const char * file_path = env->GetStringUTFChars(path, nullptr);
    if (!file_path) return JNI_FALSE;

    release_engine();

    if (!backend_ready) {
        llama_backend_init();
        backend_ready = true;
    }

    llama_model_params model_params =
        llama_model_default_params();

    model = llama_model_load_from_file(
        file_path, model_params
    );

    env->ReleaseStringUTFChars(path, file_path);

    if (!model) {
        release_engine();
        return JNI_FALSE;
    }

    vocab = llama_model_get_vocab(model);

    llama_context_params context_params =
        llama_context_default_params();

    context_params.n_ctx = 1024;
    context_params.n_batch = 1;
    context_params.n_ubatch = 1;
    context_params.n_threads = 4;
    context_params.n_threads_batch = 4;

    ctx = llama_init_from_model(model, context_params);

    if (!ctx) {
        release_engine();
        return JNI_FALSE;
    }

    batch = llama_batch_ext_init(ctx);

    auto sampler_params =
        llama_sampler_chain_default_params();

    sampler = llama_sampler_chain_init(sampler_params);

    if (!batch || !sampler) {
        release_engine();
        return JNI_FALSE;
    }

    llama_sampler_chain_add(
        sampler, llama_sampler_init_greedy()
    );

    return JNI_TRUE;
}

static bool process_token(
        llama_token token,
        llama_pos position,
        bool want_logits) {

    llama_batch_ext_clear(batch);

    int index = llama_batch_ext_add_token(
        batch, 0, token
    );

    if (index < 0) return false;

    if (!llama_batch_ext_set_pos(
            batch, index, &position)) {
        return false;
    }

    if (!llama_batch_ext_set_output_logits(
            batch, index, want_logits)) {
        return false;
    }

    return llama_process(
        ctx, LLAMA_PROCESS_TYPE_DECODE, batch
    ) == 0;
}

static bool tokenize_text(
        const std::string & text,
        std::vector<llama_token> & tokens) {

    int32_t needed = llama_tokenize(
        vocab,
        text.c_str(),
        (int32_t) text.size(),
        nullptr,
        0,
        false,
        true
    );

    if (needed == INT32_MIN) return false;

    if (needed < 0) needed = -needed;
    if (needed == 0) return false;

    tokens.resize(needed);

    int32_t result = llama_tokenize(
        vocab,
        text.c_str(),
        (int32_t) text.size(),
        tokens.data(),
        needed,
        false,
        true
    );

    if (result < 0) return false;

    tokens.resize(result);
    return !tokens.empty();
}

static bool append_piece(
        llama_token token,
        std::string & answer) {

    std::vector<char> buffer(256);

    int32_t count = llama_token_to_piece(
        vocab, token, buffer.data(),
        (int32_t) buffer.size(), 0, false
    );

    if (count < 0) {
        buffer.resize(-count);

        count = llama_token_to_piece(
            vocab, token, buffer.data(),
            (int32_t) buffer.size(), 0, false
        );
    }

    if (count < 0) return false;

    answer.append(buffer.data(), count);
    return true;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_org_bachar_aipro_MainActivity_generate(
        JNIEnv * env, jobject thiz, jstring input) {

    std::lock_guard<std::mutex> lock(engine_mutex);

    if (!model || !ctx || !vocab || !sampler || !batch) {
        return env->NewStringUTF(
            "Erreur : importe et charge d'abord le modèle Qwen."
        );
    }

    const char * user_text =
        env->GetStringUTFChars(input, nullptr);

    if (!user_text) {
        return env->NewStringUTF("Erreur de lecture du message.");
    }

    std::string prompt =
        "<|im_start|>system\n"
        "Tu es BACHAR AI PRO. Réponds toujours en français, "
        "clairement et avec des explications simples."
        "<|im_end|>\n"
        "<|im_start|>user\n";

    prompt += user_text;
    prompt +=
        "\n<|im_end|>\n"
        "<|im_start|>assistant\n";

    env->ReleaseStringUTFChars(input, user_text);

    std::vector<llama_token> tokens;

    if (!tokenize_text(prompt, tokens)) {
        return env->NewStringUTF("Erreur : tokenisation impossible.");
    }

    if (tokens.size() >= 1024) {
        return env->NewStringUTF(
            "Message trop long. Essaie un message plus court."
        );
    }

    llama_memory_clear(llama_get_memory(ctx), true);
    llama_sampler_reset(sampler);

    for (size_t i = 0; i < tokens.size(); ++i) {
        bool last = (i == tokens.size() - 1);

        if (!process_token(
                tokens[i], (llama_pos)i, last)) {
            return env->NewStringUTF(
                "Erreur pendant le traitement du message."
            );
        }
    }

    std::string answer;

    for (int i = 0; i < 128; ++i) {
        llama_token token =
            llama_sampler_sample(sampler, ctx, -1);

        if (llama_vocab_is_eog(vocab, token)) {
            break;
        }

        if (!append_piece(token, answer)) {
            break;
        }

        if (!process_token(
                token,
                (llama_pos)(tokens.size() + i),
                true)) {
            break;
        }
    }

    if (answer.empty()) {
        answer = "Je n'ai pas pu générer de réponse.";
    }

    return env->NewStringUTF(answer.c_str());
}

extern "C"
JNIEXPORT void JNICALL
Java_org_bachar_aipro_MainActivity_unloadModel(
        JNIEnv * env, jobject thiz) {

    std::lock_guard<std::mutex> lock(engine_mutex);
    release_engine();
}
