package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "emotion_sessions")
data class EmotionSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val dominantEmotion: String,
    val confidence: Float,
    val emotionBreakdown: String, // Happy=80,Neutral=20,etc
    val notes: String = "",
    val recommendations: String = ""
)

@Dao
interface EmotionDao {
    @Query("SELECT * FROM emotion_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<EmotionSession>>

    @Query("SELECT * FROM emotion_sessions ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSessions(limit: Int): Flow<List<EmotionSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: EmotionSession): Long

    @Query("DELETE FROM emotion_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM emotion_sessions")
    suspend fun clearAllSessions()
}

@Database(entities = [EmotionSession::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun emotionDao(): EmotionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "emotion_ai_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class EmotionRepository(private val emotionDao: EmotionDao) {
    val allSessions: Flow<List<EmotionSession>> = emotionDao.getAllSessions()
    
    fun getRecentSessions(limit: Int): Flow<List<EmotionSession>> = 
        emotionDao.getRecentSessions(limit)

    suspend fun insert(session: EmotionSession): Long {
        return emotionDao.insertSession(session)
    }

    suspend fun deleteById(id: Long) {
        emotionDao.deleteSessionById(id)
    }

    suspend fun clearAll() {
        emotionDao.clearAllSessions()
    }
}
