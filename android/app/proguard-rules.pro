# Keep ProGuard rules minimal and strip verbose logging in release builds.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
