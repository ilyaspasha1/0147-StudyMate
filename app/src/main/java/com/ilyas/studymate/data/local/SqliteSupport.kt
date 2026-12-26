package com.ilyas.studymate.data.local

import android.database.Cursor
import java.time.Instant

/**
 * Shared helpers for native SQLite cursor reading and value conversion.
 */
internal object SqliteSupport {
    fun currentIsoTimestamp(): String = Instant.now().toString()

    fun Boolean.toSqliteInt(): Int = if (this) 1 else 0

    fun Cursor.getStringOrNull(columnName: String): String? {
        val index = getColumnIndexOrThrow(columnName)
        return if (isNull(index)) null else getString(index)
    }

    fun Cursor.getLongOrNull(columnName: String): Long? {
        val index = getColumnIndexOrThrow(columnName)
        return if (isNull(index)) null else getLong(index)
    }

    fun Cursor.getIntOrNull(columnName: String): Int? {
        val index = getColumnIndexOrThrow(columnName)
        return if (isNull(index)) null else getInt(index)
    }

    fun Cursor.getBooleanFromInt(columnName: String): Boolean {
        val index = getColumnIndexOrThrow(columnName)
        return !isNull(index) && getInt(index) != 0
    }
}
