package com.focusgarden.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusgarden.data.AchievementDef
import com.focusgarden.data.Achievements
import com.focusgarden.data.AppDatabase
import com.focusgarden.data.GardenPrefs
import com.focusgarden.data.GardenPrefsStore
import com.focusgarden.data.Leveling
import com.focusgarden.data.SessionEntity
import com.focusgarden.data.ShopCatalog
import com.focusgarden.data.Snapshot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Phase(val title: String, val emoji: String) {
    FOCUS("Фокус", "🍅"),
    SHORT_BREAK("Короткий перерыв", "🍵"),
    LONG_BREAK("Длинный перерыв", "🌴"),
}

data class TimerState(
    val phase: Phase = Phase.FOCUS,
    val running: Boolean = false,
    val startedAt: Long = 0,
    val remainingMs: Long = 0,
    val round: Int = 0,
)

data class UiState(
    val prefs: GardenPrefs = GardenPrefs(),
    val timer: TimerState = TimerState(),
    val sessions: List<SessionEntity> = emptyList(),
    val purchases: Set<String> = emptySet(),
)

class GardenViewModel(app: Application) : AndroidViewModel(app) {
    private val store = GardenPrefsStore(app)
    private val dao = AppDatabase.get(app).dao()

    private val prefsFlow = MutableStateFlow(store.load())
    private val timerFlow = MutableStateFlow(restoreTimer(store.load()))
    val pendingAchievements = MutableStateFlow<List<AchievementDef>>(emptyList())

    val state: StateFlow<UiState> = combine(
        prefsFlow,
        timerFlow,
        dao.observeSessions(),
        dao.observePurchases(),
    ) { p, t, s, pu ->
        UiState(prefs = p, timer = t, sessions = s, purchases = pu.map { it.itemId }.toSet())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    init {
        val t = timerFlow.value
        val p = prefsFlow.value
        if (t.running) {
            val dur = durationFor(p, t.phase)
            if (System.currentTimeMillis() - t.startedAt >= dur) {
                viewModelScope.launch { completePhase() }
            }
        }
    }

    private fun restoreTimer(p: GardenPrefs): TimerState {
        val phase = Phase.entries.getOrElse(p.timerPhase) { Phase.FOCUS }
        return if (p.timerRunning) {
            TimerState(phase, true, p.timerStartedAt, remainingMsFor(p, phase, p.timerStartedAt), p.timerRound)
        } else {
            val remaining = if (p.timerRemainingMs > 0) p.timerRemainingMs else durationFor(p, phase)
            TimerState(phase, false, 0, remaining, p.timerRound)
        }
    }

    private fun durationFor(p: GardenPrefs, phase: Phase): Long =
        (when (phase) {
            Phase.FOCUS -> p.focusMin
            Phase.SHORT_BREAK -> p.shortMin
            Phase.LONG_BREAK -> p.longMin
        }) * 60_000L

    private fun remainingMsFor(p: GardenPrefs, phase: Phase, startedAt: Long): Long {
        val elapsed = System.currentTimeMillis() - startedAt
        return (durationFor(p, phase) - elapsed).coerceAtLeast(0)
    }

    fun remainingMs(): Long {
        val t = timerFlow.value
        return if (t.running) {
            remainingMsFor(prefsFlow.value, t.phase, t.startedAt)
        } else {
            t.remainingMs
        }
    }

    fun tick() {
        val t = timerFlow.value
        if (!t.running) return
        val rem = remainingMs()
        if (rem <= 0) {
            viewModelScope.launch { completePhase() }
        } else {
            timerFlow.value = t.copy(remainingMs = rem)
        }
    }

    fun startPause() {
        val t = timerFlow.value
        val p = prefsFlow.value
        if (t.running) {
            val paused = TimerState(t.phase, false, 0, remainingMs(), t.round)
            timerFlow.value = paused
            persistTimer(paused)
        } else {
            val started = TimerState(t.phase, true, System.currentTimeMillis(), t.remainingMs, t.round)
            timerFlow.value = started
            persistTimer(started)
        }
    }

    fun reset() {
        val t = timerFlow.value
        val p = prefsFlow.value
        val reset = TimerState(t.phase, false, 0, durationFor(p, t.phase), t.round)
        timerFlow.value = reset
        persistTimer(reset)
    }

    fun skip() {
        viewModelScope.launch { advancePhase(reward = false) }
    }

    private suspend fun completePhase() {
        val t = timerFlow.value
        timerFlow.value = t.copy(running = false, remainingMs = 0)
        advancePhase(reward = true)
    }

    private suspend fun advancePhase(reward: Boolean) {
        val t = timerFlow.value
        var p = prefsFlow.value
        if (reward && t.phase == Phase.FOCUS) {
            val minutes = p.focusMin
            val bonus = state.value.purchases.sumOf { ShopCatalog.byId(it)?.bonusPercent ?: 0 }
            val earned = (minutes * (100 + bonus) / 100) + 5
            val today = LocalDate.now().toEpochDay()
            val streak = when (p.lastFocusDay) {
                today -> p.streakCurrent
                today - 1 -> p.streakCurrent + 1
                else -> 1
            }
            val hour = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault()).hour
            p = p.copy(
                leaves = p.leaves + earned,
                totalLeaves = p.totalLeaves + earned,
                xp = p.xp + minutes * 10,
                focusCount = p.focusCount + 1,
                totalFocusMin = p.totalFocusMin + minutes,
                longestMin = maxOf(p.longestMin, minutes),
                nightFocus = p.nightFocus + if (hour >= 23 || hour < 5) 1 else 0,
                earlyFocus = p.earlyFocus + if (hour in 5..7) 1 else 0,
                streakCurrent = streak,
                streakBest = maxOf(p.streakBest, streak),
                lastFocusDay = today,
            )
            dao.insertSession(SessionEntity(startEpochMs = System.currentTimeMillis(), minutes = minutes, phase = Phase.FOCUS.name))
        }
        if (reward && t.phase != Phase.FOCUS) {
            p = p.copy(breakCount = p.breakCount + 1)
        }
        val newRound = if (t.phase == Phase.FOCUS) (t.round + 1) % p.rounds else t.round
        val nextPhase = when (t.phase) {
            Phase.FOCUS -> if (newRound == 0) Phase.LONG_BREAK else Phase.SHORT_BREAK
            else -> Phase.FOCUS
        }
        val next = TimerState(nextPhase, false, 0, durationFor(p, nextPhase), newRound)
        prefsFlow.value = p
        store.save(p)
        timerFlow.value = next
        persistTimer(next)
        if (reward) checkAchievements()
    }

    fun buy(itemId: String) {
        viewModelScope.launch {
            val p = prefsFlow.value
            val item = ShopCatalog.byId(itemId) ?: return@launch
            if (state.value.purchases.contains(itemId) || p.leaves < item.price) return@launch
            dao.insertPurchase(com.focusgarden.data.PurchaseEntity(itemId, System.currentTimeMillis()))
            val updated = p.copy(leaves = p.leaves - item.price)
            prefsFlow.value = updated
            store.save(updated)
            checkAchievements()
        }
    }

    fun setTheme(themeId: String) {
        val p = prefsFlow.value
        if (p.themeId == themeId) return
        val tried = if (p.themeId == "custom") p.themesTried else p.themesTried + 1
        val updated = p.copy(themeId = themeId, themesTried = tried)
        prefsFlow.value = updated
        store.save(updated)
        checkAchievements()
    }

    fun setDynamicColor(value: Boolean) {
        val updated = prefsFlow.value.copy(dynamicColor = value)
        prefsFlow.value = updated
        store.save(updated)
    }

    fun setDarkMode(mode: Int) {
        val updated = prefsFlow.value.copy(darkMode = mode)
        prefsFlow.value = updated
        store.save(updated)
    }

    fun setCustomHue(hue: Float) {
        val updated = prefsFlow.value.copy(customHue = hue)
        prefsFlow.value = updated
        store.save(updated)
    }

    fun setFocusMin(v: Int) = updateSetting { it.copy(focusMin = v) }
    fun setShortMin(v: Int) = updateSetting { it.copy(shortMin = v) }
    fun setLongMin(v: Int) = updateSetting { it.copy(longMin = v) }
    fun setRounds(v: Int) = updateSetting { it.copy(rounds = v) }

    private fun updateSetting(transform: (GardenPrefs) -> GardenPrefs) {
        val updated = transform(prefsFlow.value)
        prefsFlow.value = updated
        store.save(updated)
        val t = timerFlow.value
        if (!t.running) {
            val reset = t.copy(remainingMs = durationFor(updated, t.phase))
            timerFlow.value = reset
            persistTimer(reset)
        }
    }

    fun dismissAchievements() {
        pendingAchievements.value = emptyList()
    }

    private fun checkAchievements() {
        val p = prefsFlow.value
        val purchases = state.value.purchases
        val (level, _) = Leveling.levelInfo(p.xp)
        val snapshot = Snapshot(
            focusCount = p.focusCount,
            totalFocusMin = p.totalFocusMin,
            streakCurrent = p.streakCurrent,
            streakBest = p.streakBest,
            leavesTotal = p.totalLeaves,
            level = level,
            purchasedCount = purchases.size,
            ownedIds = purchases,
            longestMin = p.longestMin,
            nightFocus = p.nightFocus,
            earlyFocus = p.earlyFocus,
            breakCount = p.breakCount,
            themesTried = p.themesTried,
        )
        val unlocked = p.unlockedAchievements
        val newly = Achievements.all.filter { it.progress(snapshot) >= 1f && it.id !in unlocked }
        if (newly.isEmpty()) return
        val updated = p.copy(unlockedAchievements = unlocked + newly.map { it.id }.toSet())
        prefsFlow.value = updated
        store.save(updated)
        pendingAchievements.value = pendingAchievements.value + newly
    }

    private fun persistTimer(t: TimerState) {
        val p = prefsFlow.value.copy(
            timerPhase = t.phase.ordinal,
            timerRunning = t.running,
            timerStartedAt = t.startedAt,
            timerRemainingMs = t.remainingMs,
            timerRound = t.round,
        )
        prefsFlow.value = p
        store.save(p)
    }
}
