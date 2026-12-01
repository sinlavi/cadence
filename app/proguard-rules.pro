# Cadence ProGuard / R8 Keep Rules

-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# TagLib JNI bindings
-keep class com.kyant.taglib.** { *; }
-keepclassmembers class com.kyant.taglib.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}

# Moshi & Retrofit metadata/lyrics models
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.data.metadata.** { *; }
-keep class com.example.data.lyrics.** { *; }
-keep interface com.example.data.metadata.** { *; }
-keep interface com.example.data.lyrics.** { *; }

# Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.db.** { *; }

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# App widgets
-keep class com.example.widget.** { *; }

# ONNX Runtime Android JNI bindings
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
