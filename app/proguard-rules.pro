# Keep @Keep annotated classes and enums (themes, styles, icon packs)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Android entry points declared in AndroidManifest.xml
-keep public class com.labibrafat.sidekick.services.SidekickService { <init>(); }
-keep public class com.labibrafat.sidekick.MainActivity { <init>(); }
-keep public class com.labibrafat.sidekick.ui.activities.LockscreenActionActivity { <init>(); }
