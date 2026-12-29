package id.nido.downloader.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DownloadQueueEntity::class, DownloadHistoryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class NidoDatabase : RoomDatabase() {
    abstract fun queueDao(): QueueDao
    abstract fun historyDao(): HistoryDao

    companion object {
        private const val DB_NAME = "nido_downloader.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE download_history ADD COLUMN advancedOptionsJson TEXT NOT NULL DEFAULT '{}'"
                )
            }
        }

        fun create(context: Context): NidoDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NidoDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
