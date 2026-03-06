# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in SDK_ROOT/tools/proguard/proguard-android.txt
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**
