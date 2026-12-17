package com.yugentech.sessions.stopwatch

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.sessions.sessions.model.Session
import com.yugentech.sessions.sessions.repository.SessionsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.io.IOException

/**
 * The stopwatch, kept apart from the Pomodoro timer so neither touches the other's logic. Every
 * change is saved straight away (in the timer's DataStore, under its own keys) and refreshes the
 * notification, so a run carries on correctly whether the app is open, closed or restarted.
 *
 * Each action returns its [Job], so the notification's buttons can keep the process alive until
 * the change is saved.
 */
class StopwatchRepository(
    private val dataStore: DataStore<Preferences>,
    private val sessionsRepository: SessionsRepository,
    private val notifier: StopwatchNotifier,
    private val scope: CoroutineScope
) {
    private object Keys {
        val ACCUMULATED = longPreferencesKey("stopwatch_accumulated_ms")
        val RUNNING_SINCE = longPreferencesKey("stopwatch_running_since")
        val LAPS = stringPreferencesKey("stopwatch_laps")
        val HOME_MODE = stringPreferencesKey("home_mode")
    }

    private val _state = MutableStateFlow(StopwatchState())
    val state: StateFlow<StopwatchState> = _state.asStateFlow()

    val homeMode: Flow<HomeMode> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> HomeMode.entries.firstOrNull { it.name == prefs[Keys.HOME_MODE] } ?: HomeMode.Pomodoro }
        .distinctUntilChanged()

    private val mutex = Mutex()
    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch {
            val prefs = try {
                dataStore.data.first()
            } catch (e: IOException) {
                Timber.e(e, "Couldn't read the stopwatch")
                emptyPreferences()
            }
            _state.value = StopwatchState(
                accumulatedMs = prefs[Keys.ACCUMULATED] ?: 0L,
                runningSince = prefs[Keys.RUNNING_SINCE],
                laps = prefs[Keys.LAPS].toLaps()
            )
            loaded.complete(Unit)
            // A run left going when the app last closed gets its notification back
            notifier.show(_state.value)
        }
    }

    fun start(): Job = update { s, now -> if (s.isRunning) s else s.copy(runningSince = now) }

    fun pause(): Job = update { s, now -> s.paused(now) }

    fun toggle(): Job = update { s, now -> if (s.isRunning) s.paused(now) else s.copy(runningSince = now) }

    /** Closes the current question; only while running, and not twice within a second. */
    fun lap(): Job = update { s, now ->
        if (!s.isRunning || s.currentLapMs(now) < StopwatchState.MIN_LAP_MS) s
        else s.copy(laps = s.laps + s.elapsedMs(now))
    }

    fun discard(): Job = update { _, _ -> StopwatchState() }

    /**
     * Logs the run as one session under [task] (a minute or more, as with the timer), then
     * resets. Returns at once; the save happens in the background.
     */
    fun finish(task: String): Job = scope.launch {
        loaded.await()
        mutex.withLock {
            val seconds = (_state.value.elapsedMs() / 1000L).toInt()
            if (seconds * 1000L >= StopwatchState.MIN_LOGGED_MS) {
                val session = Session(
                    duration = seconds,
                    sessionTask = task.ifBlank { DEFAULT_TASK }
                )
                Timber.i("Saving stopwatch session: $session")
                sessionsRepository.saveSession(session)
            }
            commit(StopwatchState())
        }
    }

    fun setHomeMode(mode: HomeMode): Job = scope.launch {
        try {
            dataStore.edit { it[Keys.HOME_MODE] = mode.name }
        } catch (e: IOException) {
            Timber.e(e, "Couldn't save the Home mode")
        }
    }

    private fun update(transform: (StopwatchState, Long) -> StopwatchState): Job = scope.launch {
        loaded.await()
        mutex.withLock {
            val current = _state.value
            val next = transform(current, System.currentTimeMillis())
            if (next != current) commit(next)
        }
    }

    private suspend fun commit(next: StopwatchState) {
        _state.value = next
        notifier.show(next)
        try {
            dataStore.edit { prefs ->
                prefs[Keys.ACCUMULATED] = next.accumulatedMs
                val since = next.runningSince
                if (since != null) prefs[Keys.RUNNING_SINCE] = since else prefs.remove(Keys.RUNNING_SINCE)
                prefs[Keys.LAPS] = next.laps.joinToString(",")
            }
        } catch (e: IOException) {
            Timber.e(e, "Couldn't save the stopwatch")
        }
    }

    private fun StopwatchState.paused(now: Long): StopwatchState =
        if (!isRunning) this else copy(accumulatedMs = elapsedMs(now), runningSince = null)

    private fun String?.toLaps(): List<Long> =
        this?.split(',')?.mapNotNull { it.trim().toLongOrNull() }.orEmpty()

    private companion object {
        // The same name the timer logs an unnamed session under
        const val DEFAULT_TASK = "Focus Session"
    }
}
