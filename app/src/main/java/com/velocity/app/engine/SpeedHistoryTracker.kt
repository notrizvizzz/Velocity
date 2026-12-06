package com.velocity.app.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Maintains a rolling 48-sample history of aggregate download speed (bytes/sec)
 * for the glowing Crystal Speed Sparkline graph.
 */
class SpeedHistoryTracker(private val capacity: Int = 48) {
    private val _samples = MutableStateFlow(List(capacity) { 0L })
    val samples: StateFlow<List<Long>> = _samples.asStateFlow()

    private val _currentTotalSpeed = MutableStateFlow(0L)
    val currentTotalSpeed: StateFlow<Long> = _currentTotalSpeed.asStateFlow()

    @Synchronized
    fun pushSpeed(totalBytesPerSec: Long) {
        val safe = totalBytesPerSec.coerceAtLeast(0L)
        _currentTotalSpeed.value = safe
        val next = _samples.value.toMutableList()
        if (next.size >= capacity) {
            next.removeAt(0)
        }
        next.add(safe)
        _samples.value = next
    }

    @Synchronized
    fun resetIfIdle() {
        _currentTotalSpeed.value = 0L
        pushSpeed(0L)
    }
}
