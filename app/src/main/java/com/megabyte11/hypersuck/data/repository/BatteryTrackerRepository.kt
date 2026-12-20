package com.megabyte11.hypersuck.data.repository

import android.content.Context
import com.megabyte11.hypersuck.core.shizuku.ShizukuShellClient
import com.megabyte11.hypersuck.domain.model.BatteryCycleRecord
import com.megabyte11.hypersuck.domain.model.BatteryStepRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

data class BatteryRefreshResult(
    val cycles: List<BatteryCycleRecord>,
    val currentBatteryPct: Int,
    val isCurrentlyPlugged: Boolean,
    val errorMessage: String? = null
)

/**
 * 100% on-demand battery cycle & 10% SOT drop tracker.
 * ZERO Services, ZERO BroadcastReceivers, ZERO WorkManager, ZERO background footprint.
 * Reads native `dumpsys batterystats --history` via Shizuku only when the user opens the screen.
 */
class BatteryTrackerRepository(
    private val context: Context,
    private val shell: ShizukuShellClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val storageFile: File
        get() = File(context.filesDir, "battery_cycles_v1.json")

    suspend fun loadSavedCycles(): List<BatteryCycleRecord> = withContext(Dispatchers.IO) {
        readCyclesFromDisk()
    }

    suspend fun deleteCycle(cycleId: String): List<BatteryCycleRecord> = withContext(Dispatchers.IO) {
        val updated = readCyclesFromDisk().filterNot { it.id == cycleId }
        writeCyclesToDisk(updated)
        updated
    }

    suspend fun clearAllCycles(): List<BatteryCycleRecord> = withContext(Dispatchers.IO) {
        writeCyclesToDisk(emptyList())
        emptyList()
    }

    suspend fun refreshCyclesFromSystem(): BatteryRefreshResult = withContext(Dispatchers.IO) {
        val saved = readCyclesFromDisk()

        // Step 1: fast (<0.5s) read of current battery state + batterystats monotonic cursor NEXT
        val probeCmd = """
            echo "<<<BAT>>>"
            dumpsys battery 2>/dev/null | grep -E 'level:|AC powered:|USB powered:|Wireless powered:|Dock powered:'
            echo "<<<NEXT>>>"
            dumpsys batterystats --history --history-start 999999999999999 2>/dev/null | grep -m1 'NEXT:'
        """.trimIndent()
        val probeRes = shell.exec(probeCmd)
        if (!probeRes.isSuccess && probeRes.stdout.isBlank()) {
            return@withContext BatteryRefreshResult(
                cycles = saved,
                currentBatteryPct = 0,
                isCurrentlyPlugged = false,
                errorMessage = probeRes.stderr.ifBlank { "batterystats unavailable" }
            )
        }

        var currentPct = 0
        var isPlugged = false
        var nextCursor = -1L
        var section = ""

        probeRes.stdout.lineSequence().forEach { raw ->
            val line = raw.trim()
            when (line) {
                "<<<BAT>>>" -> section = "B"
                "<<<NEXT>>>" -> section = "N"
                else -> if (section == "B") {
                    when {
                        line.startsWith("level:") ->
                            currentPct = line.substringAfter("level:").trim().toIntOrNull() ?: currentPct
                        line.contains("powered: true") -> isPlugged = true
                    }
                } else if (section == "N") {
                    NEXT_REGEX.find(line)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
                        nextCursor = it
                    }
                }
            }
        }

        // Step 2: compute 36h window in 64-bit Kotlin (avoids Android mksh 32-bit int overflow!)
        val startOffset = if (nextCursor > WINDOW_36H_MS) nextCursor - WINDOW_36H_MS else 0L
        val histCmd = """
            dumpsys -t 20 batterystats --history --history-start $startOffset 2>/dev/null | awk '
              /Current proc-state map/ { exit }
              /TIME:|RESET:|START|status=|plug=|\+plugged|-plugged|\+charging|-charging/ { print; next }
              /(^| )\+screen( |$)|(^| )-screen( |$)/ { print; next }
              ${'$'}1 ~ /^[0-9][0-9]-[0-9][0-9]${'$'}/ && ${'$'}3 ~ /^[0-9][0-9][0-9]${'$'}/ {
                if (${'$'}3 != prev) { prev = ${'$'}3; print }
              }
            '
        """.trimIndent()
        val histRes = shell.exec(histCmd)
        val parsed = if (histRes.stdout.isNotBlank()) {
            parseHistoryToCycles(histRes.stdout)
        } else {
            emptyList()
        }

        // Step 3: merge freshly parsed cycles with locally persisted history (dedupe by startPct + startMs)
        val merged = mergeCycles(saved, parsed)
        writeCyclesToDisk(merged)

        BatteryRefreshResult(
            cycles = merged,
            currentBatteryPct = currentPct,
            isCurrentlyPlugged = isPlugged
        )
    }

    private fun readCyclesFromDisk(): List<BatteryCycleRecord> = runCatching {
        if (!storageFile.exists()) return emptyList()
        val raw = storageFile.readText(Charsets.UTF_8)
        if (raw.isBlank()) return emptyList()
        json.decodeFromString<List<BatteryCycleRecord>>(raw)
    }.getOrDefault(emptyList())

    private fun writeCyclesToDisk(cycles: List<BatteryCycleRecord>) {
        runCatching {
            val trimmed = cycles.sortedByDescending { it.endMs }.take(MAX_SAVED_CYCLES)
            storageFile.writeText(json.encodeToString(trimmed), Charsets.UTF_8)
        }
    }

    private fun mergeCycles(
        saved: List<BatteryCycleRecord>,
        fresh: List<BatteryCycleRecord>
    ): List<BatteryCycleRecord> {
        val result = saved.toMutableList()
        for (incoming in fresh) {
            val idx = result.indexOfFirst { existing ->
                existing.startPct == incoming.startPct &&
                    abs(existing.startMs - incoming.startMs) <= MERGE_MATCH_WINDOW_MS
            }
            if (idx >= 0) {
                val existing = result[idx]
                // Keep the version covering more time / drop
                if (incoming.endMs >= existing.endMs || incoming.dropPct >= existing.dropPct) {
                    result[idx] = incoming.copy(id = existing.id)
                }
            } else {
                result.add(incoming)
            }
        }
        return result.sortedByDescending { it.endMs }.take(MAX_SAVED_CYCLES)
    }

    private data class HistEvent(
        val tsMs: Long,
        val pct: Int,
        val screenOn: Boolean,
        val plugged: Boolean
    )

    internal fun parseHistoryToCycles(rawHistory: String): List<BatteryCycleRecord> {
        val cal = Calendar.getInstance()
        var year = cal.get(Calendar.YEAR)
        var lastMonth = -1
        var screenOn = false
        var plugged = false

        val events = ArrayList<HistEvent>(512)

        for (rawLine in rawHistory.lineSequence()) {
            if (rawLine.contains("Current proc-state map")) break

            val tm = TIME_REGEX.find(rawLine)
            if (tm != null) {
                year = tm.groupValues[1].toIntOrNull() ?: year
                lastMonth = tm.groupValues[2].toIntOrNull() ?: lastMonth
                continue
            }

            val m = LINE_REGEX.find(rawLine) ?: continue
            val month = m.groupValues[1].toIntOrNull() ?: continue
            val day = m.groupValues[2].toIntOrNull() ?: continue
            val hour = m.groupValues[3].toIntOrNull() ?: continue
            val minute = m.groupValues[4].toIntOrNull() ?: continue
            val second = m.groupValues[5].toIntOrNull() ?: continue
            val millis = m.groupValues[6].toIntOrNull() ?: 0
            val pct = (m.groupValues[7].toIntOrNull() ?: continue).coerceIn(0, 100)
            val rest = m.groupValues[8]

            if (lastMonth == 12 && month == 1) year += 1
            lastMonth = month

            cal.clear()
            cal.set(year, month - 1, day, hour, minute, second)
            cal.set(Calendar.MILLISECOND, millis)
            val tsMs = cal.timeInMillis

            val isFullSnapshot = rest.contains("health=") && rest.contains("plug=")
            if (isFullSnapshot) {
                screenOn = SCREEN_ON_REGEX.containsMatchIn(rest)
            } else {
                if (SCREEN_ON_REGEX.containsMatchIn(rest)) screenOn = true
                if (SCREEN_OFF_REGEX.containsMatchIn(rest)) screenOn = false
            }

            val plugMatch = PLUG_REGEX.find(rest)
            if (plugMatch != null) {
                plugged = plugMatch.groupValues[1] != "none"
            }
            if (rest.contains("+plugged")) plugged = true
            if (rest.contains("-plugged")) plugged = false
            val statusMatch = STATUS_REGEX.find(rest)
            if (statusMatch != null) {
                when (statusMatch.groupValues[1]) {
                    "charging", "full" -> plugged = true
                    "discharging" -> if (plugMatch == null) plugged = false
                }
            }

            val last = events.lastOrNull()
            if (last == null || last.pct != pct || last.screenOn != screenOn || last.plugged != plugged) {
                events.add(HistEvent(tsMs, pct, screenOn, plugged))
            }
        }

        if (events.isEmpty()) return emptyList()

        // Segment into discharge cycles; ignore brief cable bounces (<45s and <2% gained)
        val rawCycles = ArrayList<List<HistEvent>>()
        var cur: MutableList<HistEvent>? = null
        var plugStartTs: Long? = null
        var plugStartPct: Int? = null

        for (ev in events) {
            if (!ev.plugged) {
                if (plugStartTs != null) {
                    val plugDur = (ev.tsMs - plugStartTs).coerceAtLeast(0L)
                    val gained = ev.pct - (plugStartPct ?: ev.pct)
                    if (cur != null && (plugDur >= MIN_CHARGE_SPLIT_MS || gained >= 2)) {
                        rawCycles.add(cur)
                        cur = null
                    }
                    plugStartTs = null
                    plugStartPct = null
                }
                if (cur == null) cur = mutableListOf(ev) else cur.add(ev)
            } else {
                if (plugStartTs == null) {
                    plugStartTs = ev.tsMs
                    plugStartPct = ev.pct
                    cur?.add(ev.copy(plugged = false))
                }
            }
        }
        if (cur != null) rawCycles.add(cur)

        val records = ArrayList<BatteryCycleRecord>()
        for (cyc in rawCycles) {
            if (cyc.size < 2) continue
            val startTs = cyc.first().tsMs
            val endTs = cyc.last().tsMs
            val startPct = cyc.first().pct
            val endPct = cyc.last().pct
            val drop = (startPct - endPct).coerceAtLeast(0)
            val totalDurMs = (endTs - startTs).coerceAtLeast(0L)
            if (drop < 1 && totalDurMs < MIN_NOISE_DURATION_MS) continue
            if (totalDurMs < 1_000L) continue

            val lvlOn = LongArray(101)
            val lvlOff = LongArray(101)
            val lvlOnDrop = DoubleArray(101)
            val lvlOffDrop = DoubleArray(101)

            var curLvl = startPct
            var stepOn = 0L
            var stepOff = 0L

            for (i in 1 until cyc.size) {
                val prev = cyc[i - 1]
                val next = cyc[i]
                val dt = (next.tsMs - prev.tsMs).coerceAtLeast(0L)
                // Guard against absurd clock jumps > 24h on a single event gap
                if (dt > MAX_SINGLE_GAP_MS) continue

                if (prev.screenOn) {
                    lvlOn[curLvl] += dt
                    stepOn += dt
                } else {
                    lvlOff[curLvl] += dt
                    stepOff += dt
                }

                if (next.pct < curLvl) {
                    // 8:1 active-to-idle power weighting so brief screen-off blips don't distort idle %/h
                    val wOn = stepOn.toDouble() * ACTIVE_IDLE_POWER_RATIO
                    val wOff = stepOff.toDouble()
                    val wSum = wOn + wOff
                    val onFrac = if (wSum > 0.0) {
                        (wOn / wSum).coerceIn(0.0, 1.0)
                    } else {
                        if (prev.screenOn) 1.0 else 0.0
                    }
                    for (lv in curLvl downTo (next.pct + 1)) {
                        lvlOnDrop[lv] += onFrac
                        lvlOffDrop[lv] += (1.0 - onFrac)
                    }
                    curLvl = next.pct
                    stepOn = 0L
                    stepOff = 0L
                }
            }

            val totalOnMs = lvlOn.sum()
            val totalOffMs = lvlOff.sum()
            val totalOnDrop = lvlOnDrop.sum()
            val totalOffDrop = lvlOffDrop.sum()

            val activeRate = computeRatePerHr(totalOnDrop, totalOnMs)
            val idleRate = computeRatePerHr(totalOffDrop, totalOffMs)
            val avgSotPer10Ms = if (drop >= 1 && totalOnMs > 0L) {
                ((totalOnMs.toDouble() * 10.0) / drop.toDouble()).roundToLong().coerceAtLeast(0L)
            } else {
                0L
            }

            // Build 10% bucket rows from startPct down to endPct, including remaining time at endPct
            val steps = mutableListOf<BatteryStepRow>()
            if (drop >= 1) {
                var hi = startPct
                while (hi > endPct) {
                    val lo = (hi - 10).coerceAtLeast(endPct)
                    val isFinalBucket = lo == endPct
                    var bOn = 0L
                    var bOff = 0L
                    var bOffDrop = 0.0
                    for (lv in hi downTo (lo + 1)) {
                        bOn += lvlOn[lv]
                        bOff += lvlOff[lv]
                        bOffDrop += lvlOffDrop[lv]
                    }
                    if (isFinalBucket) {
                        bOn += lvlOn[endPct]
                        bOff += lvlOff[endPct]
                    }
                    steps.add(
                        BatteryStepRow(
                            fromPct = hi,
                            toPct = lo,
                            screenOnMs = bOn,
                            screenOffMs = bOff,
                            screenOffDropPct = bOffDrop.coerceAtLeast(0.0),
                            idleDrainPerHr = computeRatePerHr(bOffDrop, bOff)
                        )
                    )
                    hi = lo
                }
            }

            val id = "${startTs / 60_000L}_$startPct"
            records.add(
                BatteryCycleRecord(
                    id = id,
                    startMs = startTs,
                    endMs = endTs,
                    startPct = startPct,
                    endPct = endPct,
                    totalScreenOnMs = totalOnMs,
                    totalScreenOffMs = totalOffMs,
                    screenOnDropPct = totalOnDrop.coerceAtLeast(0.0),
                    screenOffDropPct = totalOffDrop.coerceAtLeast(0.0),
                    avgSotPer10PctMs = avgSotPer10Ms,
                    activeDrainPerHr = activeRate,
                    idleDrainPerHr = idleRate,
                    steps = steps
                )
            )
        }

        return records.sortedByDescending { it.endMs }
    }

    private fun computeRatePerHr(dropPct: Double, durationMs: Long): Double? {
        if (durationMs < MIN_RATE_DURATION_MS) return null
        val hours = durationMs.toDouble() / 3_600_000.0
        if (hours <= 0.0) return null
        val rate = dropPct / hours
        if (!rate.isFinite() || rate < 0.0) return null
        return rate
    }

    companion object {
        private const val WINDOW_36H_MS = 36L * 3_600_000L
        private const val MIN_CHARGE_SPLIT_MS = 45_000L
        private const val MIN_NOISE_DURATION_MS = 120_000L
        private const val MIN_RATE_DURATION_MS = 60_000L
        private const val MAX_SINGLE_GAP_MS = 24L * 3_600_000L
        private const val MERGE_MATCH_WINDOW_MS = 120_000L
        private const val MAX_SAVED_CYCLES = 20
        private const val ACTIVE_IDLE_POWER_RATIO = 8.0

        private val NEXT_REGEX = Regex("NEXT:\\s*(\\d+)")
        private val TIME_REGEX = Regex("(?:RESET:)?TIME:\\s*(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})-(\\d{2})")
        private val LINE_REGEX = Regex("^\\s*(\\d{2})-(\\d{2})\\s+(\\d{2}):(\\d{2}):(\\d{2})\\.(\\d{3})\\s+(\\d{3})\\b(.*)$")
        private val SCREEN_ON_REGEX = Regex("(?:^|\\s)\\+screen(?:\\s|$)")
        private val SCREEN_OFF_REGEX = Regex("(?:^|\\s)-screen(?:\\s|$)")
        private val PLUG_REGEX = Regex("\\bplug=(\\S+)")
        private val STATUS_REGEX = Regex("\\bstatus=(\\S+)")
    }
}
