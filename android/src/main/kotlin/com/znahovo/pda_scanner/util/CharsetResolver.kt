package com.znahovo.pda_scanner.util

import com.znahovo.pda_scanner.core.ScannerBridge
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * 把 Dart 层传入的编码名解析成 [Charset]。
 *
 * 名称为空按 UTF-8 处理；名称非法时记录一条错误日志后回退 UTF-8，
 * 绝不因为一个字符串参数让扫码功能不可用。
 */
object CharsetResolver {

    private val aliases: Map<String, String> = mapOf(
        "utf8" to "UTF-8",
        "utf-8" to "UTF-8",
        "gbk" to "GBK",
        "gb2312" to "GB2312",
        "gb18030" to "GB18030",
        "big5" to "Big5",
        "iso-8859-1" to "ISO-8859-1",
        "latin1" to "ISO-8859-1",
        "ascii" to "US-ASCII",
        "shift_jis" to "Shift_JIS",
        "shift-jis" to "Shift_JIS"
    )

    fun resolve(name: String?, bridge: ScannerBridge? = null): Charset {
        val raw = name?.trim().orEmpty()
        if (raw.isEmpty()) {
            return StandardCharsets.UTF_8
        }
        val target = aliases[raw.lowercase()] ?: raw
        return try {
            Charset.forName(target)
        } catch (t: Throwable) {
            bridge?.logError("CHARSET", "不支持的编码 " + raw + "，已回退 UTF-8")
            StandardCharsets.UTF_8
        }
    }
}
