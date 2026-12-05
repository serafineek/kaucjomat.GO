# Project-specific ProGuard / R8 rules for kaucjomat.GO

# Kotlinx Serialization + DTO modeli Supabase
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.kaucjomat.go.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.kaucjomat.go.data.remote.dto.** { *** Companion; }
-keepclasseswithmembers class com.kaucjomat.go.data.remote.dto.** { kotlinx.serialization.KSerializer serializer(...); }

# Supabase Kotlin SDK & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**

# MapLibre Android SDK
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**

# Zachowaj nazwy plików i numery linii w raportach błędów Google Play
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
