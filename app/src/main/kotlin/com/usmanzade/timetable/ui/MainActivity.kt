package com.usmanzade.timetable.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.usmanzade.timetable.Graph

class MainActivity : ComponentActivity() {
    private val requestedTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Graph.init(this)
        if (savedInstanceState == null) requestTab(intent)

        setContent {
            AppRoot(
                requestedTab = requestedTab.value,
                onTabHandled = { requestedTab.value = null },
                onDarkChanged = { dark ->
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ) { dark },
                        navigationBarStyle = SystemBarStyle.auto(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ) { dark },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestTab(intent)
    }

    private fun requestTab(intent: Intent) {
        val subjectKey = intent.getStringExtra(EXTRA_SUBJECT)
        if (Graph.settings.favorites.value.any { it.key == subjectKey }) {
            Graph.settings.setActive(subjectKey)
            requestedTab.value = AppTab.SCHEDULE.ordinal
        }
        if (intent.hasExtra(EXTRA_TAB)) requestedTab.value = intent.getIntExtra(EXTRA_TAB, AppTab.SCHEDULE.ordinal)
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_SUBJECT = "subject"
    }
}
