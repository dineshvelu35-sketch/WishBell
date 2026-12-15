# WishBell is fully offline; keep rules minimal and safe.
-keepattributes *Annotation*
-keep class com.wishbell.app.data.db.** { *; }
-keep class androidx.room.** { *; }
-dontwarn kotlinx.coroutines.**
