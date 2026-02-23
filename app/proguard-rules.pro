# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /tools/proguard/proguard-android.txt

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Room entities
-keep class com.lifeos.core.database.entity.** { *; }

# Keep ML Kit
-keep class com.google.mlkit.** { *; }

# Keep Compose
-dontwarn androidx.compose.**
