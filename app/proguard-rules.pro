# Umbreon ships no reflection-driven code of its own, so R8 needs almost nothing here.
# Keep line numbers so a crash report from a release build is readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin coroutines' internal service loader entries.
-dontwarn kotlinx.coroutines.**
