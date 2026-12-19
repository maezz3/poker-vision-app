# Правила R8 на случай включения minify в release-сборке.
# TFLite вызывает нативные методы через JNI, поэтому его классы нельзя переименовывать.
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.support.** { *; }
-dontwarn org.tensorflow.lite.**
