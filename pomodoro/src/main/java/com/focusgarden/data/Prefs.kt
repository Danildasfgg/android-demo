package com.focusgarden.data

import android.content.Context
import android.content.SharedPreferences

data class GardenPrefs(
    val leaves: Int = 0,
    val totalLeaves: Int = 0,
    val xp: Int = 0,
    val focusCount: Int = 0,
    val breakCount: Int = 0,
    val totalFocusMin: Int = 0,
    val longestMin: Int = 0,
    val nightFocus: Int = 0,
    val earlyFocus: Int = 0,
    val streakCurrent: Int = 0,
    val streakBest: Int = 0,
    val lastFocusDay: Long = -1,
    val themesTried: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val themeId: String = "lavender",
    val dynamicColor: Boolean = true,
    val darkMode: Int = 0,
    val customHue: Float = 262f,
    val focusMin: Int = 25,
    val shortMin: Int = 5,
    val longMin: Int = 15,
    val rounds: Int = 4,
    val timerPhase: Int = 0,
    val timerRunning: Boolean = false,
    val timerStartedAt: Long = 0,
    val timerRemainingMs: Long = 0,
    val timerRound: Int = 0,
)

class GardenPrefsStore(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("focus_garden", Context.MODE_PRIVATE)

    fun load(): GardenPrefs = GardenPrefs(
        leaves = sp.getInt("leaves", 0),
        totalLeaves = sp.getInt("totalLeaves", 0),
        xp = sp.getInt("xp", 0),
        focusCount = sp.getInt("focusCount", 0),
        breakCount = sp.getInt("breakCount", 0),
        totalFocusMin = sp.getInt("totalFocusMin", 0),
        longestMin = sp.getInt("longestMin", 0),
        nightFocus = sp.getInt("nightFocus", 0),
        earlyFocus = sp.getInt("earlyFocus", 0),
        streakCurrent = sp.getInt("streakCurrent", 0),
        streakBest = sp.getInt("streakBest", 0),
        lastFocusDay = sp.getLong("lastFocusDay", -1L),
        themesTried = sp.getInt("themesTried", 0),
        unlockedAchievements = sp.getStringSet("unlockedAchievements", emptySet()) ?: emptySet(),
        themeId = sp.getString("themeId", "lavender") ?: "lavender",
        dynamicColor = sp.getBoolean("dynamicColor", true),
        darkMode = sp.getInt("darkMode", 0),
        customHue = sp.getFloat("customHue", 262f),
        focusMin = sp.getInt("focusMin", 25),
        shortMin = sp.getInt("shortMin", 5),
        longMin = sp.getInt("longMin", 15),
        rounds = sp.getInt("rounds", 4),
        timerPhase = sp.getInt("timerPhase", 0),
        timerRunning = sp.getBoolean("timerRunning", false),
        timerStartedAt = sp.getLong("timerStartedAt", 0L),
        timerRemainingMs = sp.getLong("timerRemainingMs", 0L),
        timerRound = sp.getInt("timerRound", 0),
    )

    fun save(p: GardenPrefs) {
        sp.edit()
            .putInt("leaves", p.leaves)
            .putInt("totalLeaves", p.totalLeaves)
            .putInt("xp", p.xp)
            .putInt("focusCount", p.focusCount)
            .putInt("breakCount", p.breakCount)
            .putInt("totalFocusMin", p.totalFocusMin)
            .putInt("longestMin", p.longestMin)
            .putInt("nightFocus", p.nightFocus)
            .putInt("earlyFocus", p.earlyFocus)
            .putInt("streakCurrent", p.streakCurrent)
            .putInt("streakBest", p.streakBest)
            .putLong("lastFocusDay", p.lastFocusDay)
            .putInt("themesTried", p.themesTried)
            .putStringSet("unlockedAchievements", p.unlockedAchievements)
            .putString("themeId", p.themeId)
            .putBoolean("dynamicColor", p.dynamicColor)
            .putInt("darkMode", p.darkMode)
            .putFloat("customHue", p.customHue)
            .putInt("focusMin", p.focusMin)
            .putInt("shortMin", p.shortMin)
            .putInt("longMin", p.longMin)
            .putInt("rounds", p.rounds)
            .putInt("timerPhase", p.timerPhase)
            .putBoolean("timerRunning", p.timerRunning)
            .putLong("timerStartedAt", p.timerStartedAt)
            .putLong("timerRemainingMs", p.timerRemainingMs)
            .putInt("timerRound", p.timerRound)
            .apply()
    }
}
