# 从 flutter_plugin_pda_scanner 迁移到 zn_pda_scanner

本文列出旧版（`flutter_plugin_pda_scanner`）到新版（`zn_pda_scanner`）的完整对应关系，
按「改 pubspec → 改初始化 → 改写扫码监听 → 改提示音 → 检查原生配置」的顺序即可完成迁移。

## 1. 依赖与包名

```yaml
dependencies:
  # flutter_plugin_pda_scanner: ^3.0.5
  zn_pda_scanner:
    path: ../zn_pda_scanner
```

```dart
// 旧
import 'package:flutter_plugin_pda_scanner/pda_utils.dart';
// 新
import 'package:zn_pda_scanner/zn_pda_scanner.dart';
```

插件内部通道随之变化（如果项目里有多余的自定义通道代码，需要一起改）：

| 通道 | 旧版 | 新版 |
| --- | --- | --- |
| MethodChannel | `io.github.jerometseng/flutter_plugin_pda_scanner` | `com.znahovo.pda_scanner/methods` |
| EventChannel | 无（字符串拼接） | `com.znahovo.pda_scanner/events` |

## 2. 初始化

```dart
// 旧：任意时机调用静态方法，无返回值，失败无感知
PdaUtils.init(context);

// 新：在 runApp 之前 await，返回设备信息，失败抛 PdaScannerException
WidgetsFlutterBinding.ensureInitialized();
final PdaDeviceInfo info = await ZnPdaScanner.instance.initialize();
```

自定义机型：

```dart
// 旧
PdaUtils.initByCustom(action: 'com.xxx.SCAN', label: 'barcode', context: context);

// 新
await ZnPdaScanner.instance.initialize(
  mode: PdaScanMode.custom,
  action: 'com.xxx.SCAN',
  label: 'barcode',
  dataType: PdaDataType.string,
  encoding: 'gbk',   // 可选：设备把结果当 byte[] 发出时的解码字符集
);
```

> 新版 `mode: PdaScanMode.custom` 时 `action` 与 `label` 都必须非空，否则直接抛 `invalid_argument`，
> 避免旧版「注册了广播但永远收不到数据」的问题。

### 解码编码（可选）

旧版对 `byte[]` 型 extra 固定按 UTF-8 解码，中文条码（GBK/GB18030 字节）会变乱码。
新版加了可选参数：

```dart
await ZnPdaScanner.instance.initialize(encoding: 'gbk');   // 默认 utf-8
```

- 只影响 `byte[]` 型 extra；`String` 型 extra 原样返回，与编码无关。
- 支持 `utf-8` / `gbk` / `gb2312` / `gb18030` / `big5` / `iso-8859-1` / `shift_jis` 等别名。
- 名称写错不会崩：原生层记一条 `CHARSET` 日志后回退 UTF-8，实际生效值见 `deviceInfo.encoding`。
- 传空串会抛 `PdaScannerException`（`invalid_argument`）。

## 3. 扫码监听

| 旧 API | 新 API |
| --- | --- |
| `PdaUtils.on(tag, (code) {})` | `ZnPdaScanner.instance.on(tag, (code) {})` 或 `barcodes.listen(...)` |
| `PdaUtils.off(tag)` | `off(tag)` |
| `PdaUtils.offAll()` | `offAll()` |
| — | `Stream<String> barcodes`（多个页面可同时监听） |

```dart
// 旧
PdaUtils.on('home', (String code) {
  setState(() => _result = code);
});

// 新：两种写法任选
ZnPdaScanner.instance.on('home', (String code) {
  setState(() => _result = code);
});

final StreamSubscription<String> sub =
    ZnPdaScanner.instance.barcodes.listen((String code) => setState(() => _result = code));

// 页面销毁
@override
void dispose() {
  sub.cancel();
  ZnPdaScanner.instance.off('home');
  super.dispose();
}
```

## 4. 提示音

| 旧 API | 新 API | 说明 |
| --- | --- | --- |
| `PdaUtils.errorSoundDudu()` | `await playErrorTone()` | 原生 `ToneGenerator` 嘟嘟声，无需音频资源 |
| `PdaUtils.successSoundHumanVoice()` | 已移除 | 新版不包含任何音频资源，需要时请自行用 `audioplayers` 播放 |
| `PdaUtils.errorSoundHumanVoice()` | 已移除 | 同上 |

## 5. 其它方法

| 旧 API | 新 API |
| --- | --- |
| `PdaUtils.closeScanner()` | `await ZnPdaScanner.instance.close()` |
| `PdaUtils.navigateToSystemHome()` | `await navigateToSystemHome()` |
| — | `await isDeviceSupported()` / `await platformVersion()` / `await refreshDeviceInfo()` |
| — | `List<PdaInitLog> initLogs`（原生层日志，便于排障） |

## 6. 原生工程检查清单

1. `android/app/build.gradle(.kts)`：`minSdk >= 24`、`compileSdk >= 34`、Java 17。
2. `android/gradle/wrapper/gradle-wrapper.properties`：Gradle 8.7+（配合 AGP 8.6+）。
3. 删掉旧版残留：`audioplayers` 依赖、`assets/audio` 目录、`proguard-rules.pro` 里手写的
   `-dontwarn com.symbol.emdk.**` 等厂商 SDK 规则（新版不含任何厂商 SDK）。
4. 新版不需要任何厂商 `uses-library`、权限或 `queries`：自 2.0 起插件只注册系统广播，
   老项目为斑马 EMDK / 长城 `com.rscja.scanner` 加的那几行可以一并删掉。
5. 设备必须自己把扫码结果当广播发出：不同厂商在系统设置里叫「扫码服务 / 输出方式 / Intent 输出」，
   需切到广播（Intent）模式，否则插件收不到任何东西。

## 7. 行为差异（需要留意）

- 旧版把扫码结果和日志用 `###&&&***` 拼成一个字符串回调，新版是结构化事件；若项目里自己解析过
  该字符串，请删除相关逻辑。
- 新版通用广播引擎有一次 200ms 的同码去重，短时间内连扫同一个码只会回调一次。
- 新版 `initialize()` 可重复调用，内部会先停掉旧引擎再启动新引擎，不会出现监听重复。
- 屏幕旋转（Activity 重建）后插件会自动恢复扫码，无需业务代码重新 `initialize()`。
- `PdaDataType.byteArray` 不再是必须项：原生层用 `Bundle.get()` 取原始值后按运行时类型解码，
  `getStringExtra`/`getByteArrayExtra` 强转引起的 `ClassCastException`（上游 issue #4）已消除。
- 2.0 起不再集成 Chainway / Speedata / Zebra 厂商 SDK，`PdaDeviceInfo.engine` 只会是 `broadcast` 或 `custom`，
  `isDeviceSupported()` 在 Android 上恒为 `true`。
- 新增 `PdaDeviceInfo.encoding`，记录当前生效的解码字符集名（如 `UTF-8` / `GBK`）。
