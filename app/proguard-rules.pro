# Keep rules for MuteAid AAC

# Preserve Sherpa-ONNX JNI classes, native methods, and config data classes
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**

# Apache Commons Compress optional codecs
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn javax.naming.**
