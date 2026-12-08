package com.znahovo.pda_scanner.core

import android.content.Context

/**
 * 扫码引擎统一抽象。
 *
 * 每个引擎只负责“如何拿到条码”，拿到的内容统一交回 [ScannerBridge] 派发。
 */
interface ScanEngine {

    /** 引擎标识，会回传给 Dart 层，例如 `broadcast`、`zebra`。 */
    val engineId: String

    /** 启动引擎，返回 false 表示启动失败，调用方应回退通用广播。 */
    fun start(): Boolean

    /** 停止引擎并释放资源，必须可重复调用。 */
    fun stop()
}

/** 引擎基类，统一持有 Context 与通信桥。 */
abstract class BaseScanEngine(
    protected val context: Context,
    protected val bridge: ScannerBridge
) : ScanEngine
