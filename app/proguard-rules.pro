# A widget a WorkManagert használja; az adatbázis-osztályát név szerint példányosítják, az R8 ne vegye ki.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
# A widget koppintás-kezelőjét a Glance név alapján hozza létre.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
