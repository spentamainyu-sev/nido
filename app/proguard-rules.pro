-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.yausername.aria2c.** { *; }
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
}
