package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight instant state persistence (equivalent to localStorage in PWA).
 * Saves active session, tab, selected subject, checking mode, and per-user Gemini API key
 * so backgrounding/switching apps resumes on the exact same screen without reloading.
 */
class SessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveLoggedInUserId(userId: String?) {
        prefs.edit().apply {
            if (userId == null) remove(KEY_USER_ID) else putString(KEY_USER_ID, userId)
        }.apply()
    }

    fun getLoggedInUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun saveActiveTab(tab: AppTab) {
        prefs.edit().putString(KEY_ACTIVE_TAB, tab.name).apply()
    }

    fun getActiveTab(defaultTab: AppTab): AppTab {
        val raw = prefs.getString(KEY_ACTIVE_TAB, null) ?: return defaultTab
        return runCatching { AppTab.valueOf(raw) }.getOrDefault(defaultTab)
    }

    fun saveSelectedSubject(subject: String) {
        prefs.edit().putString(KEY_SUBJECT, subject).apply()
    }

    fun getSelectedSubject(): String =
        prefs.getString(KEY_SUBJECT, PaperSubjects.all.first()) ?: PaperSubjects.all.first()

    fun saveCheckingMode(mode: CheckingMode) {
        prefs.edit().putString(KEY_CHECKING_MODE, mode.name).apply()
    }

    fun getCheckingMode(): CheckingMode {
        val raw = prefs.getString(KEY_CHECKING_MODE, null) ?: return CheckingMode.NORMAL
        return runCatching { CheckingMode.valueOf(raw) }.getOrDefault(CheckingMode.NORMAL)
    }

    fun saveManualQuestionText(userId: String, text: String) {
        prefs.edit().putString(KEY_MANUAL_Q_PREFIX + userId, text).apply()
    }

    fun getManualQuestionText(userId: String): String =
        prefs.getString(KEY_MANUAL_Q_PREFIX + userId, "") ?: ""

    fun saveGeminiApiKey(userId: String, apiKey: String) {
        prefs.edit().putString(KEY_API_PREFIX + userId, apiKey.trim()).apply()
    }

    fun getGeminiApiKey(userId: String): String =
        prefs.getString(KEY_API_PREFIX + userId, "")?.trim() ?: ""

    fun clearGeminiApiKey(userId: String) {
        prefs.edit().remove(KEY_API_PREFIX + userId).apply()
    }

    fun clearSessionOnly() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_ACTIVE_TAB)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "al_ham_nibras_session"
        private const val KEY_USER_ID = "logged_in_user_id"
        private const val KEY_ACTIVE_TAB = "active_tab"
        private const val KEY_SUBJECT = "selected_subject"
        private const val KEY_CHECKING_MODE = "checking_mode"
        private const val KEY_API_PREFIX = "gemini_api_key_"
        private const val KEY_MANUAL_Q_PREFIX = "manual_q_text_"
    }
}
