package com.znahovo.pda_scanner.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import android.util.Log

private const val TAG = "PDA_SCANNER#receiver"

/**
 * 统一注册扫码广播。
 *
 * Android 13 起必须显式声明 [Context.RECEIVER_EXPORTED]，低版本走默认重载，
 * 两者都失败时返回 false，由调用方回退。
 */
@Suppress("UnspecifiedRegisterReceiverFlag")
fun Context.registerScannerReceiver(
    receiver: BroadcastReceiver,
    filter: IntentFilter
): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            return true
        } catch (t: Throwable) {
            Log.w(TAG, "RECEIVER_EXPORTED 注册失败，尝试默认注册: " + t.message)
        }
    }
    return try {
        registerReceiver(receiver, filter)
        true
    } catch (t: Throwable) {
        Log.e(TAG, "广播注册失败: " + t.message)
        false
    }
}
