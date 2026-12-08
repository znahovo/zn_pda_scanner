/// zn_pda_scanner —— Android PDA 条码扫描插件。
///
/// 纯系统广播实现，不集成任何厂商 SDK：默认监听内置的 30+ 家厂商广播行为
/// （海康 / 远望谷 / 东集 / 优博讯 / 商米 / Honeywell / Newland / iData ...），
/// 也支持通过自定义广播 action + label 接入完全未知的型号。
library;

export 'src/models/pda_data_type.dart';
export 'src/models/pda_device_info.dart';
export 'src/models/pda_init_log.dart';
export 'src/models/pda_scan_mode.dart';
export 'src/pda_scanner_exception.dart';
export 'src/zn_pda_scanner.dart';
