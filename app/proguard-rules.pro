# kotlinx.serialization: классы моделей читаются по именам полей из файла.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.azizov.hamyon.logic.**$$serializer { *; }
-keepclassmembers class com.azizov.hamyon.logic.** {
    *** Companion;
}
-keepclasseswithmembers class com.azizov.hamyon.logic.** {
    kotlinx.serialization.KSerializer serializer(...);
}
