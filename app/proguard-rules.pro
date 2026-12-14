# HourlyFitness Release R8 / ProGuard Rules

# Preserve Kotlinx Serialization models & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.hourlyfitness.app.model.**$$serializer { *; }
-keepclassmembers class com.hourlyfitness.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.hourlyfitness.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve Android manifest components & Glance widget classes
-keep class com.hourlyfitness.app.HourlyFitnessApp { *; }
-keep class com.hourlyfitness.app.notifications.NotificationActionReceiver { *; }
-keep class com.hourlyfitness.app.widget.** { *; }
