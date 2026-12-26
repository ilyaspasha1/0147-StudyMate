package com.ilyas.studymate.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Native Android SQLiteOpenHelper managing StudyMate's local database lifecycle.
 */
class StudyMateDatabaseHelper(
    context: Context,
    databaseName: String = StudyMateDatabaseContract.DATABASE_NAME
) : SQLiteOpenHelper(
    context,
    databaseName,
    null,
    StudyMateDatabaseContract.DATABASE_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        StudyMateDatabaseContract.CREATE_TABLE_STATEMENTS.forEach(db::execSQL)
        StudyMateDatabaseContract.CREATE_INDEX_STATEMENTS.forEach(db::execSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Incremental, non-destructive schema migration scaffold.
        for (version in (oldVersion + 1)..newVersion) {
            applyMigration(db, version)
        }
    }

    private fun applyMigration(db: SQLiteDatabase, targetVersion: Int) {
        when (targetVersion) {
            // Version 1 is the initial baseline schema created in onCreate().
            else -> Unit
        }
    }

    fun <T> inTransaction(writable: Boolean = true, block: (SQLiteDatabase) -> T): T {
        val db = if (writable) writableDatabase else readableDatabase
        db.beginTransaction()
        return try {
            val result = block(db)
            db.setTransactionSuccessful()
            result
        } finally {
            db.endTransaction()
        }
    }
}
