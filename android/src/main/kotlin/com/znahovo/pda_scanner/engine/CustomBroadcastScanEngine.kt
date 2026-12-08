package com.znahovo.pda_scanner.engine

import android.content.Context
import com.znahovo.pda_scanner.core.BroadcastTag
import com.znahovo.pda_scanner.core.ScannerBridge
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * 自定义广播引擎。
 *
 * 仅监听调用方指定的一组 action + label，适用于插件未内置广播行为的机型。
 */
class CustomBroadcastScanEngine(
    context: Context,
    bridge: ScannerBridge,
    action: String,
    tag: BroadcastTag,
    charset: Charset = StandardCharsets.UTF_8
) : BroadcastScanEngine(
    context = context,
    bridge = bridge,
    filters = mapOf(action to listOf(tag)),
    engineId = "custom",
    charset = charset
) {
    init {
        bridge.logInfo(
            "custom",
            "监听 " + action + " / " + tag.label + "，解码编码 " + charset.name()
        )
    }
}
