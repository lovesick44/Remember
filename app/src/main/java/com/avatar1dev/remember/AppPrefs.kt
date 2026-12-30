package com.avatar1dev.remember

import android.content.Context

object AppPrefs {
    private const val PREFS = "remember_prefs"
    private const val KEY_DYNAMIC = "dynamic_color"
    private const val KEY_VOICE_NAME = "voice_name"
    private const val KEY_VOICE_FEMALE = "voice_female"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_PIP = "pip_enabled"
    private const val KEY_VOICE_CHECKIN = "voice_checkin"
    private const val KEY_SNOOZE_MIN = "snooze_minutes"
    private const val KEY_CARRIED = "trail_carried"

    const val THEME_AUTO = 0
    const val THEME_LIGHT = 1
    const val THEME_DARK = 2

    // Off by default so the Night Call palette shows as designed.
    fun dynamicColor(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DYNAMIC, false)

    fun setDynamicColor(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DYNAMIC, on).apply()
    }

    // 0 = follow the phone, 1 = light, 2 = dark.
    fun themeMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, THEME_AUTO)

    fun setThemeMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, mode).apply()
    }

    // Engine name of the chosen real voice. Empty when the user did not pick one yet.
    fun voiceName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_VOICE_NAME, "") ?: ""

    fun setVoice(context: Context, name: String, female: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_VOICE_NAME, name)
            .putBoolean(KEY_VOICE_FEMALE, female)
            .apply()
    }

    fun voiceFemale(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VOICE_FEMALE, false)

    // Pip the pangolin shows up on the Road and on the call screen.
    fun pipEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PIP, true)

    fun setPipEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PIP, on).apply()
    }

    // After the reminder is spoken, listen for "Done" or "Not yet".
    fun voiceCheckin(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VOICE_CHECKIN, true)

    fun setVoiceCheckin(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_VOICE_CHECKIN, on).apply()
    }

    // Snooze length in minutes. The call screen offers the same value.
    fun snoozeMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SNOOZE_MIN, 10).coerceIn(1, 120)

    fun setSnoozeMinutes(context: Context, minutes: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_SNOOZE_MIN, minutes.coerceIn(1, 120)).apply()
    }
}
