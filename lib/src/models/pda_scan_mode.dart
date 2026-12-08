/// 初始化方式。
enum PdaScanMode {
  /// 自动识别设备型号并加载对应的原生引擎，识别不到时回退通用广播。
  auto('auto'),

  /// 手动指定广播 action 与数据 label，适用于未内置的机型。
  custom('custom');

  const PdaScanMode(this.wireName);

  /// 与原生层约定的字符串标识。
  final String wireName;
}
