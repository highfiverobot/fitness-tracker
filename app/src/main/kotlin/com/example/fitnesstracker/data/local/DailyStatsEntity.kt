package com.example.fitnesstracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_stats")
data class DailyStatsEntity(
    @PrimaryKey
    val date: String,                    // ISO-8601 local date, e.g. "2026-12-26"
    val steps: Long,                     // Total deduplicated steps for the day
    val heartPoints: Double,             // Total Heart Points (sum of all tiers)
    val lastSyncedAt: Long,              // Epoch millis
    val lightHeartPoints: Double = 0.0,  // 70–99 spm (bronze)
    val moderateHeartPoints: Double = 0.0, // 100–129 spm (silver)
    val vigorousHeartPoints: Double = 0.0  // 130+ spm (gold)
)
