# Keep kotlinx.serialization serializers for Wearable wire protocol
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.mgdevlab.opennutrilens.wear.data.protocol.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mgdevlab.opennutrilens.wear.data.protocol.**$$serializer { *; }
