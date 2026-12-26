package com.pomodoro.app.service

import com.pomodoro.app.model.TimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object TimerStateHolder {
    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    fun setState(newState: TimerState) {
        _state.value = newState
    }

    fun updateState(transform: (TimerState) -> TimerState) {
        _state.update(transform)
    }
}
