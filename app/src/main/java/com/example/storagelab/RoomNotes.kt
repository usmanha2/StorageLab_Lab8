package com.example.storagelab

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// 1. ENTITY
@Entity(tableName = "room_notes")
data class RoomNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean = false
)

// 2. DAO (Data Access Object)
@Dao
interface RoomNoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: RoomNote): Long

    @Update
    suspend fun update(note: RoomNote): Int

    @Delete
    suspend fun delete(note: RoomNote): Int

    @Query("SELECT * FROM room_notes ORDER BY is_pinned DESC, id DESC")
    fun observeAll(): Flow<List<RoomNote>>

    @Query("SELECT * FROM room_notes WHERE category = :cat ORDER BY id DESC")
    suspend fun getByCategory(cat: String): List<RoomNote>

    @Query("DELETE FROM room_notes")
    suspend fun deleteAll()
}

// 3. DATABASE SINGLETON
@Database(entities = [RoomNote::class], version = 1, exportSchema = false)
abstract class AppRoomDatabase : RoomDatabase() {
    abstract fun noteDao(): RoomNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppRoomDatabase? = null

        fun getInstance(context: Context): AppRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppRoomDatabase::class.java,
                    "storagelab_room.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}