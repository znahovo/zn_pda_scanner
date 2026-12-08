package com.znahovo.pda_scanner

import android.app.Activity
import android.content.Intent
import com.znahovo.pda_scanner.core.BroadcastDataType
import com.znahovo.pda_scanner.core.ScanMode
import com.znahovo.pda_scanner.core.ScanRequest
import com.znahovo.pda_scanner.core.ScannerBridge
import com.znahovo.pda_scanner.core.ScannerController
import com.znahovo.pda_scanner.util.DeviceProfiles
import com.znahovo.pda_scanner.util.ToneFeedback
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

/**
 * zn_pda_scanner 的 Android 入口。
 *
 * 只做三件事：绑定通道、转发命令给 [ScannerController]、维护 Activity 生命周期。
 */
class ZnPdaScannerPlugin : FlutterPlugin, ActivityAware, MethodChannel.MethodCallHandler {

    private var bridge: ScannerBridge? = null
    private var controller: ScannerController? = null
    private var activity: Activity? = null
    private val toneFeedback = ToneFeedback()

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        val scannerBridge = ScannerBridge(binding.binaryMessenger)
        bridge = scannerBridge
        controller = ScannerController(binding.applicationContext, scannerBridge)
        scannerBridge.methodChannel.setMethodCallHandler(this)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        controller?.close()
        controller = null
        bridge?.dispose()
        bridge = null
        toneFeedback.release()
    }

    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activity = binding.activity
        controller?.updateHostContext(binding.activity)
        // 屏幕旋转等场景会先 detach 再 attach，这里恢复扫码能力。
        controller?.restartIfNeeded()
    }

    override fun onDetachedFromActivity() {
        controller?.stop()
        controller?.updateHostContext(null)
        activity = null
    }

    override fun onDetachedFromActivityForConfigChanges() {
        onDetachedFromActivity()
    }

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
        onAttachedToActivity(binding)
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        val scannerController = controller
        val scannerBridge = bridge
        if (scannerController == null || scannerBridge == null) {
            result.error("engine_detached", "插件尚未附着到 Flutter 引擎", null)
            return
        }

        when (call.method) {
            "initialize" -> handleInitialize(call, result, scannerController, scannerBridge)
            "close" -> {
                scannerController.close()
                result.success(null)
            }
            "isSupported" -> result.success(DeviceProfiles.isSupported())
            "getDeviceInfo" -> result.success(
                buildDeviceInfo(scannerController.engineId ?: "none", scannerController.encoding)
            )
            "getPlatformVersion" -> result.success(platformVersion())
            "playErrorTone" -> {
                toneFeedback.beepError()
                result.success(null)
            }
            "navigateToHome" -> {
                navigateToHome(scannerBridge)
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }

    private fun handleInitialize(
        call: MethodCall,
        result: MethodChannel.Result,
        scannerController: ScannerController,
        scannerBridge: ScannerBridge
    ) {
        val request = ScanRequest(
            mode = ScanMode.fromWire(call.argument<String>("mode")),
            action = call.argument<String>("action"),
            label = call.argument<String>("label"),
            dataType = BroadcastDataType.fromWire(call.argument<String>("dataType")),
            encoding = call.argument<String>("encoding")
        )
        val engineId = scannerController.initialize(request)
        if (engineId == null) {
            result.error("initialize_failed", "扫码引擎启动失败，请检查设备是否允许监听系统广播", null)
            return
        }
        scannerBridge.logInfo(
            "PLUGIN",
            "初始化完成，当前引擎: " + engineId + "，解码编码: " + scannerController.encoding
        )
        result.success(buildDeviceInfo(engineId, scannerController.encoding))
    }

    private fun buildDeviceInfo(engineId: String, encoding: String): Map<String, Any?> = mapOf(
        "supported" to DeviceProfiles.isSupported(),
        "brand" to DeviceProfiles.brand,
        "model" to DeviceProfiles.model,
        "manufacturer" to DeviceProfiles.manufacturer,
        "sdkInt" to DeviceProfiles.sdkInt,
        "androidRelease" to DeviceProfiles.androidRelease,
        "engine" to engineId,
        "encoding" to encoding
    )

    private fun platformVersion(): String =
        "Android " + DeviceProfiles.androidRelease + " (API " + DeviceProfiles.sdkInt + ")"

    private fun navigateToHome(scannerBridge: ScannerBridge) {
        val current = activity ?: return
        try {
            val intent = Intent(Intent.ACTION_MAIN)
            intent.addCategory(Intent.CATEGORY_HOME)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            current.startActivity(intent)
        } catch (t: Throwable) {
            scannerBridge.logError("PLUGIN", "返回桌面失败: " + t.message)
        }
    }
}
