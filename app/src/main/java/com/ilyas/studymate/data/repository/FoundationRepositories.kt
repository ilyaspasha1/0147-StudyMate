package com.ilyas.studymate.data.repository

import com.ilyas.studymate.data.local.ActivityLogLocalDataSource
import com.ilyas.studymate.data.local.AssignmentLocalDataSource
import com.ilyas.studymate.data.local.CourseLocalDataSource
import com.ilyas.studymate.data.local.NoteLocalDataSource
import com.ilyas.studymate.data.local.ResourceLocalDataSource
import com.ilyas.studymate.data.local.StudyScheduleLocalDataSource
import com.ilyas.studymate.data.local.UserLocalDataSource
import com.ilyas.studymate.data.remote.HealthDto
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import com.ilyas.studymate.data.remote.StudyMateApiService
import com.ilyas.studymate.domain.model.ActivityLog
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.Assignment
import com.ilyas.studymate.domain.model.Course
import com.ilyas.studymate.domain.model.Note
import com.ilyas.studymate.domain.model.Resource
import com.ilyas.studymate.domain.model.StudySchedule
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.repository.ActivityLogRepository
import com.ilyas.studymate.domain.repository.AssignmentRepository
import com.ilyas.studymate.domain.repository.CourseRepository
import com.ilyas.studymate.domain.repository.NoteRepository
import com.ilyas.studymate.domain.repository.ResourceRepository
import com.ilyas.studymate.domain.repository.StudyScheduleRepository
import com.ilyas.studymate.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Connectivity and API health repository used to validate the remote stack without auth flows.
 */
class SystemHealthRepository(
    private val apiService: StudyMateApiService,
    private val errorMapper: RemoteErrorMapper,
    private val connectivityChecker: ConnectivityChecker
) {
    suspend fun checkHealth(): AppResult<HealthDto> {
        if (!connectivityChecker.isOnline()) {
            return AppResult.Error("Device is offline. Cannot reach the StudyMate API.")
        }
        return try {
            errorMapper.mapApiResponse(apiService.checkHealth())
        } catch (throwable: Throwable) {
            errorMapper.mapException(throwable)
        }
    }
}

private fun notImplementedResult(moduleName: String): AppResult.Error =
    AppResult.Error("$moduleName operations will be implemented in a later phase.")

class UserRepositoryImpl(
    private val localDataSource: UserLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper
) : UserRepository {
    override fun observeCurrentUser(): Flow<User?> = localDataSource?.observeCurrentUser() ?: emptyFlow()

    override suspend fun getByLocalId(localId: Long): AppResult<User> {
        val source = localDataSource ?: return notImplementedResult("User")
        return source.getByLocalId(localId)?.let { AppResult.Success(it) }
            ?: AppResult.Error("User not found locally.", code = 404)
    }

    override suspend fun getByEmail(email: String): AppResult<User> {
        val source = localDataSource ?: return notImplementedResult("User")
        return source.getByEmail(email)?.let { AppResult.Success(it) }
            ?: AppResult.Error("User not found locally.", code = 404)
    }

    override suspend fun saveLocal(user: User): AppResult<User> {
        val source = localDataSource ?: return notImplementedResult("User")
        return AppResult.Success(source.upsert(user))
    }

    override suspend fun clearLocalSession(): AppResult<Unit> {
        val source = localDataSource ?: return notImplementedResult("User")
        source.clearCurrentUser()
        return AppResult.Success(Unit)
    }
}

class CourseRepositoryImpl(
    @Suppress("unused") private val localDataSource: CourseLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper,
    @Suppress("unused") private val offlineFirstHelper: OfflineFirstRecordHelper
) : CourseRepository {
    override fun observeAll(userId: Long): Flow<List<Course>> =
        localDataSource?.observeByUser(userId) ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<Course> = notImplementedResult("Course")
    override suspend fun searchLocal(userId: Long, query: String): AppResult<List<Course>> =
        notImplementedResult("Course")
    override suspend fun create(item: Course): AppResult<Course> = notImplementedResult("Course")
    override suspend fun update(item: Course): AppResult<Course> = notImplementedResult("Course")
    override suspend fun delete(localId: Long): AppResult<Unit> = notImplementedResult("Course")
    override suspend fun syncPending(userId: Long): AppResult<Int> = notImplementedResult("Course")
}

class AssignmentRepositoryImpl(
    @Suppress("unused") private val localDataSource: AssignmentLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper,
    @Suppress("unused") private val offlineFirstHelper: OfflineFirstRecordHelper
) : AssignmentRepository {
    override fun observeAll(userId: Long): Flow<List<Assignment>> =
        localDataSource?.observeByUser(userId) ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<Assignment> = notImplementedResult("Assignment")
    override suspend fun searchLocal(userId: Long, query: String): AppResult<List<Assignment>> =
        notImplementedResult("Assignment")
    override suspend fun create(item: Assignment): AppResult<Assignment> = notImplementedResult("Assignment")
    override suspend fun update(item: Assignment): AppResult<Assignment> = notImplementedResult("Assignment")
    override suspend fun delete(localId: Long): AppResult<Unit> = notImplementedResult("Assignment")
    override suspend fun syncPending(userId: Long): AppResult<Int> = notImplementedResult("Assignment")
}

class NoteRepositoryImpl(
    @Suppress("unused") private val localDataSource: NoteLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper,
    @Suppress("unused") private val offlineFirstHelper: OfflineFirstRecordHelper
) : NoteRepository {
    override fun observeAll(userId: Long): Flow<List<Note>> =
        localDataSource?.observeByUser(userId) ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<Note> = notImplementedResult("Note")
    override suspend fun searchLocal(userId: Long, query: String): AppResult<List<Note>> =
        notImplementedResult("Note")
    override suspend fun create(item: Note): AppResult<Note> = notImplementedResult("Note")
    override suspend fun update(item: Note): AppResult<Note> = notImplementedResult("Note")
    override suspend fun delete(localId: Long): AppResult<Unit> = notImplementedResult("Note")
    override suspend fun syncPending(userId: Long): AppResult<Int> = notImplementedResult("Note")
}

class StudyScheduleRepositoryImpl(
    @Suppress("unused") private val localDataSource: StudyScheduleLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper,
    @Suppress("unused") private val offlineFirstHelper: OfflineFirstRecordHelper
) : StudyScheduleRepository {
    override fun observeAll(userId: Long): Flow<List<StudySchedule>> =
        localDataSource?.observeByUser(userId) ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<StudySchedule> =
        notImplementedResult("StudySchedule")
    override suspend fun searchLocal(userId: Long, query: String): AppResult<List<StudySchedule>> =
        notImplementedResult("StudySchedule")
    override suspend fun create(item: StudySchedule): AppResult<StudySchedule> =
        notImplementedResult("StudySchedule")
    override suspend fun update(item: StudySchedule): AppResult<StudySchedule> =
        notImplementedResult("StudySchedule")
    override suspend fun delete(localId: Long): AppResult<Unit> =
        notImplementedResult("StudySchedule")
    override suspend fun syncPending(userId: Long): AppResult<Int> =
        notImplementedResult("StudySchedule")
}

class ResourceRepositoryImpl(
    @Suppress("unused") private val localDataSource: ResourceLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper,
    @Suppress("unused") private val offlineFirstHelper: OfflineFirstRecordHelper
) : ResourceRepository {
    override fun observeAll(userId: Long): Flow<List<Resource>> =
        localDataSource?.observeByUser(userId) ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<Resource> = notImplementedResult("Resource")
    override suspend fun searchLocal(userId: Long, query: String): AppResult<List<Resource>> =
        notImplementedResult("Resource")
    override suspend fun create(item: Resource): AppResult<Resource> = notImplementedResult("Resource")
    override suspend fun update(item: Resource): AppResult<Resource> = notImplementedResult("Resource")
    override suspend fun delete(localId: Long): AppResult<Unit> = notImplementedResult("Resource")
    override suspend fun syncPending(userId: Long): AppResult<Int> = notImplementedResult("Resource")
}

class ActivityLogRepositoryImpl(
    @Suppress("unused") private val localDataSource: ActivityLogLocalDataSource? = null,
    @Suppress("unused") private val apiService: StudyMateApiService,
    @Suppress("unused") private val errorMapper: RemoteErrorMapper
) : ActivityLogRepository {
    override fun observeAll(): Flow<List<ActivityLog>> = localDataSource?.observeAll() ?: emptyFlow()
    override suspend fun getById(localId: Long): AppResult<ActivityLog> =
        notImplementedResult("ActivityLog")
    override suspend fun record(entry: ActivityLog): AppResult<ActivityLog> =
        notImplementedResult("ActivityLog")
}
