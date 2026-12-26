# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.pomodoro.app.model.**$$serializer { *; }
-keepclassmembers class com.pomodoro.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.pomodoro.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
