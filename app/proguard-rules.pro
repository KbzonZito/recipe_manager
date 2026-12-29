# Las rutas de navegación y los respaldos se serializan con kotlinx.serialization
-keepclassmembers @kotlinx.serialization.Serializable class ** { *; }
# jsoup trae referencias opcionales a re2j
-dontwarn com.google.re2j.**
# ML Kit crea sus partes por nombre, con el constructor vacío que R8 creería sin uso
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
