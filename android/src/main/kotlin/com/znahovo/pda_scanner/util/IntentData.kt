package com.znahovo.pda_scanner.util

import android.content.Intent
import com.znahovo.pda_scanner.core.BroadcastTag
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * 按「实际类型」读取广播 extras 中的文本，而不是按「期望类型」强转。
 *
 * 厂商固件经常把同一个 key 时而发 String、时而发 ByteArray，直接调用
 * getStringExtra / getByteArrayExtra 会抛 ClassCastException；异常发生在
 * BroadcastReceiver.onReceive 中会直接崩溃整个宿主 App。
 *
 * @param charset 解码 ByteArray 时使用的字符集
 * @return 去除首尾空白后的文本，取不到或为空时返回 null
 */
fun Intent.readExtraText(label: String, charset: Charset = StandardCharsets.UTF_8): String? {
    val extras = try {
        this.extras
    } catch (t: Throwable) {
        // BadParcelableException 等：厂商塞入了无法反序列化的自定义类型
        return null
    } ?: return null
    val raw = try {
        if (!extras.containsKey(label)) return null
        extras.get(label)
    } catch (t: Throwable) {
        return null
    } ?: return null
    val text = when (raw) {
        is String -> raw
        is ByteArray -> if (raw.isEmpty()) "" else String(raw, charset)
        is CharSequence -> raw.toString()
        else -> raw.toString()
    }
    return text.trim().ifEmpty { null }
}

/**
 * 读取某个广播标签对应的条码内容。
 *
 * 注意：[BroadcastTag.dataType] 仅作为「厂商可能发送的类型」提示保留，
 * 实际取值一律按运行时类型判断，避免回归到强转崩溃。
 */
fun Intent.readTaggedValue(tag: BroadcastTag, charset: Charset = StandardCharsets.UTF_8): String? =
    readExtraText(tag.label, charset)
