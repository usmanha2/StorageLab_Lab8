package com.example.storagelab

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// 1. PARENT ENTITY
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val folderId: Int = 0,
    @ColumnInfo(name = "folder_name") val folderName: String
)

// 2. CHILD ENTITY WITH FOREIGN KEY (CASCADE DELETE)
@Entity(
    tableName = "folder_tasks",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["folderId"],
            childColumns = ["owner_folder_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["owner_folder_id"])]
)
data class TaskItemEntity(
    @PrimaryKey(autoGenerate = true) val taskId: Int = 0,
    @ColumnInfo(name = "owner_folder_id") val ownerFolderId: Int,
    @ColumnInfo(name = "task_title") val taskTitle: String,
    // Added in Version 2 via MIGRATION_1_2
    @ColumnInfo(name = "priority", defaultValue = "1") val priority: Int = 1
)

// 3. ONE-TO-MANY RELATION POJO
data class FolderWithTasks(
    @Embedded val folder: FolderEntity,
    @Relation(
        parentColumn = "folderId",
        entityColumn = "owner_folder_id"
    )
    val tasks: List<TaskItemEntity>
)

// 4. RELATIONAL DAO
@Dao
interface RelationalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskItemEntity): Long

    @Transaction
    @Query("SELECT * FROM folders ORDER BY folderId DESC")
    fun observeFoldersWithTasks(): Flow<List<FolderWithTasks>>

    @Query("DELETE FROM folders WHERE folderId = :id")
    suspend fun deleteFolderById(id: Int): Int

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()
}

// 5. DATABASE WITH EXPLICIT MIGRATION (v1 -> v2)
@Database(
    entities = [FolderEntity::class, TaskItemEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RelationalRoomDatabase : RoomDatabase() {
    abstract fun relationalDao(): RelationalDao

    companion object {
        @Volatile
        private var INSTANCE: RelationalRoomDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE folder_tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        fun getInstance(context: Context): RelationalRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RelationalRoomDatabase::class.java,
                    "relational_lab.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}