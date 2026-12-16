package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MayaProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfile)
}

@Dao
interface MayaMemoryDao {
    @Query("SELECT * FROM memories ORDER BY pinned DESC, createdAtMillis DESC LIMIT 100")
    fun observeMemories(): Flow<List<MemoryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntry)

    @Query("UPDATE memories SET pinned = :pinned, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)
}

@Dao
interface MayaActivityDao {
    @Query("SELECT * FROM activities ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeActivities(): Flow<List<ActivityLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityLogEntry)
}

@Dao
interface MayaMessageDao {
    @Query("SELECT * FROM (SELECT * FROM messages ORDER BY createdAtMillis DESC LIMIT 80) ORDER BY createdAtMillis ASC")
    fun observeRecentMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)
}

@Dao
interface MayaSandboxDao {
    @Query("SELECT * FROM sandbox_work ORDER BY updatedAtMillis DESC LIMIT 50")
    fun observeSandboxItems(): Flow<List<SandboxWorkItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandboxItem(item: SandboxWorkItem): Long

    @Query("UPDATE sandbox_work SET completedIndicesCsv = :csv, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCompletedIndices(id: Long, csv: String, updatedAt: Long)

    @Query("DELETE FROM sandbox_work WHERE id = :id")
    suspend fun deleteSandboxItemById(id: Long)
}

@Dao
interface MayaCustomMoodDao {
    @Query("SELECT * FROM custom_moods ORDER BY createdAtMillis DESC")
    fun observeCustomMoods(): Flow<List<CustomMood>>

    @Query("SELECT * FROM custom_moods")
    suspend fun getMoodsOnce(): List<CustomMood>

    @Query("SELECT COUNT(*) FROM custom_moods")
    suspend fun countMoods(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMood(mood: CustomMood): Long

    @Update
    suspend fun updateMood(mood: CustomMood)

    @Query("DELETE FROM custom_moods WHERE id = :id")
    suspend fun deleteMoodById(id: Long)
}

@Dao
interface MayaDiaryDao {
    @Query("SELECT * FROM daily_diaries ORDER BY dateKey DESC LIMIT 60")
    fun observeDiaries(): Flow<List<DailyDiaryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiary(entry: DailyDiaryEntry)
}

@Dao
interface MayaSpecialDayDao {
    @Query("SELECT * FROM special_days ORDER BY createdAtMillis DESC")
    fun observeSpecialDays(): Flow<List<SpecialDayEntry>>

    @Query("SELECT * FROM special_days")
    suspend fun getSpecialDaysOnce(): List<SpecialDayEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecialDay(day: SpecialDayEntry): Long

    @Query("DELETE FROM special_days WHERE id = :id")
    suspend fun deleteSpecialDay(id: Long)
}

@Database(
    entities = [
        UserProfile::class,
        MemoryEntry::class,
        ActivityLogEntry::class,
        ChatMessage::class,
        SandboxWorkItem::class,
        CustomMood::class,
        DailyDiaryEntry::class,
        SpecialDayEntry::class
    ],
    version = 5,
    exportSchema = false
)
abstract class MayaDatabase : RoomDatabase() {
    abstract fun profileDao(): MayaProfileDao
    abstract fun memoryDao(): MayaMemoryDao
    abstract fun activityDao(): MayaActivityDao
    abstract fun messageDao(): MayaMessageDao
    abstract fun sandboxDao(): MayaSandboxDao
    abstract fun customMoodDao(): MayaCustomMoodDao
    abstract fun diaryDao(): MayaDiaryDao
    abstract fun specialDayDao(): MayaSpecialDayDao

    companion object {
        @Volatile
        private var INSTANCE: MayaDatabase? = null

        fun getInstance(context: Context): MayaDatabase {
            return INSTANCE ?: synchronized(this) {
                @Suppress("DEPRECATION")
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayaDatabase::class.java,
                    "maya_live_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
