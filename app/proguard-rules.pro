# Keep kotlinx.serialization generated serializers for PlannerState models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class kr.planner2027.ondevice.model.**$$serializer { *; }
-keepclassmembers class kr.planner2027.ondevice.model.** {
    *** Companion;
}
-keepclasseswithmembers class kr.planner2027.ondevice.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
