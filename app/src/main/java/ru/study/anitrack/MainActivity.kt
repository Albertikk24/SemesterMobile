package ru.study.anitrack

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import ru.study.anitrack.ui.AniTrackApp
import ru.study.anitrack.ui.theme.AniTrackTheme
import ru.study.anitrack.ui.theme.AppBackground

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Тёмная тема -> светлые иконки в системных барах и прозрачный фон.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            AniTrackTheme {
                AppBackground {
                    AniTrackApp()
                }
            }
        }
    }
}
