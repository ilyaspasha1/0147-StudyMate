package com.ilyas.studymate

import android.app.Application
import com.ilyas.studymate.di.AppContainer

class StudyMateApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
