package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [BuildProjectEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun buildProjectDao(): BuildProjectDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE build_projects ADD COLUMN showProgressBar INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN exitConfirm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN pullToRefresh INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN enableDownloads INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN enableUploads INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN splashEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN blockScreenshots INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN desktopMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permInternet INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permCamera INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permAudio INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permLocation INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permVibrate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE build_projects ADD COLUMN permNotifications INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fayl2apk_db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
