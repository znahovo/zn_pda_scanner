/// 原生层的初始化 / 运行日志。
class PdaInitLog {
  const PdaInitLog({
    required this.level,
    required this.source,
    required this.message,
    required this.timestamp,
  });

  /// 从原生层事件构建。
  factory PdaInitLog.fromMap(Map<Object?, Object?> map) {
    final Object? rawTimestamp = map['timestamp'];
    return PdaInitLog(
      level: map['level'] as String? ?? 'info',
      source: map['source'] as String? ?? '',
      message: map['message'] as String? ?? '',
      timestamp: rawTimestamp is int
          ? DateTime.fromMillisecondsSinceEpoch(rawTimestamp)
          : DateTime.now(),
    );
  }

  /// 日志级别：`info` / `error`。
  final String level;

  /// 产生日志的引擎标识。
  final String source;

  /// 日志内容。
  final String message;

  /// 产生日志的时间。
  final DateTime timestamp;

  @override
  String toString() =>
      '[$level][$source][${timestamp.toIso8601String()}] $message';
}
