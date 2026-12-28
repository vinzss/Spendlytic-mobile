# Keep Retrofit & Gson DTO models intact under R8 obfuscation
-keep class com.spendlytic.mobile.data.remote.dto.** { *; }
-keep class com.spendlytic.mobile.core.network.ApiResponse { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Strip debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
