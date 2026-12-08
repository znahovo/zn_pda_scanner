package com.znahovo.pda_scanner.util

import android.os.Build

/**
 * 设备基础信息。
 *
 * 插件只依赖系统广播、不内置任何厂商 SDK，因此「支持」只代表运行在 Android 上；
 * 设备能否真正扫出码，取决于它是否发出 [com.znahovo.pda_scanner.core.BroadcastRegistry] 中内置行为之一，
 * 或调用方通过 [com.znahovo.pda_scanner.core.ScanMode.CUSTOM] 指定的自定义广播。
 */
object DeviceProfiles {

    val brand: String get() = Build.BRAND.orEmpty()
    val model: String get() = Build.MODEL.orEmpty()
    val manufacturer: String get() = Build.MANUFACTURER.orEmpty()
    val sdkInt: Int get() = Build.VERSION.SDK_INT
    val androidRelease: String get() = Build.VERSION.RELEASE.orEmpty()

    /** 当前平台是否被插件支持：恒为 true，扫描能力由设备广播决定。 */
    fun isSupported(): Boolean = true
}
