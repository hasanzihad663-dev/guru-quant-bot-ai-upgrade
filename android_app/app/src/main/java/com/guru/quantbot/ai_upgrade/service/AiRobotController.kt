package com.guru.quantbot.ai_upgrade.service

import com.guru.quantbot.ai_upgrade.data.SignalDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Shared live state between FloatingAiRobotService and AiPanelActivity.
 */
object AiRobotController {
    private val _isRobotActive = MutableStateFlow(false)
    val isRobotActive: StateFlow<Boolean> = _isRobotActive

    private val _connectionLabel = MutableStateFlow("Server: Not checked")
    val connectionLabel: StateFlow<String> = _connectionLabel

    private val _isOnline = MutableStateFlow(false)
    val isOnline: StateFlow<Boolean> = _isOnline

    private val _latestSignal = MutableStateFlow<SignalDto?>(null)
    val latestSignal: StateFlow<SignalDto?> = _latestSignal

    fun setRobotActive(active: Boolean) {
        _isRobotActive.value = active
    }

    fun setConnectionStatus(online: Boolean, label: String) {
        _isOnline.value = online
        _connectionLabel.value = label
    }

    fun setLatestSignal(signal: SignalDto?) {
        _latestSignal.value = signal
    }
}
