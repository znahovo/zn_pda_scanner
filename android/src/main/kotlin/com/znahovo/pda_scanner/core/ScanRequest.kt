package com.znahovo.pda_scanner.core

/** 初始化方式。 */
enum class ScanMode {
    /** 监听插件内置的全部厂商广播行为，未命中时会一直等待系统广播。 */
    AUTO,

    /** 只监听调用方指定的广播 action + label。 */
    CUSTOM;

    companion object {
        fun fromWire(value: String?): ScanMode =
            if (value.equals("custom", ignoreCase = true)) CUSTOM else AUTO
    }
}

/**
 * Dart 层传入的初始化参数。
 *
 * @param encoding 解码 [ByteArray] 型广播 extra 时使用的字符集名称，空值按 UTF-8 处理
 */
data class ScanRequest(
    val mode: ScanMode = ScanMode.AUTO,
    val action: String? = null,
    val label: String? = null,
    val dataType: BroadcastDataType = BroadcastDataType.STRING,
    val encoding: String? = null
)
