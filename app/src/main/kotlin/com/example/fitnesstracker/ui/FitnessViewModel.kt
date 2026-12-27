package com.example.fitnesstracker.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.health.HealthConnectAvailability
import com.example.fitnesstracker.data.local.AppearancePreferences
import com.example.fitnesstracker.data.local.BackgroundConfig
import com.example.fitnesstracker.data.local.DailyGoals
import com.example.fitnesstracker.data.local.DailyStatsEntity
import com.example.fitnesstracker.data.local.GoalsPreferences
import com.example.fitnesstracker.data.repository.FitnessRepository
import com.example.fitnesstracker.data.repository.SyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import kotlin.math.roundToInt

data class FitnessUiState(
    val today: DailyStatsEntity? = null,
    val history: List<DailyStatsEntity> = emptyList(),
    val goals: DailyGoals = DailyGoals(),
    val background: BackgroundConfig = BackgroundConfig(),
    val availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false
)

private data class ControlState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false
)

class FitnessViewModel(
    private val repository: FitnessRepository,
    private val goalsPreferences: GoalsPreferences,
    private val appearancePreferences: AppearancePreferences
) : ViewModel() {

    private val controlState = MutableStateFlow(
        ControlState(availability = repository.healthConnect.availability())
    )

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val requiredPermissions: Set<String>
        get() = repository.healthConnect.requiredPermissions

    val uiState: StateFlow<FitnessUiState> = combine(
        repository.observeToday(),
        repository.observeHistory(),
        goalsPreferences.goals,
        appearancePreferences.background,
        controlState
    ) { today, history, goals, background, control ->
        FitnessUiState(
            today = today,
            history = history,
            goals = goals,
            background = background,
            availability = control.availability,
            hasPermissions = control.hasPermissions,
            isSyncing = control.isSyncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FitnessUiState(
            goals = goalsPreferences.goals.value,
            background = appearancePreferences.background.value,
            availability = repository.healthConnect.availability()
        )
    )

    init {
        refreshPermissionsState()
    }

    fun updateGoals(
        stepGoal: Long,
        heartPointsGoal: Double,
        stretchHeartPointsGoal: Double?
    ) {
        goalsPreferences.saveGoals(stepGoal, heartPointsGoal, stretchHeartPointsGoal)
    }

    fun saveBackground(
        imagePath: String,
        scale: Float,
        offsetXFraction: Float,
        offsetYFraction: Float
    ) {
        appearancePreferences.saveBackground(imagePath, scale, offsetXFraction, offsetYFraction)
        _toastEvents.tryEmit("Background updated")
    }

    fun discardTempBackground(imagePath: String) {
        appearancePreferences.deleteTempImage(imagePath)
    }

    fun clearBackground() {
        appearancePreferences.clearBackground()
        _toastEvents.tryEmit("Background cleared")
    }

    fun copyPickedBackground(sourceUri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                appearancePreferences.copyPickedImageToInternal(sourceUri)
            }
            if (path != null) {
                onReady(path)
            } else {
                _toastEvents.tryEmit("Couldn't load selected image")
            }
        }
    }

    fun exportHistoryCsv(contentResolver: ContentResolver, destinationUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (count, csv) = repository.buildHistoryCsv()
                    contentResolver.openOutputStream(destinationUri)?.bufferedWriter()?.use {
                        it.write(csv)
                    } ?: error("Unable to open destination file")
                    count
                }
            }
            result.onSuccess { count ->
                _toastEvents.tryEmit("Exported $count ${if (count == 1) "day" else "days"} to CSV")
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Failed to export history")
            }
        }
    }

    fun refreshPermissionsState() {
        viewModelScope.launch {
            val availability = repository.healthConnect.availability()
            val hasPerms = if (availability == HealthConnectAvailability.AVAILABLE) {
                runCatching { repository.healthConnect.hasPermissions() }.getOrDefault(false)
            } else {
                false
            }
            controlState.update {
                it.copy(
                    availability = availability,
                    hasPermissions = hasPerms
                )
            }
        }
    }

    fun onPermissionsResult(granted: Set<String>) {
        val allGranted = granted.containsAll(requiredPermissions)
        controlState.update { it.copy(hasPermissions = allGranted) }
        if (allGranted) {
            syncNow(showToast = true)
        } else {
            _toastEvents.tryEmit("Steps permission is required to sync")
        }
    }

    fun syncNow(showToast: Boolean = true) {
        if (controlState.value.isSyncing) return
        viewModelScope.launch {
            controlState.update { it.copy(isSyncing = true) }
            val result = repository.syncDate(LocalDate.now())
            val toastMessage = when (result) {
                is SyncResult.Success -> {
                    val steps = NumberFormat.getIntegerInstance().format(result.stats.steps)
                    val hp = result.stats.heartPoints.roundToInt()
                    "Synced $steps steps · $hp HP"
                }
                SyncResult.PermissionRequired -> "Steps permission is required to sync"
                is SyncResult.Unavailable -> when (result.availability) {
                    HealthConnectAvailability.UPDATE_REQUIRED ->
                        "Please update Health Connect to sync"
                    else -> "Health Connect is unavailable"
                }
                is SyncResult.Error -> result.message
            }
            val hasPerms = result !is SyncResult.PermissionRequired &&
                result !is SyncResult.Unavailable
            controlState.update {
                it.copy(
                    isSyncing = false,
                    hasPermissions = hasPerms
                )
            }
            if (showToast) {
                _toastEvents.tryEmit(toastMessage)
            }
        }
    }

    companion object {
        fun factory(
            repository: FitnessRepository,
            goalsPreferences: GoalsPreferences,
            appearancePreferences: AppearancePreferences
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FitnessViewModel(repository, goalsPreferences, appearancePreferences) as T
            }
    }
}
