-keepattributes *Annotation*
-dontnote kotlinx.serialization.**
-keepclassmembers class com.example.** {
    @kotlinx.serialization.Serializable *;
}
