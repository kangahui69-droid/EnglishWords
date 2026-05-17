package com.englishwords.util
import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
/** 设置管理器 */
object PreferencesManager {
    private const val PREFS_NAME = "english_words_prefs"
    private const val KEY_DAILY_TARGET = "daily_target"
    private const val KEY_CORRECT_COUNT = "correct_count"
    private const val KEY_WRONG_COUNT = "wrong_count"
    private const val KEY_TOTAL_COUNT = "total_count"
    private const val KEY_LAST_STUDY_DATE = "last_study_date"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_SPEECH_RATE = "speech_rate"
    private const val KEY_AUTO_PRONOUNCE = "auto_pronounce"
    private const val KEY_NOTIFICATIONS = "notifications"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_REMINDER_HOUR = "reminder_hour"
    private const val KEY_REMINDER_MINUTE = "reminder_minute"
    private const val DEFAULT_DAILY_TARGET = 20

    /** 获取今日日期字符串 */
    fun getTodayDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    /** 获取最后学习日期 */
    fun getLastStudyDate(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_STUDY_DATE, "") ?: ""
    }

    /** 设置最后学习日期 */
    fun setLastStudyDate(context: Context, date: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_STUDY_DATE, date).apply()
    }

    /** 检查是否是今天第一次学习 */
    fun isFirstStudyToday(context: Context): Boolean {
        return getLastStudyDate(context) != getTodayDate()
    }

    fun getDailyTarget(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_DAILY_TARGET, DEFAULT_DAILY_TARGET)
    }
    fun setDailyTarget(context: Context, target: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_DAILY_TARGET, target).apply()
    }
    fun getProgress(context: Context): Triple<Int, Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val correct = prefs.getInt(KEY_CORRECT_COUNT, 0)
        val wrong = prefs.getInt(KEY_WRONG_COUNT, 0)
        val total = prefs.getInt(KEY_TOTAL_COUNT, 0)
        return Triple(correct, wrong, total)
    }
    fun setProgress(context: Context, correct: Int, wrong: Int, total: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_CORRECT_COUNT, correct)
            .putInt(KEY_WRONG_COUNT, wrong)
            .putInt(KEY_TOTAL_COUNT, total)
            .apply()
    }
    fun clearProgress(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_CORRECT_COUNT, 0)
            .putInt(KEY_WRONG_COUNT, 0)
            .putInt(KEY_TOTAL_COUNT, 0)
            // 只清空今日ID，保留历史记录和位置
            .putString("today_learned_ids", "")
            .apply()
    }

    /** 清空所有学习记录（包括历史） */
    fun clearAllProgress(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_CORRECT_COUNT, 0)
            .putInt(KEY_WRONG_COUNT, 0)
            .putInt(KEY_TOTAL_COUNT, 0)
            .putString("today_learned_ids", "")
            .putString(KEY_ALL_LEARNED_IDS, "")
            .putInt(KEY_CURRENT_STUDY_WORD_ID, 0)
            .apply()
    }

    // ===== 测试相关 =====
    private const val KEY_TODAY_LEARNED_IDS = "today_learned_ids"
    private const val KEY_ALL_LEARNED_IDS = "all_learned_ids"  // 历史记录
    private const val KEY_TEST_CORRECT = "test_correct"
    private const val KEY_TEST_WRONG = "test_wrong"
    private const val KEY_CURRENT_STUDY_WORD_ID = "current_study_word_id"

    /** 保存今日所学单词ID列表 */
    fun saveTodayLearnedIds(context: Context, ids: List<Int>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TODAY_LEARNED_IDS, ids.joinToString(",")).apply()
    }

    /** 获取今日所学单词ID列表 */
    fun getTodayLearnedIds(context: Context): List<Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val str = prefs.getString(KEY_TODAY_LEARNED_IDS, "") ?: ""
        return if (str.isEmpty()) emptyList() else str.split(",").mapNotNull { it.toIntOrNull() }
    }

    /** 获取历史学习过的单词ID列表 */
    fun getAllLearnedIds(context: Context): List<Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val str = prefs.getString(KEY_ALL_LEARNED_IDS, "") ?: ""
        return if (str.isEmpty()) emptyList() else str.split(",").mapNotNull { it.toIntOrNull() }
    }

    /** 保存历史学习过的单词ID列表 */
    fun saveAllLearnedIds(context: Context, ids: List<Int>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ALL_LEARNED_IDS, ids.joinToString(",")).apply()
    }

    /** 添加学习单词ID（同时保存到今日和历史） */
    fun addTodayLearnedId(context: Context, id: Int) {
        val ids = getTodayLearnedIds(context).toMutableList()
        if (id !in ids) {
            ids.add(id)
            saveTodayLearnedIds(context, ids)
        }
        // 同时保存到历史记录
        val allIds = getAllLearnedIds(context).toMutableList()
        if (id !in allIds) {
            allIds.add(id)
            saveAllLearnedIds(context, allIds)
        }
    }

    /** 删除单个学习单词ID（测试完成后调用） */
    fun removeTodayLearnedId(context: Context, id: Int) {
        val ids = getTodayLearnedIds(context).toMutableList()
        if (id in ids) {
            ids.remove(id)
            saveTodayLearnedIds(context, ids)
        }
    }

    /** 保存当前学习单词ID */
    fun saveCurrentStudyWordId(context: Context, wordId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_CURRENT_STUDY_WORD_ID, wordId).apply()
    }

    /** 获取当前学习单词ID */
    fun getCurrentStudyWordId(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CURRENT_STUDY_WORD_ID, 0)
    }

    /** 获取测试正确数 */
    fun getTestCorrect(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_TEST_CORRECT, 0)
    }

    /** 获取测试错误数 */
    fun getTestWrong(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_TEST_WRONG, 0)
    }

    /** 保存测试结果 */
    fun setTestResult(context: Context, correct: Int, wrong: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_TEST_CORRECT, correct)
            .putInt(KEY_TEST_WRONG, wrong)
            .apply()
    }

    /** 清空测试结果 */
    fun clearTestResult(context: Context) {
        setTestResult(context, 0, 0)
    }

    // ===== 深色模式设置 =====
    fun getDarkMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    // ===== 发音设置 =====
    fun getSoundEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SOUND_ENABLED, true)
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    // ===== 语速设置 =====
    fun getSpeechRate(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_SPEECH_RATE, 0.9f)
    }

    fun setSpeechRate(context: Context, rate: Float) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_SPEECH_RATE, rate).apply()
    }

    // ===== 自动发音设置 =====
    fun getAutoPronounce(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_PRONOUNCE, false)
    }

    fun setAutoPronounce(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_PRONOUNCE, enabled).apply()
    }

    // ===== 学习提醒设置 =====
    fun getNotifications(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_NOTIFICATIONS, true)
    }

    fun setNotifications(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
    }

    // ===== 学习提醒设置 =====
    fun getReminderEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_REMINDER_ENABLED, false)
    }

    fun setReminderEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
    }

    fun getReminderHour(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_REMINDER_HOUR, 9)  // 默认9点
    }

    fun setReminderHour(context: Context, hour: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_REMINDER_HOUR, hour).apply()
    }

    fun getReminderMinute(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_REMINDER_MINUTE, 0)
    }

    fun setReminderMinute(context: Context, minute: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_REMINDER_MINUTE, minute).apply()
    }
}
