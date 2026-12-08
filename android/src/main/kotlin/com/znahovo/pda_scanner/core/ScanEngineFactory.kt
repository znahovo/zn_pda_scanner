package com.znahovo.pda_scanner.core

import android.content.Context
import com.znahovo.pda_scanner.engine.BroadcastScanEngine
import com.znahovo.pda_scanner.engine.CustomBroadcastScanEngine
import com.znahovo.pda_scanner.util.CharsetResolver

/**
 * 根据请求参数选择扫码引擎。
 *
 * 插件只依赖系统广播，不内置任何厂商 SDK：
 * - [ScanMode.AUTO] 监听 [BroadcastRegistry] 中内置的全部厂商广播行为；
 * - [ScanMode.CUSTOM] 只监听调用方给定的 action + label。
 */
object ScanEngineFactory {

    fun create(request: ScanRequest, context: Context, bridge: ScannerBridge): ScanEngine {
        val charset = CharsetResolver.resolve(request.encoding, bridge)

        if (request.mode == ScanMode.CUSTOM) {
            val action = request.action
            val label = request.label
            if (!action.isNullOrBlank() && !label.isNullOrBlank()) {
                return CustomBroadcastScanEngine(
                    context = context,
                    bridge = bridge,
                    action = action,
                    tag = BroadcastTag(label, request.dataType),
                    charset = charset
                )
            }
            bridge.logError("FACTORY", "custom 模式缺少 action 或 label，已回退自动识别")
        }

        return BroadcastScanEngine(
            context = context,
            bridge = bridge,
            charset = charset
        )
    }
}
