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

-keep class androidx.appcompat.widget.** { *; }

-keep public class * implements com.bumptech.glide.module.GlideModule
-keep public class * extends com.bumptech.glide.module.AppGlideModule
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** {
  **[] $VALUES;
  public *;
}

# for DexGuard only (not supported by R8)
#-keepresourcexmlelements manifest/application/meta-data@value=GlideModule

# Firebase Crashlytics
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
-keep class com.google.firebase.crashlytics.** { *; }
-dontwarn com.google.firebase.crashlytics.**

# Retrofit (2026-02-12 크래시 수정: API 인터페이스 완전 보호)
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes Exceptions

# Retrofit 인터페이스 완전 보호 (난독화 방지)
-keep interface mms5.onepagebook.com.onlyonesms.api.** { *; }
-keep class mms5.onepagebook.com.onlyonesms.api.** { *; }

# Retrofit 메서드 보호
-keepclassmembers,allowshrinking interface * {
    @retrofit2.http.* <methods>;
}

# Retrofit 자체 보호
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
  @com.google.gson.annotations.SerializedName <fields>;
}

# 앱 모델 클래스 (Retrofit, Gson 직렬화용)
-keep class mms5.onepagebook.com.onlyonesms.model.** { *; }
-keep class mms5.onepagebook.com.onlyonesms.api.response.** { *; }
-keep class mms5.onepagebook.com.onlyonesms.api.body.** { *; }

# Room Database
-keep class mms5.onepagebook.com.onlyonesms.db.entity.** { *; }
-keep class mms5.onepagebook.com.onlyonesms.db.dao.** { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Realm Database
-keep class io.realm.annotations.RealmModule
-keep @io.realm.annotations.RealmModule class *
-keep class io.realm.internal.Keep
-keep @io.realm.internal.Keep class *
-dontwarn io.realm.**

# WebView JavaScript Interface
# HomeActivity 내부 클래스 JavaScriptInterface 보호
-keepclassmembers class mms5.onepagebook.com.onlyonesms.HomeActivity$JavaScriptInterface {
   public *;
}
-keepclassmembers class mms5.onepagebook.com.onlyonesms.WebViewActivity$JavaScriptInterface {
   public *;
}
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}
-keep class androidx.work.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**

# SMS Library (klinkerapps)
-keep class com.klinker.android.send_message.** { *; }
-dontwarn com.klinker.android.send_message.**

# Apache Commons Text
-keep class org.apache.commons.text.** { *; }
-dontwarn org.apache.commons.text.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Preserve build config
-keep class mms5.onepagebook.com.onlyonesms.BuildConfig { *; }

# ========================================
# 2026-02-12: 콜백 기능 수정 - 안드로이드 컴포넌트 보호
# ========================================

# BroadcastReceiver 완전 보호 (시스템이 리플렉션으로 호출)
-keep public class * extends android.content.BroadcastReceiver {
    public <init>();
    public void onReceive(android.content.Context, android.content.Intent);
}
-keep class mms5.onepagebook.com.onlyonesms.receiver.** { *; }

# Service 완전 보호 (시스템이 리플렉션으로 호출)
-keep public class * extends android.app.Service {
    public <init>();
}
-keep class mms5.onepagebook.com.onlyonesms.service.** { *; }

# Activity 보호 (시스템이 리플렉션으로 호출)
-keep public class * extends android.app.Activity {
    public <init>();
}
-keep public class * extends androidx.appcompat.app.AppCompatActivity {
    public <init>();
}
-keep class mms5.onepagebook.com.onlyonesms.*Activity { *; }
-keep class mms5.onepagebook.com.onlyonesms.CBM* { *; }

# Manager 클래스 보호 (앱 전체에서 사용)
-keep class mms5.onepagebook.com.onlyonesms.manager.** { *; }

# Util 클래스 보호 (리플렉션 및 다양한 곳에서 호출)
-keep class mms5.onepagebook.com.onlyonesms.util.** { *; }

# Database DAO 및 Helper 보호
-keep class mms5.onepagebook.com.onlyonesms.db.** { *; }

# PhoneStateListener 보호
-keep class * extends android.telephony.PhoneStateListener {
    *;
}

# Parcelable 보호 (Intent로 전달되는 객체)
-keep class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

