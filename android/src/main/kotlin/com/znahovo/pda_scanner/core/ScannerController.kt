package com.znahovo.pda_scanner.core

import android.content.Context
import com.znahovo.pda_scanner.engine.BroadcastScanEngine
import com.znahovo.pda_scanner.util.CharsetResolver

/**
 * 扫码引擎的生命周期控制器。
 *
 * 负责：创建引擎、启动失败时回退通用广播、Activity 重建后自动恢复。
 */
class ScannerController(
    private val appContext: Context,
    private val bridge: ScannerBridge
) {

    private var engine: ScanEngine? = null
    private var hostContext: Context? = null
    private var lastRequest: ScanRequest? = null
    private var charsetName: String = DEFAULT_ENCODING

    /** 当前实际运行的引擎标识。 */
    val engineId: String?
        get() = engine?.engineId

    /** 当前生效的解码编码名，例如 UTF-8 / GBK。 */
    val encoding: String
        get() = charsetName

    /** Activity 附着 / 脱离时更新宿主 Context。 */
    fun updateHostContext(context: Context?) {
        hostContext = context
    }

    private fun activeContext(): Context = hostContext ?: appContext

    /**
     * 初始化扫码引擎。
     *
     * @return 实际启动的引擎标识，启动失败返回 null
     */
    @Synchronized
    fun initialize(request: ScanRequest): String? {
        lastRequest = request
        charsetName = CharsetResolver.resolve(request.encoding, bridge).name()
        stopInternal()

        var candidate = ScanEngineFactory.create(request, activeContext(), bridge)
        if (!candidate.start()) {
            bridge.logError("CONTROLLER", candidate.engineId + " 引擎启动失败，回退通用广播")
            candidate = BroadcastScanEngine(activeContext(), bridge)
            if (!candidate.start()) {
                bridge.logError("CONTROLLER", "通用广播引擎启动失败")
                return null
            }
        }

        engine = candidate
        bridge.logInfo("CONTROLLER", "扫码引擎已启动: " + candidate.engineId + "，解码编码 " + charsetName)
        return candidate.engineId
    }

    /** 主动关闭，会清除初始化参数，Dart 层需重新 initialize。 */
    @Synchronized
    fun close() {
        lastRequest = null
        charsetName = DEFAULT_ENCODING
        stopInternal()
    }

    /** 仅停止引擎但保留初始化参数，用于 Activity 重建。 */
    @Synchronized
    fun stop() {
        stopInternal()
    }

    /** Activity 重新附着后恢复扫码能力。 */
    @Synchronized
    fun restartIfNeeded() {
        val request = lastRequest ?: return
        if (engine == null) {
            initialize(request)
        }
    }

    private fun stopInternal() {
        val current = engine ?: return
        engine = null
        try {
            current.stop()
        } catch (t: Throwable) {
            bridge.logError("CONTROLLER", "停止引擎失败: " + t.message)
        }
    }

    private companion object {
        const val DEFAULT_ENCODING = "UTF-8"
    }
}
