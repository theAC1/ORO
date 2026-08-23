# sherpa-onnx classes are constructed and invoked from native (JNI) code;
# R8 cannot see those call sites.
-keep class com.k2fsa.sherpa.onnx.** { *; }
