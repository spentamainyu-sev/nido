package id.nido.downloader.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadQueueEntity::class, DownloadHistoryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class NidoDatabase : RoomDatabase() {
    abstract fun queueDao(): QueueDao
    abstract fun historyDao(): HistoryDao

    companion object {
        private const val DB_NAME = "nido_downloader.db"

        fun create(context: Context): NidoDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NidoDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
