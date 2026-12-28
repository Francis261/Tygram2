//go:build android

package main

/*
#cgo LDFLAGS: -llog
#include <jni.h>
#include <stdlib.h>

static jstring toJString(JNIEnv *env, const char *s) {
	if (!env || !s) return NULL;
	return (*env)->NewStringUTF(env, s);
}

static const char *fromJString(JNIEnv *env, jstring s) {
	if (!env || !s) return NULL;
	return (*env)->GetStringUTFChars(env, s, NULL);
}

static void releaseJString(JNIEnv *env, jstring s, const char *c) {
	if (!env || !s || !c) return;
	(*env)->ReleaseStringUTFChars(env, s, c);
}

static jobject createGlobalRef(JNIEnv *env, jobject obj) {
	if (!env || !obj) return NULL;
	return (*env)->NewGlobalRef(env, obj);
}

static void deleteGlobalRef(JNIEnv *env, jobject obj) {
	if (!env || !obj) return;
	(*env)->DeleteGlobalRef(env, obj);
}

static int isRefSet(jobject obj) {
	return obj != NULL;
}

static void callEventSink(JavaVM *vm, jobject callbackObj, const char *jsonStr) {
	if (!vm || !callbackObj || !jsonStr) return;
	JNIEnv *env = NULL;
	int attached = 0;
	if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_6) != JNI_OK) {
		if ((*vm)->AttachCurrentThread(vm, &env, NULL) != JNI_OK) return;
		attached = 1;
	}
	jclass cls = (*env)->GetObjectClass(env, callbackObj);
	jmethodID mid = (*env)->GetMethodID(env, cls, "onEngineEvent", "(Ljava/lang/String;)V");
	if (mid) {
		jstring msg = (*env)->NewStringUTF(env, jsonStr);
		(*env)->CallVoidMethod(env, callbackObj, mid, msg);
		(*env)->DeleteLocalRef(env, msg);
	}
	(*env)->DeleteLocalRef(env, cls);
	if (attached) {
		(*vm)->DetachCurrentThread(vm);
	}
}
*/
import "C"
import (
	"encoding/json"
	"errors"
	"sync"
	"unsafe"

	"github.com/tygram/telegram-engine/engine"
)

var (
	bridgeMu    sync.Mutex
	jvm         *C.JavaVM
	callbackRef C.jobject
	inst        *engine.Engine
)

//export JNI_OnLoad
func JNI_OnLoad(vm *C.JavaVM, _ unsafe.Pointer) C.jint {
	bridgeMu.Lock()
	jvm = vm
	bridgeMu.Unlock()
	return C.JNI_VERSION_1_6
}

func makeResultJString(env *C.JNIEnv, ok bool, data any, err error) C.jstring {
	r := engine.EngineResult{OK: ok, Data: data}
	if err != nil {
		r.Error = err.Error()
	}
	b, _ := json.Marshal(r)
	cs := C.CString(string(b))
	defer C.free(unsafe.Pointer(cs))
	return C.toJString(env, cs)
}

func emitToKotlin(eventJSON string) {
	bridgeMu.Lock()
	vm, ref := jvm, callbackRef
	bridgeMu.Unlock()
	if vm == nil || C.isRefSet(ref) == 0 {
		return
	}
	cs := C.CString(eventJSON)
	defer C.free(unsafe.Pointer(cs))
	C.callEventSink(vm, ref, cs)
}

//export Java_com_example_engine_GotdNativeBridge_nativeGetVersion
func Java_com_example_engine_GotdNativeBridge_nativeGetVersion(env *C.JNIEnv, _ C.jobject) C.jstring {
	cs := C.CString("gotd/td v0.180.0 (Tygram MTProto 2.0)")
	defer C.free(unsafe.Pointer(cs))
	return C.toJString(env, cs)
}

//export Java_com_example_engine_GotdNativeBridge_nativeInitialize
func Java_com_example_engine_GotdNativeBridge_nativeInitialize(
	env *C.JNIEnv,
	_ C.jobject,
	configJSON C.jstring,
	callback C.jobject,
) C.jstring {
	cCfg := C.fromJString(env, configJSON)
	if cCfg == nil {
		return makeResultJString(env, false, nil, errors.New("config JSON is null"))
	}
	goCfgStr := C.GoString(cCfg)
	C.releaseJString(env, configJSON, cCfg)

	var cfg engine.Config
	if err := json.Unmarshal([]byte(goCfgStr), &cfg); err != nil {
		return makeResultJString(env, false, nil, err)
	}

	bridgeMu.Lock()
	if C.isRefSet(callbackRef) != 0 {
		C.deleteGlobalRef(env, callbackRef)
	}
	callbackRef = C.createGlobalRef(env, callback)
	if inst != nil {
		inst.Close()
	}
	inst = engine.NewEngine(emitToKotlin)
	current := inst
	bridgeMu.Unlock()

	if err := current.Initialize(cfg); err != nil {
		return makeResultJString(env, false, nil, err)
	}
	return makeResultJString(env, true, map[string]string{"status": "initialized"}, nil)
}

func main() {}
