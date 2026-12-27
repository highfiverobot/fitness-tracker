package com.example.fitnesstracker.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DailyGoals(
    val stepGoal: Long = DEFAULT_STEP_GOAL,
    val heartPointsGoal: Double = DEFAULT_HEART_POINTS_GOAL,
    val stretchHeartPointsGoal: Double? = null
) {
    companion object {
        const val DEFAULT_STEP_GOAL = 10_000L
        const val DEFAULT_HEART_POINTS_GOAL = 30.0
    }
}

class GoalsPreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _goals = MutableStateFlow(readGoals())
    val goals: StateFlow<DailyGoals> = _goals.asStateFlow()

    private fun readGoals(): DailyGoals {
        val hasStretch = prefs.contains(KEY_STRETCH_HEART_POINTS_GOAL)
        val stretch = if (hasStretch) {
            prefs.getFloat(KEY_STRETCH_HEART_POINTS_GOAL, 0f).toDouble().takeIf { it > 0.0 }
        } else {
            null
        }
        return DailyGoals(
            stepGoal = prefs.getLong(KEY_STEP_GOAL, DailyGoals.DEFAULT_STEP_GOAL).coerceAtLeast(1L),
            heartPointsGoal = prefs.getFloat(
                KEY_HEART_POINTS_GOAL,
                DailyGoals.DEFAULT_HEART_POINTS_GOAL.toFloat()
            ).toDouble().coerceAtLeast(1.0),
            stretchHeartPointsGoal = stretch
        )
    }

    fun saveGoals(
        stepGoal: Long,
        heartPointsGoal: Double,
        stretchHeartPointsGoal: Double? = null
    ) {
        val cleanSteps = stepGoal.coerceAtLeast(1L)
        val cleanPoints = heartPointsGoal.coerceAtLeast(1.0)
        val cleanStretch = stretchHeartPointsGoal?.takeIf { it > 0.0 }

        prefs.edit().apply {
            putLong(KEY_STEP_GOAL, cleanSteps)
            putFloat(KEY_HEART_POINTS_GOAL, cleanPoints.toFloat())
            if (cleanStretch != null) {
                putFloat(KEY_STRETCH_HEART_POINTS_GOAL, cleanStretch.toFloat())
            } else {
                remove(KEY_STRETCH_HEART_POINTS_GOAL)
            }
        }.apply()

        _goals.value = DailyGoals(
            stepGoal = cleanSteps,
            heartPointsGoal = cleanPoints,
            stretchHeartPointsGoal = cleanStretch
        )
    }

    companion object {
        private const val PREFS_NAME = "fitness_tracker_goals"
        private const val KEY_STEP_GOAL = "daily_step_goal"
        private const val KEY_HEART_POINTS_GOAL = "daily_heart_points_goal"
        private const val KEY_STRETCH_HEART_POINTS_GOAL = "daily_stretch_heart_points_goal"
    }
}
