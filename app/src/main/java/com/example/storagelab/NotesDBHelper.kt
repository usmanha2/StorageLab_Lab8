package com.example.storagelab

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class NoteItem(
    val id: Long,
    val title: String,
    val body: String,
    val createdAt: Long
)

class NotesDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        const val DB_NAME = "notes_sqlite.db"
        const val DB_VERSION = 1

        const val TABLE_NOTES = "notes"
        const val COL_ID = "_id"
        const val COL_TITLE = "title"
        const val COL_BODY = "body"
        const val COL_CREATED_AT = "created_at"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableSql = """
            CREATE TABLE $TABLE_NOTES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT NOT NULL,
                $COL_BODY TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTableSql)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NOTES")
        onCreate(db)
    }

    // CREATE
    fun insertNote(title: String, body: String): Long {
        val values = ContentValues().apply {
            put(COL_TITLE, title)
            put(COL_BODY, body)
            put(COL_CREATED_AT, System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_NOTES, null, values)
    }

    // READ (All or Filtered via Parameterized Query)
    fun getNotes(searchQuery: String = ""): List<NoteItem> {
        val list = mutableListOf<NoteItem>()
        val selection = if (searchQuery.isNotBlank()) "$COL_TITLE LIKE ?" else null
        val selectionArgs = if (searchQuery.isNotBlank()) arrayOf("%$searchQuery%") else null

        readableDatabase.query(
            TABLE_NOTES,
            arrayOf(COL_ID, COL_TITLE, COL_BODY, COL_CREATED_AT),
            selection,
            selectionArgs,
            null,
            null,
            "$COL_ID DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
            val titleIdx = cursor.getColumnIndexOrThrow(COL_TITLE)
            val bodyIdx = cursor.getColumnIndexOrThrow(COL_BODY)
            val timeIdx = cursor.getColumnIndexOrThrow(COL_CREATED_AT)

            while (cursor.moveToNext()) {
                list.add(
                    NoteItem(
                        id = cursor.getLong(idIdx),
                        title = cursor.getString(titleIdx),
                        body = cursor.getString(bodyIdx),
                        createdAt = cursor.getLong(timeIdx)
                    )
                )
            }
        }
        return list
    }

    // UPDATE
    fun updateNoteTitle(id: Long, newTitle: String): Int {
        val values = ContentValues().apply {
            put(COL_TITLE, newTitle)
        }
        return writableDatabase.update(
            TABLE_NOTES,
            values,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    // DELETE
    fun deleteNote(id: Long): Int {
        return writableDatabase.delete(
            TABLE_NOTES,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    // TRANSACTION (Atomic Batch Insert - Modify/Make Phase)
    fun insertBatchWithTransaction(items: List<Pair<String, String>>): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            for ((title, body) in items) {
                val values = ContentValues().apply {
                    put(COL_TITLE, title)
                    put(COL_BODY, body)
                    put(COL_CREATED_AT, System.currentTimeMillis())
                }
                db.insertOrThrow(TABLE_NOTES, null, values)
            }
            db.setTransactionSuccessful()
            true
        } catch (_: Exception) {
            false
        } finally {
            db.endTransaction()
        }
    }
}