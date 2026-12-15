# Keep kotlinx.serialization DTOs and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.hari.assistant.data.**$$serializer { *; }
-keepclassmembers class com.hari.assistant.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.hari.assistant.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
