# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# ===== Added for R8 release build =====
# Keep generic signatures & annotations (Retrofit/Gson/Room/kotlinx-serialization rely on them)
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Retrofit + Gson models (JSON mapped by reflection)
-keep class io.github.devriesl.raptormark.data.network.** { *; }

# kotlinx-serialization @Serializable models & generated serializers
-keep class io.github.devriesl.raptormark.data.** { *; }
-keepclassmembers class io.github.devriesl.raptormark.data.** { *** Companion; }

# OkHttp optional TLS providers not bundled on Android
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# R8 full-mode defense: explicitly keep the Retrofit service interface (+ generic signatures)
-keep interface io.github.devriesl.raptormark.data.network.GitHubService { *; }
