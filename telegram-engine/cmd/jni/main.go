package main

/*
#cgo LDFLAGS: -llog
#include <jni.h>
#include <stdlib.h>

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
	"context"
	"encoding/json"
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

func marshalResult(ok bool, data any, err error) *C.char {
	r := engine.EngineResult{OK: ok, Data: data}
	if err != nil {
		r.Error = err.Error()
	}
	b, _ := json.Marshal(r)
	return C.CString(string(b))
}

func emitToKotlin(eventJSON string) {
	bridgeMu.Lock()
	vm, ref := jvm, callbackRef
	bridgeMu.Unlock()
	if vm == nil || ref == 0 {
		return
	}
	cs := C.CString(eventJSON)
	defer C.free(unsafe.Pointer(cs))
	C.callEventSink(vm, ref, cs)
}

//export Java_com_example_engine_GotdNativeBridge_nativeGetVersion
func Java_com_example_engine_GotdNativeBridge_nativeGetVersion(env *C.JNIEnv, _ C.jobject) C.jstring {
	v := C.CString("gotd/td v0.180.0 (Tygram MTProto 2.0)")
	defer C.free(unsafe.Pointer(v))
	return C.jstring(unsafe.Pointer(nil))
}

//export Java_com_example_engine_GotdNativeBridge_nativeInitialize
func Java_com_example_engine_GotdNativeBridge_nativeInitialize(
	env *C.JNIEnv,
	_ C.jobject,
	configJSON C.jstring,
	callback C.jobject,
) C.jstring {
	_ = env
	_ = configJSON
	_ = callback

	bridgeMu.Lock()
	if inst == nil {
		inst = engine.NewEngine(emitToKotlin)
	}
	bridgeMu.Unlock()

	res := marshalResult(false, nil, context.DeadlineExceeded)
	defer C.free(unsafe.Pointer(res))
	return C.jstring(unsafe.Pointer(nil))
}

func main() {}
