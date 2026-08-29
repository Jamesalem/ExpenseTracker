# =====================================================================
#  Expense Tracker — R8 / ProGuard rules
#
#  The release build runs with isMinifyEnabled + isShrinkResources. Anything
#  reached only by reflection (serialization, Room, Hilt workers) has to be
#  kept explicitly or it is stripped and fails at runtime, not at build time.
# =====================================================================

# Keep line numbers so Play Console crash reports are readable after
# uploading the mapping file, but hide the original source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod


# --- kotlinx.serialization ----------------------------------------------
# Backup/restore round-trips the whole database through kotlinx.serialization.
# Without these, R8 removes the generated $serializer classes and every export
# fails at runtime with SerializationException.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# Serialized models and their generated serializers.
-keep,includedescriptorclasses class com.jamesalem.expensetracker.data.model.**$$serializer { *; }
-keep class com.jamesalem.expensetracker.data.model.** { *; }
-keep class com.jamesalem.expensetracker.data.backup.** { *; }


# --- Room ----------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep interface com.jamesalem.expensetracker.data.dao.** { *; }
-dontwarn androidx.room.paging.**


# --- Hilt / Dagger -------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$ViewComponentBuilder { *; }


# --- WorkManager ---------------------------------------------------------
# Workers are instantiated reflectively by class name.
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class com.jamesalem.expensetracker.workers.** { *; }


# --- Timber --------------------------------------------------------------
-keep class timber.log.** { *; }
# Strip debug/verbose logging from the release binary entirely.
-assumenosideeffects class timber.log.Timber* {
    public static *** v(...);
    public static *** d(...);
}


# --- Compose -------------------------------------------------------------
-dontwarn androidx.compose.**


# --- Desugaring ----------------------------------------------------------
-dontwarn java.lang.invoke.**
-dontwarn build.IgnoreJava8API
