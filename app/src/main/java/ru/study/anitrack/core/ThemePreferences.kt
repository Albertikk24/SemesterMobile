package ru.study.anitrack.core

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Хранит выбор темы в SharedPreferences.
 *
 * Синглтон: все экраны видят один и тот же StateFlow, поэтому переключение
 * темы на главной мгновенно применяется ко всему приложению и переживает
 * перезапуск процесса.
 */
@Singleton
class ThemePreferences @Inject constructor(
    @ApplicationContext context: Context
) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDark = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, true))

    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    fun toggle() = setDark(!_isDark.value)

    fun setDark(value: Boolean) {
        if (_isDark.value == value) return
        _isDark.value = value
        prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()
    }

    private companion object {
        const val PREFS_NAME = "anitrack_ui_settings"
        const val KEY_DARK_THEME = "dark_theme"
    }
}
