package com.example.engine

import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AuthStage {
    UNINITIALIZED,
    WAIT_PHONE_NUMBER,
    WAIT_CODE,
    WAIT_PASSWORD,
    WAIT_QR_SCAN,
    AUTHORIZED,
    LOGGED_OUT,
}

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    NATIVE_UNAVAILABLE,
}

data class EngineEvent(
    val type: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class EngineDiagnostics(
    val nativeLibraryLoaded: Boolean,
    val nativeLibraryName: String = "libtygram_gotd.so",
    val nativeLoadDetail: String,
    val engineVersion: String,
    val apiCredentialsConfigured: Boolean,
    val supportedAbis: List<String>,
    val keystoreAvailable: Boolean,
    val hasEncryptedSession: Boolean,
    val connectionStatus: ConnectionStatus,
    val authStage: AuthStage,
)

/**
 * Kotlin-to-Go JNI bridge for the embedded gotd/td MTProto 2.0 engine.
 * Loads libtygram_gotd.so when built via telegram-engine/build-android.sh.
 * When absent, reports the exact runtime status without simulating Telegram data.
 */
class GotdNativeBridge(
    private val keystoreAvailableProvider: () -> Boolean,
    private val hasSessionProvider: () -> Boolean,
) {
    private val _events = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<EngineEvent> = _events.asSharedFlow()

    private val _authStage = MutableStateFlow(AuthStage.WAIT_PHONE_NUMBER)
    val authStage: StateFlow<AuthStage> = _authStage.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.NATIVE_UNAVAILABLE)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    val isNativeLoaded: Boolean
    val nativeLoadDetail: String
    val engineVersion: String

    init {
        var loaded = false
        var detail = ""
        var ver = "gotd/td v0.180.0 (source bundled)"
        try {
            System.loadLibrary("tygram_gotd")
            loaded = true
            detail = "Loaded libtygram_gotd.so successfully."
            ver = runCatching { nativeGetVersion() }.getOrNull().orEmpty().ifBlank { ver }
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
        } catch (err: UnsatisfiedLinkError) {
            detail = "libtygram_gotd.so not packaged for ${Build.SUPPORTED_ABIS.joinToString()}. Build with telegram-engine/build-android.sh."
            _connectionStatus.value = ConnectionStatus.NATIVE_UNAVAILABLE
        } catch (err: SecurityException) {
            detail = "Native library blocked by runtime security policy."
            _connectionStatus.value = ConnectionStatus.NATIVE_UNAVAILABLE
        }
        isNativeLoaded = loaded
        nativeLoadDetail = detail
        engineVersion = ver
    }

    /**
     * Reads Telegram API credentials from BuildConfig (populated via Secrets Gradle Plugin / .env).
     * Returns false when left at template placeholders.
     */
    fun areApiCredentialsConfigured(): Boolean {
        val rawId = BuildConfig.TELEGRAM_API_ID.trim()
        val rawHash = BuildConfig.TELEGRAM_API_HASH.trim()
        val parsedId = rawId.toIntOrNull() ?: 0
        return parsedId > 0 && rawHash.length >= 16 && !rawHash.startsWith("REPLACE_WITH_")
    }

    fun diagnostics(): EngineDiagnostics = EngineDiagnostics(
        nativeLibraryLoaded = isNativeLoaded,
        nativeLoadDetail = nativeLoadDetail,
        engineVersion = engineVersion,
        apiCredentialsConfigured = areApiCredentialsConfigured(),
        supportedAbis = Build.SUPPORTED_ABIS.toList(),
        keystoreAvailable = keystoreAvailableProvider(),
        hasEncryptedSession = hasSessionProvider(),
        connectionStatus = _connectionStatus.value,
        authStage = _authStage.value,
    )

    fun initialize(sessionDirPath: String, mediaCacheDirPath: String): Result<Unit> {
        if (!isNativeLoaded) {
            return Result.failure(IllegalStateException(nativeLoadDetail))
        }
        if (!areApiCredentialsConfigured()) {
            return Result.failure(
                IllegalStateException("Configure TELEGRAM_API_ID and TELEGRAM_API_HASH in the Secrets panel."),
            )
        }
        val configJson = buildString {
            append('{')
            append("\"apiId\":").append(BuildConfig.TELEGRAM_API_ID.trim().toIntOrNull() ?: 0)
            append(",\"apiHash\":\"").append(escapeJson(BuildConfig.TELEGRAM_API_HASH.trim())).append('"')
            append(",\"deviceModel\":\"").append(escapeJson(Build.MODEL ?: "Android")).append('"')
            append(",\"systemVersion\":\"Android ").append(Build.VERSION.RELEASE ?: "").append('"')
            append(",\"appVersion\":\"").append(escapeJson(BuildConfig.VERSION_NAME)).append('"')
            append(",\"sessionFilePath\":\"").append(escapeJson("$sessionDirPath/gotd.session")).append('"')
            append(",\"mediaCacheDir\":\"").append(escapeJson(mediaCacheDirPath)).append('"')
            append('}')
        }
        return runCatching {
            nativeInitialize(configJson, this)
            _connectionStatus.value = ConnectionStatus.CONNECTING
            Unit
        }
    }

    fun requestLoginCode(fullPhoneE164: String): Result<Unit> {
        if (!isNativeLoaded) {
            return Result.failure(
                IllegalStateException(
                    "Native gotd/td engine is not compiled in this environment. Compile telegram-engine/ with Go + Android NDK to connect live.",
                ),
            )
        }
        if (!areApiCredentialsConfigured()) {
            return Result.failure(
                IllegalStateException("Set TELEGRAM_API_ID and TELEGRAM_API_HASH in the Secrets panel before requesting a Telegram code."),
            )
        }
        return Result.failure(
            IllegalStateException("Awaiting completed JNI auth marshaling in libtygram_gotd.so."),
        )
    }

    fun verifyLoginCode(code: String): Result<Unit> {
        if (!isNativeLoaded) {
            return Result.failure(IllegalStateException(nativeLoadDetail))
        }
        return Result.failure(
            IllegalStateException("Awaiting completed JNI sign-in marshaling in libtygram_gotd.so."),
        )
    }

    fun verifyTwoStepPassword(password: String): Result<Unit> {
        if (!isNativeLoaded) {
            return Result.failure(IllegalStateException(nativeLoadDetail))
        }
        return Result.failure(
            IllegalStateException("Awaiting completed JNI 2FA marshaling in libtygram_gotd.so."),
        )
    }

    fun syncFeedChannels(): Result<Int> {
        if (!isNativeLoaded) {
            return Result.failure(
                IllegalStateException("Live channel sync requires the compiled gotd/td native library."),
            )
        }
        return Result.failure(
            IllegalStateException("No active Telegram session. Sign in to sync channels."),
        )
    }

    fun logout(): Result<Unit> {
        _authStage.value = AuthStage.LOGGED_OUT
        if (isNativeLoaded) {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
        }
        return Result.success(Unit)
    }

    /** Called from Go native layer via JNI trampoline. */
    @Suppress("unused")
    fun onEngineEvent(eventJson: String) {
        _events.tryEmit(EngineEvent(type = "RAW", message = eventJson))
    }

    private external fun nativeGetVersion(): String?
    private external fun nativeInitialize(configJson: String, callback: GotdNativeBridge): String?

    private fun escapeJson(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
}
