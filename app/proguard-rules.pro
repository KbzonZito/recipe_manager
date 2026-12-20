# Las rutas de navegación y los respaldos se serializan con kotlinx.serialization
-keepclassmembers @kotlinx.serialization.Serializable class ** { *; }
# jsoup trae referencias opcionales a re2j
-dontwarn com.google.re2j.**
