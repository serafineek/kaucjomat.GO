# Project-specific ProGuard / R8 rules for kaucjomat.GO

# Kotlinx Serialization + DTO i modele lokalne (poland_machines.json / Supabase)
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.kaucjomat.go.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.kaucjomat.go.** { *** Companion; }
-keepclasseswithmembers @kotlinx.serialization.Serializable class com.kaucjomat.go.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.kaucjomat.go.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.kaucjomat.go.data.remote.dto.** { *** Companion; }
-keepclasseswithmembers class com.kaucjomat.go.data.remote.dto.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.kaucjomat.go.data.local.**$$serializer { *; }
-keepclassmembers class com.kaucjomat.go.data.local.** { *** Companion; }
-keepclasseswithmembers class com.kaucjomat.go.data.local.** { kotlinx.serialization.KSerializer serializer(...); }

# Supabase Kotlin SDK & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**

# Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.api.identity.** { *; }
-dontwarn androidx.credentials.**

# Firebase Cloud Messaging
-keep class com.google.firebase.messaging.** { *; }
-dontwarn com.google.firebase.**

# MapLibre Android SDK
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**

# Zachowaj nazwy plików i numery linii w raportach błędów Google Play
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
