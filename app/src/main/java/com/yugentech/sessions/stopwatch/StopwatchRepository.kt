package com.yugentech.sessions.stopwatch

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.sessions.sessions.model.Session
import com.yugentech.sessions.sessions.repository.SessionsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
        val LAP_TARGET = intPreferencesKey("stopwatch_lap_target_minutes")
        val AUTO_LAP = booleanPreferencesKey("stopwatch_auto_lap")
    }

    private val _state = MutableStateFlow(StopwatchState())
    val state: StateFlow<StopwatchState> = _state.asStateFlow()

    val homeMode: Flow<HomeMode> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> HomeMode.entries.firstOrNull { it.name == prefs[Keys.HOME_MODE] } ?: HomeMode.Pomodoro }
        .distinctUntilChanged()

    val settings: StateFlow<StopwatchSettings> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            StopwatchSettings(
                lapTargetMinutes = prefs[Keys.LAP_TARGET] ?: 0,
                autoLap = prefs[Keys.AUTO_LAP] ?: false
            )
        }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, StopwatchSettings())

    private val _effects = MutableSharedFlow<StopwatchEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<StopwatchEffect> = _effects.asSharedFlow()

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

        // While a run is going with a lap target, watch for each lap reaching it; restarted
        // whenever the run starts or stops or the options change
        scope.launch {
            loaded.await()
            combine(_state.map { it.isRunning }.distinctUntilChanged(), settings) { running, options ->
                running to options
            }.collectLatest { (running, options) ->
                if (running && options.hasLapTarget) watchLapTarget(options)
            }
        }
    }

    fun setSettings(options: StopwatchSettings): Job = scope.launch {
        try {
            dataStore.edit { prefs ->
                prefs[Keys.LAP_TARGET] = options.lapTargetMinutes.coerceIn(0, 60)
                prefs[Keys.AUTO_LAP] = options.autoLap
            }
        } catch (e: IOException) {
            Timber.e(e, "Couldn't save the stopwatch options")
        }
    }

    /**
     * Alerts once as each lap passes the target, or with auto-lap starts the next lap exactly at
     * the target. Laps missed while the app was closed are caught up quietly, all at once.
     */
    private suspend fun watchLapTarget(options: StopwatchSettings) {
        val target = options.lapTargetMs
        // A lap already past its target when watching starts (the app reopening) was alerted for
        var alertedLap = _state.value.let { if (it.currentLapMs() >= target) it.laps.size else -1 }
        while (true) {
            val now = System.currentTimeMillis()
            val current = _state.value
            if (!current.isRunning) return
            if (current.currentLapMs(now) >= target) {
                if (options.autoLap) {
                    mutex.withLock {
                        var next = _state.value
                        var added = 0
                        while (next.isRunning && next.currentLapMs(now) >= target && next.laps.size < StopwatchState.MAX_LAPS) {
                            next = next.copy(laps = next.laps + ((next.laps.lastOrNull() ?: 0L) + target))
                            added++
                        }
                        if (added > 0) commit(next)
                        if (added == 1) _effects.tryEmit(StopwatchEffect.LapTargetReached)
                    }
                } else if (alertedLap != current.laps.size) {
                    alertedLap = current.laps.size
                    _effects.tryEmit(StopwatchEffect.LapTargetReached)
                }
            }
            val untilTarget = target - _state.value.currentLapMs(System.currentTimeMillis())
            delay(untilTarget.coerceIn(250L, 1_000L))
        }
    }

    fun start(): Job = update { s, now -> if (s.isRunning) s else s.copy(runningSince = now) }

    fun pause(): Job = update { s, now -> s.paused(now) }

    fun toggle(): Job = update { s, now -> if (s.isRunning) s.paused(now) else s.copy(runningSince = now) }

    /** Closes the current lap; only while running, and not twice within a second. */
    fun lap(): Job = update { s, now ->
        if (!s.isRunning || s.currentLapMs(now) < StopwatchState.MIN_LAP_MS || s.laps.size >= StopwatchState.MAX_LAPS) s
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
            if (next != current) {
                commit(next)
                // The sounds and buzz for starting and stopping, from Home or the notification
                if (!current.isRunning && next.isRunning) _effects.tryEmit(StopwatchEffect.Started)
                if (current.isRunning && !next.isRunning) _effects.tryEmit(StopwatchEffect.Paused)
            }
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
