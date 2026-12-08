# Changelog

## 2.0.0

破坏性版本：移除全部厂商 SDK，只保留系统广播实现，并新增可选解码编码。

- **移除厂商 SDK**：删除 Chainway（`ScannerUtility`）、Speedata（`ScanDecode`）、Zebra（EMDK）三个原生引擎，
  以及 `android/libs` 下全部 6 个 jar（两个同名 `classes.jar`、`SystemProperties.jar`、两个 hidl 桩、`emdk-11.0.129.jar`）。
  插件现在完全没有本地二进制依赖，`android/build.gradle.kts` 的 `dependencies` 块也随之删除。
- **引擎精简为两个**：`broadcast`（默认，监听内置 30+ 家厂商 action）与 `custom`（自定义 action/label），
  两者共用同一个 `BroadcastScanEngine`，只是注册的 `action → tag` 映射不同。
- **新增 `encoding` 参数**：`initialize(encoding: 'gbk')` 用于解码 `byte[]` 型广播 extra，
  默认 `utf-8`；非法名称记 `CHARSET` 日志并回退 UTF-8，空串抛 `invalid_argument`。
  新增 `util/CharsetResolver.kt`，`Intent.readExtraText(label, charset)` 统一按实际类型取值后解码。
- `PdaDeviceInfo` 新增 `encoding` 字段；`isDeviceSupported()` 在 Android 上恒为 `true`。
- `AndroidManifest.xml` 清空：不再声明 EMDK 权限、`queries` 与两个 `uses-library`。
- `consumer-rules.pro` 精简为只 keep 插件自身。

## 1.0.0

首个正式版本，基于 flutter_plugin_pda_scanner v3.0.5 全面重写。

- 全新的 Dart API：`ZnPdaScanner.instance` 单例，扫码结果通过 `barcodes` 流分发，同时保留 `on(tag)/off(tag)/offAll()` 命名回调。
- 通信层重写：命令走 `MethodChannel`，扫码与日志统一走 `EventChannel`，不再需要 `###&&&***` 字符串拼接协议。
- Kotlin 侧重构为引擎架构（`ScanEngine` + 工厂），扫码逻辑拆分为 Speedata / Zebra / Chainway / 通用广播 / 自定义广播五个独立引擎。
- 移除音频播放：不再依赖 `audioplayers`，删除 `assets/audio` 与 `successSoundHumanVoice`、`errorSoundHumanVoice`；仅保留原生 `ToneGenerator` 嘟嘟提示音。
- Android 构建脚本迁移到 Kotlin DSL（`build.gradle.kts` / `settings.gradle.kts`）。
- 新增 `consumer-rules.pro`，宿主工程无需再手动添加 `-dontwarn com.symbol.emdk.**`。
- 修复斑马 EMDK 在状态回调中 `Thread.sleep` 阻塞主线程的问题。
- 修复重复广播去重、重复关闭引擎等生命周期问题。
- 广播 extras 改为按实际类型读取（`String` / `ByteArray` / `CharSequence` / 其它），修掉上游 #4 中 `getStringExtra`/`getByteArrayExtra` 强转导致的 `ClassCastException`，并在 Chainway 引擎与通用广播引擎外层补 `try-catch`，解析失败只记日志不再崩溃宿主 App。
