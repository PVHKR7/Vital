# Vital release keep rules (Google Sign-In, Firestore, kotlinx.serialization, AI JSON).

# Firebase / Google Play Services
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**

# Firestore model mapping uses reflection on Map/List field shapes we build manually —
# keep data classes under data/ and domain/ai JSON DTOs.
-keep class com.mavik.vital.data.** { *; }
-keep class com.mavik.vital.domain.ai.** { *; }

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# OkHttp / Kotlin
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Credential Manager / Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Health Connect
-keep class androidx.health.connect.** { *; }

# Keep LineNumberTable for readable crash stacks in a personal app
-keepattributes SourceFile,LineNumberTable
