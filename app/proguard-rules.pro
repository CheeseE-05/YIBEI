# Keep kotlinx serialization generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.brewkin.beanbook.**$$serializer { *; }
-keepclassmembers class com.brewkin.beanbook.** { *** Companion; }
-keepclasseswithmembers class com.brewkin.beanbook.** { kotlinx.serialization.KSerializer serializer(...); }

# The ONNX native library looks up Java classes and methods by name.
-keep class ai.onnxruntime.** { *; }
# Preserve enum names stored in backups and preferences.
-keep enum com.brewkin.beanbook.data.** { *; }
