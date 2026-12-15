package com.hari.assistant

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.hari.assistant.ui.FollowUpApp
import com.hari.assistant.ui.FollowUpViewModel
import com.hari.assistant.ui.theme.AssistantTheme

class MainActivity : ComponentActivity() {

    private val followUpViewModel: FollowUpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleNavigationIntent(intent)
        setContent {
            AssistantTheme(darkTheme = true) {
                FollowUpApp(viewModel = followUpViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_NAVIGATE_DESTINATION)) {
            DEST_TODAY_TIMETABLE -> followUpViewModel.openTodayDayOrderTimetable()
            DEST_TODOS -> followUpViewModel.openTodosFromNotification()
        }
    }

    companion object {
        const val EXTRA_NAVIGATE_DESTINATION = "extra_navigate_destination"
        const val DEST_TODAY_TIMETABLE = "today_timetable"
        const val DEST_TODOS = "todos"
    }
}
