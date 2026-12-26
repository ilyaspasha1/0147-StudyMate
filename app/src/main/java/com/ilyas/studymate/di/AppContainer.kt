package com.ilyas.studymate.di

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.ilyas.studymate.BuildConfig
import com.ilyas.studymate.data.local.StudyMateDatabaseHelper
import com.ilyas.studymate.data.remote.ApiConfig
import com.ilyas.studymate.data.remote.NetworkClient
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import com.ilyas.studymate.data.remote.StudyMateApiService
import com.ilyas.studymate.data.repository.ActivityLogRepositoryImpl
import com.ilyas.studymate.data.repository.AndroidConnectivityChecker
import com.ilyas.studymate.data.repository.AssignmentRepositoryImpl
import com.ilyas.studymate.data.repository.ConnectivityChecker
import com.ilyas.studymate.data.repository.CourseRepositoryImpl
import com.ilyas.studymate.data.repository.NoteRepositoryImpl
import com.ilyas.studymate.data.repository.OfflineFirstRecordHelper
import com.ilyas.studymate.data.repository.ResourceRepositoryImpl
import com.ilyas.studymate.data.repository.StudyScheduleRepositoryImpl
import com.ilyas.studymate.data.repository.SystemHealthRepository
import com.ilyas.studymate.data.repository.UserRepositoryImpl
import com.ilyas.studymate.domain.repository.ActivityLogRepository
import com.ilyas.studymate.domain.repository.AssignmentRepository
import com.ilyas.studymate.domain.repository.CourseRepository
import com.ilyas.studymate.domain.repository.NoteRepository
import com.ilyas.studymate.domain.repository.ResourceRepository
import com.ilyas.studymate.domain.repository.StudyScheduleRepository
import com.ilyas.studymate.domain.repository.UserRepository

/**
 * Manual dependency container for StudyMate.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val apiConfig: ApiConfig = ApiConfig(
        baseUrl = BuildConfig.API_BASE_URL,
        enableDebugLogging = BuildConfig.DEBUG
    )

    val apiBaseUrl: String
        get() = apiConfig.normalizedBaseUrl

    val gson: Gson by lazy { GsonBuilder().create() }

    val databaseHelper: StudyMateDatabaseHelper by lazy {
        StudyMateDatabaseHelper(appContext)
    }

    val networkClient: NetworkClient by lazy {
        NetworkClient(apiConfig = apiConfig, gson = gson)
    }

    val apiService: StudyMateApiService by lazy {
        networkClient.createService(StudyMateApiService::class.java)
    }

    val remoteErrorMapper: RemoteErrorMapper by lazy {
        RemoteErrorMapper(gson = gson)
    }

    val connectivityChecker: ConnectivityChecker by lazy {
        AndroidConnectivityChecker(appContext)
    }

    val offlineFirstHelper: OfflineFirstRecordHelper by lazy {
        OfflineFirstRecordHelper(connectivityChecker = connectivityChecker)
    }

    val systemHealthRepository: SystemHealthRepository by lazy {
        SystemHealthRepository(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            connectivityChecker = connectivityChecker
        )
    }

    val userRepository: UserRepository by lazy {
        UserRepositoryImpl(apiService = apiService, errorMapper = remoteErrorMapper)
    }

    val courseRepository: CourseRepository by lazy {
        CourseRepositoryImpl(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            offlineFirstHelper = offlineFirstHelper
        )
    }

    val assignmentRepository: AssignmentRepository by lazy {
        AssignmentRepositoryImpl(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            offlineFirstHelper = offlineFirstHelper
        )
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            offlineFirstHelper = offlineFirstHelper
        )
    }

    val studyScheduleRepository: StudyScheduleRepository by lazy {
        StudyScheduleRepositoryImpl(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            offlineFirstHelper = offlineFirstHelper
        )
    }

    val resourceRepository: ResourceRepository by lazy {
        ResourceRepositoryImpl(
            apiService = apiService,
            errorMapper = remoteErrorMapper,
            offlineFirstHelper = offlineFirstHelper
        )
    }

    val activityLogRepository: ActivityLogRepository by lazy {
        ActivityLogRepositoryImpl(apiService = apiService, errorMapper = remoteErrorMapper)
    }
}
