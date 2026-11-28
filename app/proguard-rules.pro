# Preserve Kotlin metadata & annotations for kotlin-reflect (ActionGsonAdapter sealed subclasses)
-keep class kotlin.Metadata { *; }
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod

# Keep kotlin-reflect intrinsics used by KClass.sealedSubclasses / objectInstance
-keep class kotlin.reflect.jvm.internal.** { *; }

# Keep Gson-serialized domain models & Action hierarchy + singleton INSTANCE fields
-keep class com.labibrafat.sidekick.domain.diy.** { *; }
-keep class com.google.gson.annotations.SerializedName { *; }
-keepclassmembers class * implements com.labibrafat.sidekick.domain.diy.Action {
    public static final ** INSTANCE;
    *;
}

# Keep @Keep annotated classes and enums (themes, styles, icon packs)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Android entry points declared in AndroidManifest.xml
-keep public class com.labibrafat.sidekick.services.SidekickService
-keep public class com.labibrafat.sidekick.MainActivity
-keep public class com.labibrafat.sidekick.ui.activities.LockscreenActionActivity
