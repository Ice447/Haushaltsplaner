# Keep kotlinx.serialization generated serializers and backup models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class de.haushaltsplaner.app.data.backup.**$$serializer { *; }
-keepclassmembers class de.haushaltsplaner.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class de.haushaltsplaner.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class de.haushaltsplaner.app.data.backup.** { *; }

# Keep Room entity constructors/fields safe
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class de.haushaltsplaner.app.data.db.** { *; }
