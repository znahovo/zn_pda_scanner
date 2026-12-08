package com.znahovo.pda_scanner.util

import android.os.SystemClock

/**
 * 条码去重器。
 *
 * 通用广播会同时注册几十个 action，同一台设备可能被多次命中；
 * 部分厂商（如思必拓）还会同时回调 String 与 ByteArray。
 * 在 [windowMs] 内重复出现的相同条码只向上派发一次。
 */
class BarcodeDeduplicator(private val windowMs: Long = 200L) {

    private val lock = Any()
    private var lastCode: String? = null
    private var lastAt: Long = 0L

    fun shouldEmit(code: String): Boolean = synchronized(lock) {
        val now = SystemClock.elapsedRealtime()
        if (code == lastCode && now - lastAt <= windowMs) {
            false
        } else {
            lastCode = code
            lastAt = now
            true
        }
    }
}
