/// 广播 extras 中条码数据的内存类型。
enum PdaDataType {
  /// 字符串类型（绝大多数设备）。
  string('STRING'),

  /// 字节数组类型（远望谷、蓝鸟等设备）。
  byteArray('BYTE_ARRAY');

  const PdaDataType(this.wireName);

  /// 与原生层约定的字符串标识。
  final String wireName;
}
