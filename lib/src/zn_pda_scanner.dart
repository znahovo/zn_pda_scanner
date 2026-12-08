import 'dart:async';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'models/pda_data_type.dart';
import 'models/pda_device_info.dart';
import 'models/pda_init_log.dart';
import 'models/pda_scan_mode.dart';
import 'pda_scanner_exception.dart';

/// 扫码内容回调。
typedef BarcodeCallback = void Function(String barcode);

/// zn_pda_scanner 的唯一入口。
///
/// 通过 [ZnPdaScanner.instance] 获取单例：
///
/// ```dart
/// void main() async {
///   WidgetsFlutterBinding.ensureInitialized();
///   final scanner = ZnPdaScanner.instance;
///   await scanner.initialize();
///   scanner.barcodes.listen((code) => debugPrint(code));
///   runApp(const MyApp());
/// }
/// ```
class ZnPdaScanner {
  ZnPdaScanner._();

  /// 全局唯一实例。
  static final ZnPdaScanner instance = ZnPdaScanner._();

  /// 与原生层通信的命令通道。
  static const MethodChannel _methodChannel =
      MethodChannel('com.znahovo.pda_scanner/methods');

  /// 与原生层通信的事件通道（条码 + 日志）。
  static const EventChannel _eventChannel =
      EventChannel('com.znahovo.pda_scanner/events');

  final StreamController<String> _barcodeController =
      StreamController<String>.broadcast();
  final Map<String, BarcodeCallback> _callbacks = <String, BarcodeCallback>{};
  final List<PdaInitLog> _initLogs = <PdaInitLog>[];

  StreamSubscription<dynamic>? _eventSubscription;
  bool _initialized = false;
  PdaDeviceInfo? _deviceInfo;

  /// 扫码结果流，可被多处同时监听。
  Stream<String> get barcodes => _barcodeController.stream;

  /// 是否已完成初始化。
  bool get isInitialized => _initialized;

  /// 设备信息，[initialize] 完成后可用。
  PdaDeviceInfo? get deviceInfo => _deviceInfo;

  /// 原生层日志，最多保留最近 200 条。
  List<PdaInitLog> get initLogs => List<PdaInitLog>.unmodifiable(_initLogs);

  /// 当前通过 [on] 注册的 tag 列表。
  List<String> get tags => List<String>.unmodifiable(_callbacks.keys);

  /// 初始化扫码器。
  ///
  /// [mode] 为 [PdaScanMode.auto] 时监听插件内置的全部厂商广播行为；
  /// 为 [PdaScanMode.custom] 时必须同时提供 [action] 与 [label]。
  ///
  /// [encoding] 仅用于解码 `ByteArray` 型广播 extra（多数国产 PDA 发的是
  /// 中文 GBK/GB18030 字节数组），默认 `utf-8`；传 `gbk`、`gb18030`、
  /// `big5` 等均可，名称非法时原生层记录错误日志并回退 UTF-8。
  ///
  /// 返回初始化后的设备信息。
  Future<PdaDeviceInfo> initialize({
    PdaScanMode mode = PdaScanMode.auto,
    String? action,
    String? label,
    PdaDataType dataType = PdaDataType.string,
    String encoding = 'utf-8',
  }) async {
    _ensureAndroid();

    String? normalizedAction = action;
    String? normalizedLabel = label;
    if (mode == PdaScanMode.custom) {
      normalizedAction = action?.trim();
      normalizedLabel = label?.trim();
      if (normalizedAction == null ||
          normalizedAction.isEmpty ||
          normalizedLabel == null ||
          normalizedLabel.isEmpty) {
        throw const PdaScannerException(
          'custom 模式必须同时提供非空的广播 action 与数据 label',
          code: 'invalid_argument',
        );
      }
    }

    final String normalizedEncoding = encoding.trim();
    if (normalizedEncoding.isEmpty) {
      throw const PdaScannerException(
        'encoding 不能为空字符串，不确定时请使用默认值 utf-8',
        code: 'invalid_argument',
      );
    }

    _attachEventStream();

    final Map<Object?, Object?>? raw = await _methodChannel
        .invokeMapMethod<Object?, Object?>('initialize', <String, Object?>{
      'mode': mode.wireName,
      'action': normalizedAction,
      'label': normalizedLabel,
      'dataType': dataType.wireName,
      'encoding': normalizedEncoding,
    });

    if (raw == null) {
      throw const PdaScannerException('原生层未返回初始化结果', code: 'initialize_failed');
    }

    final PdaDeviceInfo info = PdaDeviceInfo.fromMap(raw);
    _deviceInfo = info;
    _initialized = true;
    return info;
  }

  /// 关闭扫码器并释放原生资源，之后可再次调用 [initialize]。
  Future<void> close() async {
    if (!_initialized) {
      return;
    }
    _initialized = false;
    await _methodChannel.invokeMethod<void>('close');
  }

  /// 实时检测当前设备是否在内置适配名单内。
  Future<bool> isDeviceSupported() async {
    _ensureInitialized();
    final bool? supported = await _methodChannel.invokeMethod<bool>('isSupported');
    return supported ?? false;
  }

  /// 实时读取系统版本描述，例如 `Android 14 (API 34)`。
  Future<String> platformVersion() async {
    _ensureInitialized();
    final String? version =
        await _methodChannel.invokeMethod<String>('getPlatformVersion');
    return version ?? '未知';
  }

  /// 重新拉取一次设备信息。
  Future<PdaDeviceInfo> refreshDeviceInfo() async {
    _ensureInitialized();
    final Map<Object?, Object?>? raw = await _methodChannel
        .invokeMapMethod<Object?, Object?>('getDeviceInfo');
    if (raw == null) {
      throw const PdaScannerException('原生层未返回设备信息', code: 'device_info_failed');
    }
    final PdaDeviceInfo info = PdaDeviceInfo.fromMap(raw);
    _deviceInfo = info;
    return info;
  }

  /// 播放“嘟嘟”错误提示音（原生 ToneGenerator）。
  Future<void> playErrorTone() async {
    _ensureInitialized();
    await _methodChannel.invokeMethod<void>('playErrorTone');
  }

  /// 回到系统桌面但不退出 App。
  Future<void> navigateToSystemHome() async {
    _ensureInitialized();
    await _methodChannel.invokeMethod<void>('navigateToHome');
  }

  /// 以 tag 为标识注册扫码回调，可重复覆盖同一 tag。
  ///
  /// tag 建议使用页面标识，页面销毁时调用 [off] 避免回调泄漏。
  void on(String tag, BarcodeCallback callback) {
    _callbacks[tag] = callback;
  }

  /// 取消指定 tag 的扫码回调。
  void off(String tag) {
    _callbacks.remove(tag);
  }

  /// 取消全部 tag 回调，不影响 [barcodes] 流。
  void offAll() {
    _callbacks.clear();
  }

  /// 彻底销毁：取消事件订阅、清空回调与日志、关闭条码流。
  ///
  /// 一般在测试或热重启场景使用，正常业务无需调用。
  Future<void> dispose() async {
    await _eventSubscription?.cancel();
    _eventSubscription = null;
    _callbacks.clear();
    _initLogs.clear();
    _deviceInfo = null;
    _initialized = false;
    if (!_barcodeController.isClosed) {
      await _barcodeController.close();
    }
  }

  void _attachEventStream() {
    _eventSubscription ??= _eventChannel.receiveBroadcastStream().listen(
          _handleEvent,
          onError: (Object error, StackTrace stackTrace) {
            if (kDebugMode) {
              debugPrint('zn_pda_scanner event error: $error');
            }
          },
        );
  }

  void _handleEvent(dynamic event) {
    if (event is! Map) {
      return;
    }
    switch (event['type']) {
      case 'barcode':
        final Object? data = event['data'];
        if (data is String && data.isNotEmpty) {
          _dispatchBarcode(data);
        }
        break;
      case 'log':
        _initLogs.add(PdaInitLog.fromMap(event));
        if (_initLogs.length > 200) {
          _initLogs.removeAt(0);
        }
        break;
      default:
        break;
    }
  }

  void _dispatchBarcode(String code) {
    if (!_barcodeController.isClosed) {
      _barcodeController.add(code);
    }
    if (_callbacks.isEmpty) {
      return;
    }
    for (final BarcodeCallback callback
        in List<BarcodeCallback>.of(_callbacks.values)) {
      try {
        callback(code);
      } catch (error, stackTrace) {
        FlutterError.reportError(
          FlutterErrorDetails(
            exception: error,
            stack: stackTrace,
            library: 'zn_pda_scanner',
            context: ErrorDescription('while dispatching barcode callback'),
          ),
        );
      }
    }
  }

  void _ensureAndroid() {
    if (!Platform.isAndroid) {
      throw const PdaScannerException(
        'zn_pda_scanner 仅支持 Android 设备',
        code: 'unsupported_platform',
      );
    }
  }

  void _ensureInitialized() {
    if (!_initialized) {
      throw const PdaScannerNotInitializedException();
    }
  }
}
