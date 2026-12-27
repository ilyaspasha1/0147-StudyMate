package com.ilyas.studymate.data.local

import com.ilyas.studymate.domain.model.ActivityLog
import com.ilyas.studymate.domain.model.Assignment
import com.ilyas.studymate.domain.model.Course
import com.ilyas.studymate.domain.model.Note
import com.ilyas.studymate.domain.model.Resource
import com.ilyas.studymate.domain.model.StudySchedule
import com.ilyas.studymate.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Shared base helper for SQLite-backed local data sources to be implemented per feature module.
 */
abstract class SqliteEntityLocalDataSource(
    protected val databaseHelper: StudyMateDatabaseHelper,
    protected val tableName: String
) {
    protected fun countRows(): Long {
        val db = databaseHelper.readableDatabase
        db.rawQuery("SELECT COUNT(*) FROM $tableName", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
    }
}

interface UserLocalDataSource {
    fun observeCurrentUser(): Flow<User?>
    suspend fun getByLocalId(localId: Long): User?
    suspend fun getByServerId(serverId: Long): User?
    suspend fun getByEmail(email: String): User?
    suspend fun upsert(user: User): User
    fun setCurrentUserInMemory(user: User?)
    suspend fun clearCurrentUser()
}

interface SyncableLocalDataSource<T> {
    fun observeByUser(userId: Long): Flow<List<T>>
    suspend fun getByLocalId(localId: Long): T?
    suspend fun search(userId: Long, query: String): List<T>
    suspend fun insert(item: T): T
    suspend fun update(item: T): T
    suspend fun deleteByLocalId(localId: Long): Boolean
    suspend fun getPendingSync(userId: Long): List<T>
}

interface CourseLocalDataSource : SyncableLocalDataSource<Course>

interface AssignmentLocalDataSource : SyncableLocalDataSource<Assignment>

interface NoteLocalDataSource : SyncableLocalDataSource<Note>

interface StudyScheduleLocalDataSource : SyncableLocalDataSource<StudySchedule>

interface ResourceLocalDataSource : SyncableLocalDataSource<Resource>

interface ActivityLogLocalDataSource {
    fun observeAll(): Flow<List<ActivityLog>>
    suspend fun getByLocalId(localId: Long): ActivityLog?
    suspend fun insert(entry: ActivityLog): ActivityLog
}
