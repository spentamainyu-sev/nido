package id.nido.downloader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {
    @Query("SELECT * FROM download_queue ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<DownloadQueueEntity>>

    @Query("SELECT * FROM download_queue WHERE status = :status ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getByStatus(status: String): List<DownloadQueueEntity>

    @Query("SELECT * FROM download_queue WHERE status IN ('QUEUED', 'RUNNING') ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getActiveOrQueued(): List<DownloadQueueEntity>

    @Query("SELECT * FROM download_queue WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadQueueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DownloadQueueEntity>)

    @Query(
        """
        UPDATE download_queue
        SET status = :status, updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE download_queue
        SET progressPercent = :progressPercent,
            speedText = :speedText,
            etaSeconds = :etaSeconds,
            updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: String,
        progressPercent: Float,
        speedText: String,
        etaSeconds: Long,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE download_queue
        SET status = 'COMPLETED',
            progressPercent = 100,
            speedText = '',
            etaSeconds = 0,
            outputUri = :outputUri,
            outputDisplayPath = :outputDisplayPath,
            errorTitle = NULL,
            errorMessage = NULL,
            errorAction = 'NONE',
            errorDetail = NULL,
            updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun markCompleted(
        id: String,
        outputUri: String,
        outputDisplayPath: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE download_queue
        SET status = 'FAILED',
            speedText = '',
            etaSeconds = 0,
            errorTitle = :errorTitle,
            errorMessage = :errorMessage,
            errorAction = :errorAction,
            errorDetail = :errorDetail,
            updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun markFailed(
        id: String,
        errorTitle: String,
        errorMessage: String,
        errorAction: String,
        errorDetail: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE download_queue
        SET status = 'QUEUED',
            speedText = '',
            etaSeconds = 0,
            errorTitle = NULL,
            errorMessage = NULL,
            errorAction = 'NONE',
            errorDetail = NULL,
            updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun resetToQueued(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE download_queue SET status = 'QUEUED', updatedAtEpochMs = :updatedAt WHERE status = 'RUNNING'")
    suspend fun requeueInterrupted(updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM download_queue WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_queue WHERE status IN ('COMPLETED', 'CANCELLED')")
    suspend fun clearFinished()

    @Query("SELECT COUNT(*) FROM download_queue WHERE status IN ('QUEUED', 'RUNNING')")
    fun observePendingCount(): Flow<Int>
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM download_history ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<DownloadHistoryEntity>>

    @Query(
        """
        SELECT * FROM download_history
        WHERE title LIKE '%' || :query || '%'
           OR platform LIKE '%' || :query || '%'
           OR url LIKE '%' || :query || '%'
        ORDER BY createdAtEpochMs DESC
        """
    )
    fun search(query: String): Flow<List<DownloadHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadHistoryEntity)

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_history")
    suspend fun deleteAll()
}
