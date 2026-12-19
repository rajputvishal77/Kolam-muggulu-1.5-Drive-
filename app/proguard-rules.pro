# Keep Room entities, DAOs, and Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.Dao <methods>;
}

# Preserve CameraX classes
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# Preserve Compose & Kotlin Coroutines
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp optional JVM TLS platform adapters (not used on Android)
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.bouncycastle.jsse.provider.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Preserve Google Play Services Identity / Drive OAuth & Credentials classes in release builds
-keep class com.google.android.gms.auth.api.identity.** { *; }
-keep class com.google.android.gms.common.api.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.android.gms.auth.**

# Preserve Firebase App Check & reCAPTCHA Enterprise classes in minified release builds
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.android.recaptcha.**
