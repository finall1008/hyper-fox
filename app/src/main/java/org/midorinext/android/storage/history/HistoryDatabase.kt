package org.midorinext.android.storage.history

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Page::class, Visit::class, HistoryRemoval::class],
    version = 5
)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE visits_new (pageUri TEXT NOT NULL, time INTEGER NOT NULL, type TEXT NOT NULL, timestampUsec INTEGER NOT NULL, count INTEGER NOT NULL, PRIMARY KEY(pageUri, timestampUsec, type), FOREIGN KEY(pageUri) REFERENCES pages(uri) ON DELETE CASCADE)")
                db.execSQL("INSERT INTO visits_new SELECT pageUri, time, type, time * 1000, 1 FROM visits")
                db.execSQL("DROP TABLE visits")
                db.execSQL("ALTER TABLE visits_new RENAME TO visits")
                db.execSQL("CREATE TABLE sync_history_removals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, url TEXT, startTime INTEGER NOT NULL, endTime INTEGER NOT NULL)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS sync_revisions")
                db.execSQL("DROP TABLE IF EXISTS sync_local_changes")
                db.execSQL("DROP TABLE IF EXISTS sync_record_index")
            }
        }

        private const val name = "history_db"
        @Volatile private var instance: HistoryDatabase? = null

        fun create(context: Context): HistoryDatabase {
            return instance ?: synchronized(this) {
                Room.databaseBuilder(context, HistoryDatabase::class.java, name)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
