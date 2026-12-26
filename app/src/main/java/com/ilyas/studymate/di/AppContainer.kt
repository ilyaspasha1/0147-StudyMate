package com.ilyas.studymate.di

import android.content.Context
import com.ilyas.studymate.BuildConfig
import com.ilyas.studymate.data.local.StudyMateDatabaseHelper

/**
 * Manual dependency container for StudyMate.
 * Expanded with SQLite, networking, and repository instances across foundation milestones.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val apiBaseUrl: String = BuildConfig.API_BASE_URL
    val databaseHelper: StudyMateDatabaseHelper by lazy {
        StudyMateDatabaseHelper(appContext)
    }
}
