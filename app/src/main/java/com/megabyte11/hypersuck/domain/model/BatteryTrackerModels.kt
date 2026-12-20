package com.megabyte11.hypersuck.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BatteryStepRow(
    val fromPct: Int,
    val toPct: Int,
    val screenOnMs: Long,
    val screenOffMs: Long,
    val screenOffDropPct: Double,
    val idleDrainPerHr: Double? = null
)

@Serializable
data class BatteryCycleRecord(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val startPct: Int,
    val endPct: Int,
    val totalScreenOnMs: Long,
    val totalScreenOffMs: Long,
    val screenOnDropPct: Double,
    val screenOffDropPct: Double,
    val avgSotPer10PctMs: Long,
    val activeDrainPerHr: Double? = null,
    val idleDrainPerHr: Double? = null,
    val steps: List<BatteryStepRow> = emptyList()
) {
    val dropPct: Int get() = (startPct - endPct).coerceAtLeast(0)
}

data class BatteryTrackerUiState(
    val isLoading: Boolean = false,
    val isCurrentlyPlugged: Boolean = false,
    val currentBatteryPct: Int = 0,
    val cycles: List<BatteryCycleRecord> = emptyList(),
    val selectedCycleId: String? = null,
    val lastUpdatedMs: Long = 0L,
    val errorMessage: String? = null
)
