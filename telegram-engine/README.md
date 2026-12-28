# Tygram Go MTProto Engine (`gotd/td`)

This module implements Tygram's local MTProto 2.0 engine powered by [`github.com/gotd/td`](https://github.com/gotd/td) (`v0.180.0`).
No TDLib, no Bot API, and no custom VPS/backend server are used.

## Layout

- `engine/types.go` — structured DTOs and event contracts exchanged with Kotlin
- `engine/engine.go` — `gotd/td` client lifecycle, auth flow, update dispatcher
- `engine/session/store.go` — atomic `0600` session file storage
- `engine/feed/feed.go` — broadcast-channel-only chronological feed loader (excludes private chats & ordinary groups)
- `cmd/jni/main.go` — `-buildmode=c-shared` JNI bridge targeting `com.example.engine.GotdNativeBridge`

## Build for Android

Requires Go 1.23+ and Android NDK r26+ (not pre-installed in the AI Studio cloud container).

```bash
cd telegram-engine
go mod tidy
export ANDROID_NDK_HOME=/path/to/android-ndk
./build-android.sh
```

This outputs `libtygram_gotd.so` into `app/src/main/jniLibs/{arm64-v8a,armeabi-v7a,x86_64}/`.
Once present, `GotdNativeBridge` loads the native library automatically at runtime.

> Note: Before production builds, complete the `jstring` marshaling helpers inside `cmd/jni/main.go` with `go build` verification against your target NDK headers.
