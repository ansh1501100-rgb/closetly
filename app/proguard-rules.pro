# Closetly ProGuard / R8 rules
-keepclassmembers class * {
    @androidx.room.ColumnInfo <fields>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keep class com.closetly.app.data.** { *; }
-keep class com.closetly.app.domain.** { *; }
-keep class com.closetly.app.core.network.** { *; }
-keep class com.closetly.app.core.util.ClosetlyExportPayload { *; }
-keep class com.closetly.app.core.util.CoarsePaletteResult { *; }
