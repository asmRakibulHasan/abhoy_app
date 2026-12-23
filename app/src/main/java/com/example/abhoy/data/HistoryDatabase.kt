package com.example.abhoy.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM events")
    fun events(): Flow<List<HistoryEvent>>

    @Insert
    suspend fun add(event: HistoryEvent): Long

    @Query("UPDATE events SET details = :details WHERE id = :id")
    suspend fun setDetails(id: Long, details: String)

    @Query("UPDATE events SET active = 0 WHERE id = :id")
    suspend fun resolve(id: Long)

    /** Closes shares that were cut off when Android ended the app. */
    @Query("UPDATE events SET active = 0 WHERE type = 'Tracking'")
    suspend fun resolveTracking()

    /** Location sharing has its own end, so it stays as it is. */
    @Query("UPDATE events SET active = 0 WHERE type != 'Tracking'")
    suspend fun resolveAll()
}

@Database(entities = [HistoryEvent::class], version = 1)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
}
