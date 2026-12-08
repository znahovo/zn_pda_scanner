/// PDA 设备信息。
class PdaDeviceInfo {
  const PdaDeviceInfo({
    required this.supported,
    required this.brand,
    required this.model,
    required this.manufacturer,
    required this.sdkInt,
    required this.androidRelease,
    required this.engine,
    this.encoding = 'UTF-8',
  });

  /// 从原生层返回值构建。
  factory PdaDeviceInfo.fromMap(Map<Object?, Object?> map) {
    return PdaDeviceInfo(
      supported: map['supported'] as bool? ?? false,
      brand: map['brand'] as String? ?? '',
      model: map['model'] as String? ?? '',
      manufacturer: map['manufacturer'] as String? ?? '',
      sdkInt: map['sdkInt'] as int? ?? 0,
      androidRelease: map['androidRelease'] as String? ?? '',
      engine: map['engine'] as String? ?? 'none',
      encoding: map['encoding'] as String? ?? 'UTF-8',
    );
  }

  /// 平台是否受支持。插件只依赖系统广播，Android 上恒为 `true`；
  /// 能否真正扫出码取决于设备是否发出插件监听的广播行为。
  final bool supported;

  /// `Build.BRAND`。
  final String brand;

  /// `Build.MODEL`。
  final String model;

  /// `Build.MANUFACTURER`。
  final String manufacturer;

  /// Android API 等级。
  final int sdkInt;

  /// Android 版本号，例如 `14`。
  final String androidRelease;

  /// 实际使用的扫码引擎：`broadcast`（自动监听全部内置广播）/ `custom`（自定义广播）。
  final String engine;

  /// 当前生效的解码编码名，例如 `UTF-8` / `GBK`。
  final String encoding;

  /// 形如 `Android 14 (API 34)` 的系统版本描述。
  String get platformVersion => 'Android $androidRelease (API $sdkInt)';

  @override
  String toString() =>
      'PdaDeviceInfo(brand: $brand, model: $model, engine: $engine, '
      'encoding: $encoding, supported: $supported, platform: $platformVersion)';
}
