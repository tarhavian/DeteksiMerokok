package com.example.smokingdetect

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "events")
data class DetectionEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val source: String,
    val smokingProb: Float,
    val modelName: String,
    val thumbnailPath: String?,
)

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY timestampMillis DESC")
    fun all(): Flow<List<DetectionEvent>>

    @Query("SELECT * FROM events ORDER BY timestampMillis DESC")
    suspend fun snapshot(): List<DetectionEvent>

    @Insert
    suspend fun insert(e: DetectionEvent): Long

    @Delete
    suspend fun delete(e: DetectionEvent)

    @Query("DELETE FROM events")
    suspend fun clear()
}

@Database(entities = [DetectionEvent::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): EventDao
}

/** Holder dependency manual (tanpa Hilt/Dagger). */
class Graph(app: Context) {
    val settings = SettingsRepo(app)
    val db: AppDb = Room.databaseBuilder(app, AppDb::class.java, "smoking.db").build()
    val dao: EventDao = db.dao()
    val classifiers = ClassifierProvider(app)
    val thumbs = ThumbStore(app)
}
