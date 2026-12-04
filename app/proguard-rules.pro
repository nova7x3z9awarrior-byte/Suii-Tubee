## NewPipeExtractor / Rhino JavaScript runtime
# NewPipe uses Rhino's Android-compatible core. These optional JDK integration
# APIs are not present on Android and are not used by the app's Android runtime.
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.mozilla.javascript.engine.**
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-dontwarn org.jsoup.**

## Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.aistudio.newtube.**$$serializer { *; }
-keepclassmembers class com.aistudio.newtube.** {
    *** Companion;
}

## Media3
-dontwarn androidx.media3.**
