# Keep Gson-serialized domain models & Action hierarchy
-keep class com.labibrafat.sidekick.domain.diy.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Keep @Keep annotated classes and enums (themes, styles, icon packs)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Compose & Accessibility Service entry points
-keep public class com.labibrafat.sidekick.services.SidekickService
-keep public class com.labibrafat.sidekick.MainActivity
