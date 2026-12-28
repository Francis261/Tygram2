# Tygram — Build Status

## Environment Inspection

- **Java**: OpenJDK 21.0.13.1
- **Android SDK**: `/opt/android/sdk` (`platforms`, `build-tools`, `platform-tools`, `cmdline-tools`)
- **Go compiler**: Not installed in this cloud build container
- **gomobile**: Not installed in this cloud build container
- **Android NDK / CMake**: Not installed in this cloud build container

Because Go and the Android NDK are unavailable inside this container, `libtygram_gotd.so` could **not** be cross-compiled here, and no live Telegram MTProto connection or end-to-end Telegram account test has been executed.

## Completed Modules

- **App Identity & Resources**: Named `Tygram`, unique `applicationId = "com.aistudio.tygram.kxvqtz"`, custom adaptive launcher icon (`#0A0E14` + generated Tygram mark), bundled local Google Fonts (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`).
- **Go `gotd/td` Engine Source (`telegram-engine/`)**:
  - `go.mod` targeting `github.com/gotd/td v0.180.0`
  - `engine/types.go` DTOs and event contracts
  - `engine/session/store.go` atomic `0600` session storage
  - `engine/feed/feed.go` broadcast-channel-only chronological feed loader (excludes private chats and ordinary groups)
  - `engine/engine.go` client lifecycle, auth methods, and update dispatcher
  - `cmd/jni/main.go` `-buildmode=c-shared` JNI bridge scaffold
  - `build-android.sh` reproducible NDK cross-compile script for `arm64-v8a`, `armeabi-v7a`, `x86_64`
- **Local Persistence & Security**:
  - Room database (`TygramDatabase`) with 10 indexed entities and reactive `Flow` DAOs; composite key `(channelId, messageId)` prevents duplicate feed posts
  - DataStore (`TygramPreferences`) for theme mode (Dark/Light/System), accent presets, feed sort order, recent searches, and notification toggles
  - Android Keystore (`SessionKeystoreVault`) AES-256-GCM encryption for serialized MTProto sessions in `noBackupFilesDir`
- **Android UI (Jetpack Compose + Material 3)**:
  - Pure-black OLED minimalist design with hairline dividers and subtle typography
  - Adaptive navigation (`NavigationBar` on phones, `NavigationRail` on >=600dp tablets/foldables)
  - 5 primary destinations: Feed, Search, Chats, Notifications, Profile
  - Secondary destinations: Auth (Phone + country picker, Verification code, 2FA, QR tab), Bookmarks, Engine Diagnostics, Channel Detail, Conversation, pinch-to-zoom Media Viewer
  - Zero fake posts, zero simulated chats, zero mock Telegram auth

## Tested / Verified

- Android Gradle compilation verified via `compile_applet` (see turn output).
- Not yet tested: Go cross-compilation, JNI runtime calls, live Telegram MTProto auth, channel post sync, messaging, media upload/download, physical-device profiling.

## Remaining Tasks (Requires Go 1.23+ & Android NDK r26+)

1. Complete JNI `jstring` marshaling and full messaging/search/media/updates handlers in `telegram-engine/cmd/jni/main.go`.
2. Run `cd telegram-engine && go mod tidy && ANDROID_NDK_HOME=... ./build-android.sh` to generate `libtygram_gotd.so` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
3. Configure `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` (from `https://my.telegram.org/apps`) in the AI Studio Secrets panel (`.env`).
4. Run end-to-end Telegram test-account verification for auth, channel-only feed sync, messaging, and media transfers.
5. Add push notification integration and optional background sync refinement.

## Build Instructions

```bash
# 1. Cross-compile gotd/td engine (on a machine with Go 1.23+ and Android NDK r26+)
cd telegram-engine
go mod tidy
export ANDROID_NDK_HOME=/path/to/android-ndk
./build-android.sh

# 2. Configure Telegram API credentials in AI Studio Secrets (.env)
#    TELEGRAM_API_ID=<your_id>
#    TELEGRAM_API_HASH=<your_hash>

# 3. Build Android APK
./gradlew :app:assembleDebug
```
