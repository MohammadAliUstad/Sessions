package com.yugentech.sessions.stopwatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Home's window on the stopwatch, and which of it or the timer Home shows. */
class StopwatchViewModel(
    private val repository: StopwatchRepository
) : ViewModel() {

    val state: StateFlow<StopwatchState> = repository.state

    val homeMode: StateFlow<HomeMode> = repository.homeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeMode.Pomodoro)

    val settings: StateFlow<StopwatchSettings> = repository.settings

    fun setSettings(options: StopwatchSettings) {
        repository.setSettings(options)
    }

    fun setHomeMode(mode: HomeMode) {
        repository.setHomeMode(mode)
    }

    fun toggle() {
        repository.toggle()
    }

    fun pause() {
        repository.pause()
    }

    fun lap() {
        repository.lap()
    }

    fun discard() {
        repository.discard()
    }

    fun finish(task: String) {
        repository.finish(task)
    }
}
