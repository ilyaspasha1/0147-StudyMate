package com.ilyas.studymate.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.ilyas.studymate.data.local.SqliteSupport.getLongOrNull
import com.ilyas.studymate.data.local.SqliteSupport.getStringOrNull
import com.ilyas.studymate.data.local.StudyMateDatabaseContract.Users
import com.ilyas.studymate.domain.model.AccountStatus
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.model.UserRole
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Native SQLiteOpenHelper-backed cache for the [User] entity.
 * Passwords are never stored locally, and clearing the active session never deletes the row
 * so offline-first foreign keys remain intact.
 */
class SqliteUserLocalDataSource(
    databaseHelper: StudyMateDatabaseHelper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SqliteEntityLocalDataSource(databaseHelper, Users.TABLE_NAME), UserLocalDataSource {

    private val _currentUser = MutableStateFlow<User?>(null)

    override fun observeCurrentUser(): Flow<User?> = _currentUser.asStateFlow()

    override suspend fun getByLocalId(localId: Long): User? = withContext(ioDispatcher) {
        querySingle(
            selection = "${Users.COL_ID} = ?",
            selectionArgs = arrayOf(localId.toString())
        )
    }

    override suspend fun getByServerId(serverId: Long): User? = withContext(ioDispatcher) {
        querySingle(
            selection = "${Users.COL_SERVER_ID} = ?",
            selectionArgs = arrayOf(serverId.toString())
        )
    }

    override suspend fun getByEmail(email: String): User? = withContext(ioDispatcher) {
        querySingle(
            selection = "LOWER(${Users.COL_EMAIL}) = LOWER(?)",
            selectionArgs = arrayOf(email.trim())
        )
    }

    override suspend fun upsert(user: User): User = withContext(ioDispatcher) {
        val saved = databaseHelper.inTransaction(writable = true) { db ->
            val existingLocalId = findExistingLocalId(db, user)
            val values = ContentValues().apply {
                if (user.serverId != null) {
                    put(Users.COL_SERVER_ID, user.serverId)
                } else {
                    putNull(Users.COL_SERVER_ID)
                }
                put(Users.COL_NAME, user.name.trim())
                put(Users.COL_EMAIL, user.email.trim().lowercase())
                put(Users.COL_ROLE, user.role.wireValue)
                put(Users.COL_ACCOUNT_STATUS, user.accountStatus.wireValue)
                put(Users.COL_CREATED_AT, user.createdAt ?: SqliteSupport.currentIsoTimestamp())
                put(Users.COL_UPDATED_AT, user.updatedAt ?: SqliteSupport.currentIsoTimestamp())
            }
            val localId = if (existingLocalId != null) {
                db.update(
                    Users.TABLE_NAME,
                    values,
                    "${Users.COL_ID} = ?",
                    arrayOf(existingLocalId.toString())
                )
                existingLocalId
            } else {
                db.insertOrThrow(Users.TABLE_NAME, null, values)
            }
            user.copy(id = localId, name = user.name.trim(), email = user.email.trim().lowercase())
        }
        _currentUser.value = saved
        saved
    }

    override fun setCurrentUserInMemory(user: User?) {
        _currentUser.value = user
    }

    override suspend fun clearCurrentUser() {
        _currentUser.value = null
    }

    private fun querySingle(selection: String, selectionArgs: Array<String>): User? {
        val db = databaseHelper.readableDatabase
        db.query(
            Users.TABLE_NAME,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    private fun findExistingLocalId(db: SQLiteDatabase, user: User): Long? {
        if (user.serverId != null) {
            db.query(
                Users.TABLE_NAME,
                arrayOf(Users.COL_ID),
                "${Users.COL_SERVER_ID} = ?",
                arrayOf(user.serverId.toString()),
                null,
                null,
                null,
                "1"
            ).use { cursor ->
                if (cursor.moveToFirst()) return cursor.getLong(0)
            }
        }
        db.query(
            Users.TABLE_NAME,
            arrayOf(Users.COL_ID),
            "LOWER(${Users.COL_EMAIL}) = LOWER(?)",
            arrayOf(user.email.trim()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        return null
    }

    private fun Cursor.toUser(): User = User(
        id = getLong(getColumnIndexOrThrow(Users.COL_ID)),
        serverId = getLongOrNull(Users.COL_SERVER_ID),
        name = getString(getColumnIndexOrThrow(Users.COL_NAME)),
        email = getString(getColumnIndexOrThrow(Users.COL_EMAIL)),
        role = UserRole.fromWireValue(getStringOrNull(Users.COL_ROLE)),
        accountStatus = AccountStatus.fromWireValue(getStringOrNull(Users.COL_ACCOUNT_STATUS)),
        createdAt = getStringOrNull(Users.COL_CREATED_AT),
        updatedAt = getStringOrNull(Users.COL_UPDATED_AT)
    )
}
