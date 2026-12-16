package ru.study.anitrack.ui.theme

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import ru.study.anitrack.core.ThemePreferences
import javax.inject.Inject

/**
 * Тонкая обёртка над [ThemePreferences] для экранов: тема живёт
 * в синглтоне SharedPreferences, поэтому все вкладки переключаются синхронно.
 */
@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val preferences: ThemePreferences
) : ViewModel() {

    val isDark: StateFlow<Boolean> = preferences.isDark

    fun toggle() = preferences.toggle()
}
