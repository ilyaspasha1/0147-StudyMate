package com.ilyas.studymate.domain.repository

import com.ilyas.studymate.domain.model.ActivityLog
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.Assignment
import com.ilyas.studymate.domain.model.Course
import com.ilyas.studymate.domain.model.Note
import com.ilyas.studymate.domain.model.Resource
import com.ilyas.studymate.domain.model.StudySchedule
import com.ilyas.studymate.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Shared offline-first CRUDS contract for the five student modules.
 */
interface SyncableCrudsRepository<T> {
    fun observeAll(userId: Long): Flow<List<T>>
    suspend fun getById(localId: Long): AppResult<T>
    suspend fun searchLocal(userId: Long, query: String): AppResult<List<T>>
    suspend fun create(item: T): AppResult<T>
    suspend fun update(item: T): AppResult<T>
    suspend fun delete(localId: Long): AppResult<Unit>
    suspend fun syncPending(userId: Long): AppResult<Int>
}

interface UserRepository {
    fun observeCurrentUser(): Flow<User?>
    suspend fun getByLocalId(localId: Long): AppResult<User>
    suspend fun getByEmail(email: String): AppResult<User>
    suspend fun saveLocal(user: User): AppResult<User>
    suspend fun clearLocalSession(): AppResult<Unit>
}

interface CourseRepository : SyncableCrudsRepository<Course>

interface AssignmentRepository : SyncableCrudsRepository<Assignment>

interface NoteRepository : SyncableCrudsRepository<Note>

interface StudyScheduleRepository : SyncableCrudsRepository<StudySchedule>

interface ResourceRepository : SyncableCrudsRepository<Resource>

interface ActivityLogRepository {
    fun observeAll(): Flow<List<ActivityLog>>
    suspend fun getById(localId: Long): AppResult<ActivityLog>
    suspend fun record(entry: ActivityLog): AppResult<ActivityLog>
}
