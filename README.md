# zn_pda_scanner

Android PDA 条码扫描插件，从 [flutter_plugin_pda_scanner](https://github.com/JeromeTseng/flutter_plugin_pda_scanner)
迁移重写而来：**Dart 侧改为单例 + Stream，Android 侧改为全 Kotlin + Gradle KTS，并移除了音频依赖**。

- **纯系统广播实现**：不集成斑马 / 思必拓 / 长城等任何厂商 SDK，工程里也没有任何本地 jar
- 默认一次监听 30+ 家厂商的广播 action（海康 / 远望谷 / 东集 / 优博讯 / 商米 / Honeywell / Newland / iData ...）
- 支持自定义广播 `action` + `label`，接入完全未知的机型
- 可选 `encoding` 参数，用于解码 `byte[]` 型广播（中文常见 `gbk` / `gb18030`）
- 无任何第三方 Dart 依赖（旧版依赖的 `audioplayers`、`plugin_platform_interface` 已移除）

## 环境要求

| 项 | 要求 |
| --- | --- |
| Flutter | >= 3.29.0（实测 3.44.9 / Dart 3.12.2） |
| Dart | >= 3.7.0 |
| Android `minSdk` | 24 |
| Android `compileSdk` | 36（宿主 App 需 >= 34） |
| AGP / Kotlin / Gradle | AGP 9.0.1 / Kotlin 2.3.20 / Gradle 9.1.0（插件全部使用 Gradle KTS） |

> 插件模块声明了 `compileSdk = 36`、`minSdk = 24` 与 Java 17，宿主工程若仍停留在 AGP 7.x / Flutter 3.19，
> 请先升级 `android/settings.gradle(.kts)`、`gradle-wrapper.properties` 与 `app/build.gradle(.kts)`。

## 安装

```yaml
dependencies:
  zn_pda_scanner:
    path: ../zn_pda_scanner   # 或发布后的版本号
```

## 快速开始

```dart
import 'package:flutter/material.dart';
import 'package:zn_pda_scanner/zn_pda_scanner.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  final ZnPdaScanner scanner = ZnPdaScanner.instance;

  // 1. 初始化：注册内置的全部厂商广播监听
  final PdaDeviceInfo info = await scanner.initialize();
  debugPrint('引擎 = ' + info.engine + ', 机型 = ' + info.brand + ' ' + info.model);

  // 2. 监听扫码结果（广播流，可多处监听）
  scanner.barcodes.listen((String code) {
    debugPrint('扫码结果: ' + code);
  });

  // 3. 也可以按 tag 注册回调，页面销毁时 off 掉
  scanner.on('home', (String code) => debugPrint('home: ' + code));

  runApp(const MyApp());
}
```

### 页面内使用

```dart
class ScanPage extends StatefulWidget {
  const ScanPage({super.key});

  @override
  State<ScanPage> createState() => _ScanPageState();
}

class _ScanPageState extends State<ScanPage> {
  final ZnPdaScanner _scanner = ZnPdaScanner.instance;
  late final StreamSubscription<String> _sub;
  String _result = '';

  @override
  void initState() {
    super.initState();
    _sub = _scanner.barcodes.listen((String code) {
      setState(() => _result = code);
    });
  }

  @override
  void dispose() {
    _sub.cancel();
    super.dispose();
  }

  // ...
}
```

### 未内置的机型

```dart
await ZnPdaScanner.instance.initialize(
  mode: PdaScanMode.custom,
  action: 'com.your.device.SCAN_RESULT',
  label: 'barcode',                 // 广播 extras 里的 key
  dataType: PdaDataType.string,     // 仅作提示；原生层会按实际类型自动识别 String / byte[]
  encoding: 'gbk',                  // 只影响 byte[] 型 extra 的解码
);
```

## API

`ZnPdaScanner.instance` 为全局唯一实例。

| 成员 | 说明 |
| --- | --- |
| `Stream<String> barcodes` | 扫码结果流（广播流，支持多处监听） |
| `Future<PdaDeviceInfo> initialize(...)` | 初始化并启动引擎，返回设备信息 |
| `Future<void> close()` | 关闭引擎并释放原生资源，之后可重新 `initialize` |
| `Future<bool> isDeviceSupported()` | 平台是否受支持；纯广播实现下 Android 恒为 `true` |
| `Future<String> platformVersion()` | 形如 `Android 14 (API 34)` |
| `Future<PdaDeviceInfo> refreshDeviceInfo()` | 重新拉取一次设备信息 |
| `Future<void> playErrorTone()` | 播放原生「嘟嘟」错误提示音（`ToneGenerator`，无需音频资源） |
| `Future<void> navigateToSystemHome()` | 回到系统桌面但不退出 App |
| `void on(String tag, BarcodeCallback callback)` | 按 tag 注册回调，重复注册会覆盖 |
| `void off(String tag)` / `void offAll()` | 反注册 / 全部反注册 |
| `Future<void> dispose()` | 销毁实例（取消订阅、清空回调、关闭条码流） |
| `List<PdaInitLog> initLogs` | 原生层日志，最多保留最近 200 条 |
| `List<String> tags` | 当前已注册的 tag |
| `PdaDeviceInfo? deviceInfo` / `bool isInitialized` | 设备信息 / 初始化状态 |

`initialize` 的参数：`mode`（`PdaScanMode.auto` / `PdaScanMode.custom`）、`action`、`label`、`dataType`、`encoding`。

> `dataType` 只为兼容旧 API 保留：原生层统一用 `Bundle.get(key)` 取原始值后按运行时类型分支（`String` / `ByteArray` 按 `encoding` 解码 / `CharSequence` / 其它 `toString()`），不再按期望类型强转，因此 `byteArray` 与 `string` 的取值行为一致，也不会抛 `ClassCastException`。
`mode: PdaScanMode.custom` 时必须同时提供非空的 `action` 与 `label`，否则抛 `PdaScannerException`（`invalid_argument`）。

### 解码编码（encoding）

部分 PDA 把条码当 `byte[]` 塞进广播 extra（`String` 类型的 extra 与编码无关，原样返回）。
这类情况下原生层会用 `encoding` 指定的字符集解码，默认 `utf-8`：

```dart
await ZnPdaScanner.instance.initialize(encoding: 'gbk');
```

- 支持 `utf-8`、`gbk`、`gb2312`、`gb18030`、`big5`、`iso-8859-1`、`shift_jis` 等常见别名（大小写、`-`/`_` 均可）；
- 名称不合法时不会中断初始化：原生层记一条 `CHARSET` 错误日志并回退 `UTF-8`，实际生效值可从 `deviceInfo.encoding` 读到；
- 传空字符串会直接抛 `PdaScannerException`（`invalid_argument`），不确定时保持默认值即可。

### PdaDeviceInfo

| 字段 | 说明 |
| --- | --- |
| `bool supported` | 平台是否受支持；Android 恒为 `true` |
| `String brand` / `String model` / `String manufacturer` | `Build.BRAND` / `Build.MODEL` / `Build.MANUFACTURER` |
| `int sdkInt` / `String androidRelease` | Android API 等级 / 版本号 |
| `String engine` | 实际使用的引擎：`broadcast`（内置全量监听）/ `custom`（自定义广播） |
| `String encoding` | 当前生效的解码编码名，如 `UTF-8` / `GBK` |
| `String platformVersion` | `Android 14 (API 34)` 形式的描述 |

### 异常

初始化失败、未初始化调用等会抛 `PdaScannerException`（含 `code` 与 `message`），
未初始化调用抛 `PdaScannerNotInitializedException`。

```dart
try {
  await ZnPdaScanner.instance.initialize();
} on PdaScannerException catch (e) {
  debugPrint('初始化失败 [' + (e.code ?? 'unknown') + ']: ' + e.message);
}
```

## 原生引擎

| 引擎 | 触发条件 | 实现方式 |
| --- | --- | --- |
| `broadcast` | 默认（`PdaScanMode.auto`） | 批量注册 `core/BroadcastRegistry.kt` 里的 30+ 家厂商 action，逐个 `action → tag` 映射 |
| `custom` | 传了 `mode: PdaScanMode.custom` + `action` + `label` | 只注册一个 action，只取一个 extra |

两个引擎都是同一个 `BroadcastScanEngine` 的子类/实例，区别只是注册的 `action → label` 映射表大小，
因此不存在「厂商 SDK 初始化失败」这条路，也不需要任何 jar。`custom` 模式下 `action` / `label` 缺失会先记日志再回退 `broadcast`。

## 相比旧版的改动

详细的逐条迁移步骤见 [doc/migration_guide.md](doc/migration_guide.md)。

| 旧版（flutter_plugin_pda_scanner） | 新版（zn_pda_scanner） |
| --- | --- |
| `PdaUtils.init(context)` + `PdaUtils.on(tag, cb)` 静态方法 | `ZnPdaScanner.instance.initialize()` + `barcodes` 流 / `on(tag, cb)` |
| 结果与日志用 `###&&&***` 字符串拼接 | `MethodChannel` + `EventChannel`（结构化 Map） |
| 依赖 `audioplayers` + `assets/audio` | 已移除，提示音改用原生 `ToneGenerator` |
| Java + Groovy Gradle | 全 Kotlin + Gradle KTS |
| 依赖三家厂商 jar（两个 `classes.jar` 同名，打进 AAR 还会互相覆盖） | 已全部删除，改纯广播，零 jar |
| 斑马 EMDK 的 `onStatus` 用 `Thread.sleep(100)` 阻塞主线程 | 不再集成 EMDK，问题随之消失 |
| `close()` 可能抛 `IllegalArgumentException` | 全部 `try-catch` 兜底 |
| 无设备信息 / 日志 / 支持性检测 | 新增 `deviceInfo`、`initLogs`、`isDeviceSupported()` |
| 只有 `errorSoundDudu` / `successSoundHumanVoice` | 只保留 `playErrorTone()`（不含音频资源） |

## 混淆

插件已内置 `android/consumer-rules.pro`，只会 keep 插件自身的类，并通过 `consumerProguardFiles`
自动下发给宿主工程，宿主 App 无需再手动添加任何 `-dontwarn` 规则。

## 已知限制

- 仅支持 Android；其它平台调用会抛 `PdaScannerException`（`platform_unsupported`）。
- 扫码完全依赖设备自身的广播：设备若需要先在系统设置里把「扫码键盘/输出模式」切到**广播输出**，插件才能收到结果。
- 内置的 action 表覆盖主流国产 PDA；若你的设备不在其中，用 `PdaScanMode.custom` 指定 `action` + `label` 即可。
- 广播引擎靠去重窗口（200ms）过滤重复派发，若业务需要「同一个码连扫两次」，请间隔 200ms 以上。

## 构建速度（国内网络）

首次构建的耗时几乎都花在 **Gradle 发行包**和 **Maven 依赖**下载上，而不是插件本身。
可任选一种方式加速：

1. 复用本机已下载的 Gradle 发行包：把宿主工程
   `android/gradle/wrapper/gradle-wrapper.properties` 里的 `distributionUrl` 指向本地 zip
   （形如 `file\:///C:/Users/<你>/.gradle/wrapper/dists/gradle-9.1.0-all/<hash>/gradle-9.1.0-all.zip`），
   wrapper 会直接解压，不再走网络。
2. 使用腾讯云镜像：

   ```properties
   distributionUrl=https\://mirrors.cloud.tencent.com/gradle/gradle-9.1.0-all.zip
   ```

3. Maven 依赖慢时，在宿主工程 `android/settings.gradle.kts` 的
   `pluginManagement` / `dependencyResolutionManagement` 里加阿里云镜像：

   ```kotlin
   maven { url = uri("https://maven.aliyun.com/repository/google") }
   maven { url = uri("https://maven.aliyun.com/repository/public") }
   ```

本文档给出的示例均在 Flutter 3.44.9 + AGP 9.0.1 + Kotlin 2.3.20 + Gradle 9.1.0 下实测通过
（`flutter build apk --debug` 成功产出 APK）。

## License

MIT
