/// 插件统一异常。
class PdaScannerException implements Exception {
  const PdaScannerException(this.message, {this.code});

  /// 可读的错误描述。
  final String message;

  /// 机器可读的错误码。
  final String? code;

  @override
  String toString() => 'PdaScannerException(${code ?? 'unknown'}): $message';
}

/// 调用了某个必须初始化后才能使用的方法。
class PdaScannerNotInitializedException extends PdaScannerException {
  const PdaScannerNotInitializedException()
      : super(
          '扫码器尚未初始化，请先在 runApp 之前 await ZnPdaScanner.instance.initialize()',
          code: 'not_initialized',
        );
}
