package com.znahovo.pda_scanner.core

/** 广播 extras 中条码数据的内存类型。 */
enum class BroadcastDataType {
    STRING,
    BYTE_ARRAY;

    companion object {
        fun fromWire(value: String?): BroadcastDataType =
            if (value.equals("BYTE_ARRAY", ignoreCase = true)) BYTE_ARRAY else STRING
    }
}

/**
 * 广播数据标签实体。
 *
 * @param label extras 中的 key
 * @param dataType 该 key 期望的数据类型
 */
data class BroadcastTag(
    val label: String,
    val dataType: BroadcastDataType = BroadcastDataType.STRING
)

/**
 * 已适配机型的广播行为注册表。
 *
 * 未命中的设备会注册全部行为作为通用兜底，重复触发由 [com.znahovo.pda_scanner.util.BarcodeDeduplicator] 去重。
 */
object BroadcastRegistry {

    val actionToTags: Map<String, List<BroadcastTag>> = linkedMapOf(
        // 长城 / Chainway
        "com.scanner.broadcast" to listOf(BroadcastTag("data")),
        // 海康威视 / Hikvision
        "com.service.scanner.data" to listOf(BroadcastTag("ScanCode")),
        "android.intent.action.SCANNER_SERVICE" to listOf(
            BroadcastTag("barcode"),
            BroadcastTag("barcode_string"),
            BroadcastTag("data")
        ),
        "android.intent.ACTION_SCAN_OUTPUT" to listOf(
            BroadcastTag("barcode"),
            BroadcastTag("barcode_string"),
            BroadcastTag("data")
        ),
        // 远望谷 / Invengo
        "com.rfid.SCAN" to listOf(BroadcastTag("data", BroadcastDataType.BYTE_ARRAY)),
        // 东集 / Seuic
        "com.android.scanner.service_settings" to listOf(BroadcastTag("scannerdata")),
        "com.android.server.scannerservice.broadcast" to listOf(BroadcastTag("scannerdata")),
        "barcode_broadcast" to listOf(BroadcastTag("scannerdata")),
        // 优博讯 / Urovo
        "android.intent.ACTION_DECODE_DATA" to listOf(
            BroadcastTag("value"),
            BroadcastTag("barcode_string"),
            BroadcastTag("barcode"),
            BroadcastTag("scannerdata")
        ),
        "android.senraise.scan" to listOf(BroadcastTag("result")),
        // 商米 / SUNMI
        "com.sunmi.scanner.ACTION_DATA_CODE_RECEIVED" to listOf(BroadcastTag("data")),
        // Newland
        "nlscan.action.SCANNER_RESULT" to listOf(
            BroadcastTag("SCAN_BARCODE1"),
            BroadcastTag("android.intent.extra.SCAN_BROADCAST_DATA")
        ),
        // 盈达 / iData
        "android.intent.action.SCANRESULT" to listOf(BroadcastTag("value")),
        // MobyData
        "com.android.decodewedge.decode_action" to listOf(
            BroadcastTag("com.android.decode.intentwedge.barcode_string")
        ),
        // 巨历 / Joyree
        "android.intent.action.BARCODEDATA" to listOf(BroadcastTag("barcode_result")),
        // N60
        "scan.rcv.message" to listOf(
            BroadcastTag("barcodeData"),
            BroadcastTag("barocode", BroadcastDataType.BYTE_ARRAY)
        ),
        // ALPS
        "android.intent.action.RECEIVE_SCANDATA_BROADCAST" to listOf(
            BroadcastTag("SCAN_BARCODE1"),
            BroadcastTag("android.intent.extra.SCAN_BROADCAST_DATA")
        ),
        "com.barcode.sendBroadcast" to listOf(BroadcastTag("BARCODE")),
        // 新大陆 Shinow
        "com.android.server.scannerservice.shinow" to listOf(BroadcastTag("scannerdata")),
        // 西域 ehsy
        "com.ehsy.warehouse.action.BARCODE_DATA" to listOf(BroadcastTag("data")),
        // 霍尼韦尔 / Honeywell
        "com.honeywell.decode.intent.action.EDIT_DATA" to listOf(BroadcastTag("data")),
        "com.honeywell.scan.broadcast" to listOf(BroadcastTag("data")),
        // 凯立
        "com.android.receive_scan_action" to listOf(BroadcastTag("data")),
        // ZKC
        "com.zkc.scancode" to listOf(BroadcastTag("code")),
        // 蓝鸟 / Bluebird
        "kr.co.bluebird.android.bbapi.action.BARCODE_CALLBACK_DECODING_DATA" to listOf(
            BroadcastTag("EXTRA_BARCODE_DECODING_DATA", BroadcastDataType.BYTE_ARRAY)
        )
    )

    fun tagsFor(action: String?): List<BroadcastTag>? {
        val key = action ?: return null
        return actionToTags[key]
    }
}
