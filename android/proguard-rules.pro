# Keep Hilt/Dagger
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel { *; }

# Keep Room entities
-keep class com.buylater.data.local.entity.** { *; }

# Keep kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.buylater.**$$serializer { *; }
-keepclassmembers class com.buylater.** {
    *** Companion;
}
-keepclasseswithmembers class com.buylater.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Coil
-dontwarn coil.**

# Keep Compose
-dontwarn androidx.compose.**

# Keep data classes (for JSON serialization)
-keep class com.buylater.domain.model.** { *; }