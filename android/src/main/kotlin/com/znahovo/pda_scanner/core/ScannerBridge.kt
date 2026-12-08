package com.znahovo.pda_scanner.core

import android.os.Handler
import android.os.Looper
import android.util.Log
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel

/**
 * 插件与 Dart 层之间唯一的通信出口。
 *
 * 命令走 [methodChannel]，扫码结果与日志统一走 [EventChannel]，避免旧版
 * `###&&&***` 字符串拼接协议。
 */
class ScannerBridge(messenger: BinaryMessenger) : EventChannel.StreamHandler {

    companion object {
        const val METHOD_CHANNEL = "com.znahovo.pda_scanner/methods"
        const val EVENT_CHANNEL = "com.znahovo.pda_scanner/events"
        const val EVENT_BARCODE = "barcode"
        const val EVENT_LOG = "log"
        private const val LOG_TAG = "PDA_SCANNER"
    }

    val methodChannel: MethodChannel = MethodChannel(messenger, METHOD_CHANNEL)

    private val eventChannel = EventChannel(messenger, EVENT_CHANNEL)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var sink: EventChannel.EventSink? = null

    init {
        eventChannel.setStreamHandler(this)
    }

    override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
        sink = events
    }

    override fun onCancel(arguments: Any?) {
        sink = null
    }

    /** 向 Dart 层推送一条条码。 */
    fun emitBarcode(barcode: String) {
        emit(mapOf<String, Any?>("type" to EVENT_BARCODE, "data" to barcode))
    }

    /** 记录并推送一条 info 日志。 */
    fun logInfo(source: String, message: String) {
        Log.i("$LOG_TAG#$source", message)
        emitLog("info", source, message)
    }

    /** 记录并推送一条 error 日志。 */
    fun logError(source: String, message: String) {
        Log.e("$LOG_TAG#$source", message)
        emitLog("error", source, message)
    }

    private fun emitLog(level: String, source: String, message: String) {
        emit(
            mapOf<String, Any?>(
                "type" to EVENT_LOG,
                "level" to level,
                "source" to source,
                "message" to message,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    private fun emit(payload: Map<String, Any?>) {
        val current = sink ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            sendSafely(current, payload)
        } else {
            mainHandler.post { sendSafely(current, payload) }
        }
    }

    private fun sendSafely(target: EventChannel.EventSink, payload: Map<String, Any?>) {
        try {
            target.success(payload)
        } catch (t: Throwable) {
            Log.w(LOG_TAG, "事件发送失败: " + t.message)
        }
    }

    /** 释放通道资源，必须在引擎卸载时调用。 */
    fun dispose() {
        sink = null
        mainHandler.removeCallbacksAndMessages(null)
        eventChannel.setStreamHandler(null)
        methodChannel.setMethodCallHandler(null)
    }
}
