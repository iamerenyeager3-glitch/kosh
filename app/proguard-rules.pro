# Kosh - ProGuard rules
# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Keep Kosh domain model names (used reflectively by Room)
-keepclassmembers class com.kosh.app.data.** { *; }
