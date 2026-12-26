package com.ilyas.studymate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ilyas.studymate.ui.navigation.StudyMateNavGraph
import com.ilyas.studymate.ui.theme.StudyMateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as StudyMateApplication).appContainer
        setContent {
            StudyMateTheme {
                StudyMateNavGraph(appContainer = appContainer)
            }
        }
    }
}