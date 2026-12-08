# 插件自身通过 MethodChannel / 反射实例化，全部保留。
-keep class com.znahovo.pda_scanner.** { *; }

# 广播 extras 的键名由厂商固件决定，不做裁剪相关的特殊处理。
-keepattributes Signature
