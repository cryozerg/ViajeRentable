# --- Viaje Rentable v1.2.0: reglas de minificación (R8) ---
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations

# Modelos de datos (serialización manual / futura extensión)
-keep class com.cryozerg.viajerentable.data.** { *; }
-keep class com.cryozerg.viajerentable.domain.** { *; }

# AdMob / UMP
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.gms.ads.**

# ML Kit / Play Services
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.**

# Corrutinas
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Recursos Compose (mantener constructores de composables)
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**
