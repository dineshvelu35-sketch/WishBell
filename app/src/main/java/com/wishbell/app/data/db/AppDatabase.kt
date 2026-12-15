package com.wishbell.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [EventEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        private const val DB_NAME = "wishbell.db"

        @Volatile
        private var instance: AppDatabase? = null

        /** Migrations are declared up front (even though v1 has none yet) so
         * future schema changes never force a destructive fallback and wipe
         * a user's saved events. */
        private val MIGRATIONS: Array<Migration> = arrayOf()

        fun get(context: Context, seedScope: CoroutineScope = CoroutineScope(Dispatchers.IO)): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                    .addMigrations(*MIGRATIONS)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedScope.launch {
                                instance?.categoryDao()?.insertAll(DefaultCategories.seed(context.applicationContext))
                            }
                        }
                    })
                    .build()
                    .also { instance = it }
            }
        }

        /** Closes the current singleton and clears it so the next [get] call
         * opens a brand new connection against whatever is now on disk.
         * Used by restore-from-backup, which overwrites the db file out
         * from under any open connection. */
        fun closeAndClearInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        fun dbFileName(): String = DB_NAME
    }
}
