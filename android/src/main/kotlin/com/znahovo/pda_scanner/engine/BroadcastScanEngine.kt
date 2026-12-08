package com.znahovo.pda_scanner.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.znahovo.pda_scanner.core.BaseScanEngine
import com.znahovo.pda_scanner.core.BroadcastRegistry
import com.znahovo.pda_scanner.core.BroadcastTag
import com.znahovo.pda_scanner.core.ScannerBridge
import com.znahovo.pda_scanner.util.BarcodeDeduplicator
import com.znahovo.pda_scanner.util.readTaggedValue
import com.znahovo.pda_scanner.util.registerScannerReceiver
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * 通用广播引擎。
 *
 * 一次注册 [BroadcastRegistry] 中的全部广播行为，是插件唯一的自动识别实现。
 * 同一个 Intent 只向上派发一条条码，重复内容由 [BarcodeDeduplicator] 过滤。
 *
 * @param charset 解码 ByteArray 型 extra 时使用的字符集，默认 UTF-8
 */
open class BroadcastScanEngine(
    context: Context,
    bridge: ScannerBridge,
    private val filters: Map<String, List<BroadcastTag>> = BroadcastRegistry.actionToTags,
    override val engineId: String = "broadcast",
    private val charset: Charset = StandardCharsets.UTF_8
) : BaseScanEngine(context, bridge) {

    private var receiver: BroadcastReceiver? = null
    private val deduplicator = BarcodeDeduplicator()

    override fun start(): Boolean {
        if (receiver != null) {
            return true
        }
        return try {
            val intentFilter = IntentFilter()
            filters.keys.forEach { action -> intentFilter.addAction(action) }
            val scanReceiver = object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context?, intent: Intent?) {
                    handleIntent(intent)
                }
            }
            if (!context.registerScannerReceiver(scanReceiver, intentFilter)) {
                return false
            }
            receiver = scanReceiver
            bridge.logInfo(
                engineId,
                "已监听 " + filters.size + " 个广播行为，解码编码 " + charset.name()
            )
            true
        } catch (t: Throwable) {
            bridge.logError(engineId, "广播注册异常: " + t.message)
            false
        }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) {
            return
        }
        val tags = filters[intent.action] ?: return
        try {
            for (tag in tags) {
                val code = intent.readTaggedValue(tag, charset) ?: continue
                if (!deduplicator.shouldEmit(code)) {
                    continue
                }
                bridge.emitBarcode(code)
                break
            }
        } catch (t: Throwable) {
            // 任何厂商自定义 Parcelable 解析失败都不应让宿主 App 崩溃
            bridge.logError(engineId, "解析扫码广播失败: " + t.message)
        }
    }

    override fun stop() {
        val current = receiver
        receiver = null
        if (current == null) {
            return
        }
        try {
            context.unregisterReceiver(current)
            bridge.logInfo(engineId, "广播已注销")
        } catch (t: Throwable) {
            bridge.logError(engineId, "广播注销失败: " + t.message)
        }
    }
}
