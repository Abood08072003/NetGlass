# JSch SSH installer
-keep class com.jcraft.jsch.** { *; }
-dontwarn com.jcraft.jsch.**
-dontwarn org.bouncycastle.**
-dontwarn org.ietf.jgss.**
-dontwarn javax.naming.**
-dontwarn com.jcraft.jzlib.**

# NetGlass components (WorkManager, AppWidget, Service, Receivers)
-keep class com.netglass.android.widget.** { *; }
-keep class com.netglass.android.worker.** { *; }
-keep class com.netglass.android.service.** { *; }

# Biometric
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
