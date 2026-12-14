# Reflection metadata for Retrofit and Gson.
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Gson reflective fields and DTO instantiation.
-keep,allowoptimization,allowobfuscation class io.github.devriesl.raptormark.data.network.Contributor {
    @com.google.gson.annotations.SerializedName <fields>;
    <init>(...);
}

# Retain the suspend service boundary until minified release validation.
-keep interface io.github.devriesl.raptormark.data.network.GitHubService { *; }

# JNI FindClass, RegisterNatives and GetStaticMethodID.
-keep class io.github.devriesl.raptormark.data.NativeHandler {
    native int native_FIOTest(java.lang.String);
    native java.lang.String native_ListEngines();
    private static int updateStatus(java.lang.String);
}

# Stable historical JSON keys and FIO job names.
-keep enum io.github.devriesl.raptormark.data.TestCase { *; }
-keep class io.github.devriesl.raptormark.data.TestCase$** { *; }

# Preserve persisted settings enum names; allow other members to shrink.
-keep enum io.github.devriesl.raptormark.data.SettingOptions {
    public static final io.github.devriesl.raptormark.data.SettingOptions *;
}

# Optional OkHttp TLS providers.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
