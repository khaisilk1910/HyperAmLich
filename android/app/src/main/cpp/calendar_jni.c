#include <jni.h>
#include <stdint.h>

// Stable C ABI exported by the Rust cdylib, built for each Android ABI.
extern char* hyper_day_json(int32_t year, int32_t month, int32_t day);
extern char* hyper_month_json(int32_t year, int32_t month);
extern char* hyper_convert_json(int32_t day, int32_t month, int32_t year, int32_t leap_mode);
extern char* hyper_range_json(int32_t year, int32_t month, int32_t day, int32_t count);
extern void hyper_free_string(char* value);

static jstring transfer(JNIEnv* env, char* value) {
    if (!value) return (*env)->NewStringUTF(env, "null");
    jstring result = (*env)->NewStringUTF(env, value);
    hyper_free_string(value);
    return result;
}
JNIEXPORT jstring JNICALL Java_com_hyperlicham_app_NativeCalendar_dayJson(JNIEnv* env, jclass cls, jint y, jint m, jint d) {
    (void)cls;return transfer(env,hyper_day_json(y,m,d));
}
JNIEXPORT jstring JNICALL Java_com_hyperlicham_app_NativeCalendar_monthJson(JNIEnv* env, jclass cls, jint y, jint m) {
    (void)cls;return transfer(env,hyper_month_json(y,m));
}
JNIEXPORT jstring JNICALL Java_com_hyperlicham_app_NativeCalendar_convertJson(JNIEnv* env, jclass cls, jint d, jint m, jint y, jint leap) {
    (void)cls;return transfer(env,hyper_convert_json(d,m,y,leap));
}
JNIEXPORT jstring JNICALL Java_com_hyperlicham_app_NativeCalendar_rangeJson(JNIEnv* env, jclass cls, jint y, jint m, jint d, jint count) {
    (void)cls;return transfer(env,hyper_range_json(y,m,d,count));
}

#include <stdlib.h>
#include <string.h>
extern char* hyper_normalize_state_json(const unsigned char* bytes, size_t len);
extern char* hyper_schedule_json(const unsigned char* bytes, size_t len,
                                  int32_t y, int32_t m, int32_t d, int32_t horizon);

// Pass Java strings through standard UTF-8 byte[] to preserve supplementary
// Unicode (including emojis); JNI NewStringUTF uses a different UTF-8 dialect.
static jbyteArray byte_result(JNIEnv* env, char* value) {
    if (!value) return NULL;
    size_t len = strlen(value);
    if (len > 1048576) { hyper_free_string(value); return NULL; }
    jbyteArray result = (*env)->NewByteArray(env, (jsize)len);
    if (result) (*env)->SetByteArrayRegion(env, result, 0, (jsize)len, (jbyte*)value);
    hyper_free_string(value);
    return result;
}

JNIEXPORT jbyteArray JNICALL Java_com_hyperlicham_app_NativeCalendar_normalizeStateNative(
    JNIEnv* env, jclass cls, jbyteArray json) {
    (void)cls;
    if (!json) return NULL;
    jsize len = (*env)->GetArrayLength(env,json);
    if (len > 262144) return NULL;
    jbyte* input = (*env)->GetByteArrayElements(env,json,NULL);
    if (!input) return NULL;
    char* output = hyper_normalize_state_json((const unsigned char*)input,(size_t)len);
    (*env)->ReleaseByteArrayElements(env,json,input,JNI_ABORT);
    return byte_result(env,output);
}
JNIEXPORT jbyteArray JNICALL Java_com_hyperlicham_app_NativeCalendar_scheduleNative(
    JNIEnv* env, jclass cls, jbyteArray json, jint y, jint m, jint d, jint horizon) {
    (void)cls;
    if (!json) return NULL;
    jsize len = (*env)->GetArrayLength(env,json);
    if (len > 262144) return NULL;
    jbyte* input = (*env)->GetByteArrayElements(env,json,NULL);
    if (!input) return NULL;
    char* output = hyper_schedule_json((const unsigned char*)input,(size_t)len,y,m,d,horizon);
    (*env)->ReleaseByteArrayElements(env,json,input,JNI_ABORT);
    return byte_result(env,output);
}
