# JNI is bound by exported Java_org_cppminer_mobile_*Service_nativeRun symbols.
-keep class org.cppminer.mobile.DspService { *; }
-keep class org.cppminer.mobile.GpuService { *; }
-keepclasseswithmembernames class * { native <methods>; }
-keep class org.cppminer.mobile.MainActivity { public <init>(); }
