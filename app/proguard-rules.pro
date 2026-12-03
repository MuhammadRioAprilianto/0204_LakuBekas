# Minify dinonaktifkan untuk rilis 1.0 (lihat app/build.gradle.kts).
# Aturan untuk kotlinx.serialization bila suatu saat minify diaktifkan:
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.lakubekas.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.lakubekas.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
