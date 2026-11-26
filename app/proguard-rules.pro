# Keep kotlinx.serialization models for JSON Backup/Restore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.simplydrawer.app.data.**$$serializer { *; }
-keepclassmembers class com.simplydrawer.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.simplydrawer.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
