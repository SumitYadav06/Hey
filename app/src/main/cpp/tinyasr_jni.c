/* Hey Shri JNI bridge for tinyasr (Apache-2.0, dkaraush/tinyasr).
 * Sirf C API ko Java se bulane layak banata hai. Native lib na
 * bane/load na ho to Java taraf guard hai — app purane raaste
 * (Google/Vosk) se chalti rahegi, crash nahi hoga. */
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "tinyasr.h"

static jstring to_jstring(JNIEnv *env, const char *s) {
    return (*env)->NewStringUTF(env, s ? s : "");
}

JNIEXPORT jint JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeVersion(JNIEnv *env, jclass cls) {
    (void) env; (void) cls;
    return (jint) tinyasr_version();
}

/* Model load: handle (pointer) ya 0 fail par. errOut[0] me wajah. */
JNIEXPORT jlong JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeLoad(JNIEnv *env, jclass cls,
        jstring modelPath, jstring vadPath, jobjectArray errOut) {
    (void) cls;
    const char *mp = (*env)->GetStringUTFChars(env, modelPath, NULL);
    const char *vp = (*env)->GetStringUTFChars(env, vadPath, NULL);
    char err[512]; err[0] = 0;
    tinyasr_models *m = (mp && vp)
            ? tinyasr_load_file(mp, vp, err, sizeof err) : NULL;
    if (m) tinyasr_set_threads(m, 2);
    if (!m && errOut && (*env)->GetArrayLength(env, errOut) > 0) {
        (*env)->SetObjectArrayElement(env, errOut, 0,
                to_jstring(env, err[0] ? err : "model load fail"));
    }
    if (mp) (*env)->ReleaseStringUTFChars(env, modelPath, mp);
    if (vp) (*env)->ReleaseStringUTFChars(env, vadPath, vp);
    return (jlong) (intptr_t) m;
}

JNIEXPORT void JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeFreeModels(JNIEnv *env, jclass cls,
        jlong handle) {
    (void) env; (void) cls;
    if (handle) tinyasr_free((tinyasr_models *) (intptr_t) handle);
}

/* Session: ek bhasha (hi-Deva), context naam-bias ke liye. */
JNIEXPORT jlong JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeSessionNew(JNIEnv *env, jclass cls,
        jlong handle, jstring lang, jstring context) {
    (void) cls;
    if (!handle) return 0;
    const char *lg = (*env)->GetStringUTFChars(env, lang, NULL);
    char err[512]; err[0] = 0;
    tinyasr_session *s = tinyasr_session_new(
            (const tinyasr_models *) (intptr_t) handle,
            lg ? lg : "hi-Deva", NULL, 0, 0, err, sizeof err);
    if (lg) (*env)->ReleaseStringUTFChars(env, lang, lg);
    if (s && context) {
        const char *cx = (*env)->GetStringUTFChars(env, context, NULL);
        if (cx && cx[0])
            tinyasr_session_set_context(s, cx, NULL, NULL, 0);
        if (cx) (*env)->ReleaseStringUTFChars(env, context, cx);
    }
    return (jlong) (intptr_t) s;
}

/* Audio chunk (16kHz mono float) -> JSON events string. */
JNIEXPORT jstring JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativePush(JNIEnv *env, jclass cls,
        jlong session, jfloatArray pcm, jint n) {
    (void) cls;
    if (!session || !pcm || n <= 0) return to_jstring(env, "[]");
    jfloat *buf = (*env)->GetFloatArrayElements(env, pcm, NULL);
    if (!buf) return to_jstring(env, "[]");
    const char *json = tinyasr_session_push(
            (tinyasr_session *) (intptr_t) session, buf, (size_t) n);
    jstring out = to_jstring(env, json ? json : "[]");
    (*env)->ReleaseFloatArrayElements(env, pcm, buf, JNI_ABORT);
    return out;
}

JNIEXPORT jstring JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeFinish(JNIEnv *env, jclass cls,
        jlong session) {
    (void) cls;
    if (!session) return to_jstring(env, "[]");
    const char *json = tinyasr_session_finish(
            (tinyasr_session *) (intptr_t) session);
    return to_jstring(env, json ? json : "[]");
}

JNIEXPORT void JNICALL
Java_com_prabhu_heyshri_TinyAsrMic_nativeSessionFree(JNIEnv *env, jclass cls,
        jlong session) {
    (void) env; (void) cls;
    if (session) tinyasr_session_free((tinyasr_session *) (intptr_t) session);
}
