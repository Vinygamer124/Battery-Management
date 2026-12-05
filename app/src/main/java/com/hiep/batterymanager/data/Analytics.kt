package com.hiep.batterymanager.data

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class Session(
    val start: Long,
    val end: Long,
    val charging: Boolean,
    val startLevel: Int,
    val endLevel: Int,
    val mah: Float,
    val screenOnMs: Long,
    val screenOffMs: Long,
    val avgTemp: Float,
    val maxTemp: Float,
    val avgMa: Float
)

data class HealthInfo(
    val designMah: Int,
    val observedPercent: Int,
    val neededPercent: Int,
    val fullMah: Float,
    val healthPercent: Float,
    val ready: Boolean,
    val cycles: Float
)

data class ScreenInfo(
    val onMs: Long,
    val offMs: Long,
    val onMah: Float,
    val offMah: Float,
    val onReady: Boolean,
    val offReady: Boolean
) {
    val onRate: Float get() = if (onMs > 0) onMah / (onMs / 3_600_000f) else 0f
    val offRate: Float get() = if (offMs > 0) offMah / (offMs / 3_600_000f) else 0f
}

data class HomeStats(
    val sessionCharging: Boolean,
    val sessionMah: Float,
    val sessionStartLevel: Int,
    val sessionMs: Long,
    val todayChargedMah: Float,
    val todayUsedMah: Float
)

object Analytics {
    const val MAX_GAP_MS = 4L * 3_600_000L
    const val HEALTH_NEEDED_PERCENT = 30
    const val SCREEN_NEEDED_MS = 30L * 60_000L

    /** mAh thay đổi giữa hai mẫu (dương = nạp vào). Ưu tiên CHARGE_COUNTER, dự phòng tích phân dòng điện. */
    fun deltaMah(a: Sample, b: Sample): Float {
        if (a.chargeUah > 0L && b.chargeUah > 0L) {
            return (b.chargeUah - a.chargeUah) / 1000f
        }
        val hours = (b.ts - a.ts) / 3_600_000f
        return (a.currentMa + b.currentMa) / 2f * hours
    }

    fun startOfDay(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun sessions(list: List<Sample>): List<Session> {
        val out = ArrayList<Session>()
        if (list.size < 2) return out
        var startIdx = 0
        for (i in 1..list.size) {
            val boundary = i == list.size ||
                list[i].charging != list[i - 1].charging ||
                list[i].ts - list[i - 1].ts > MAX_GAP_MS
            if (boundary) {
                if (i - startIdx >= 2) out.add(buildSession(list, startIdx, i - 1))
                startIdx = i
            }
        }
        return out
    }

    private fun buildSession(list: List<Sample>, from: Int, to: Int): Session {
        var net = 0f
        var onMs = 0L
        var offMs = 0L
        var tSum = 0f
        var tMax = -100f
        var mSum = 0f
        for (k in from..to) {
            tSum += list[k].tempC
            tMax = max(tMax, list[k].tempC)
            mSum += list[k].currentMa
        }
        for (k in (from + 1)..to) {
            val a = list[k - 1]
            val b = list[k]
            net += deltaMah(a, b)
            val dt = b.ts - a.ts
            if (a.screenOn) onMs += dt else offMs += dt
        }
        val n = to - from + 1
        return Session(
            list[from].ts, list[to].ts, list[from].charging,
            list[from].level, list[to].level, abs(net),
            onMs, offMs, tSum / n, tMax, mSum / n
        )
    }

    fun health(list: List<Sample>, designMah: Int): HealthInfo {
        var sumMah = 0f
        var sumLevel = 0
        var discharged = 0f
        for (s in sessions(list)) {
            val span = abs(s.endLevel - s.startLevel)
            if (!s.charging) discharged += s.mah
            if (span >= 8 && s.mah > 0f) {
                val est = s.mah / span * 100f
                val ok = designMah <= 0 || (est >= designMah * 0.3f && est <= designMah * 1.5f)
                if (ok) {
                    sumMah += s.mah
                    sumLevel += span
                }
            }
        }
        val ready = sumLevel >= HEALTH_NEEDED_PERCENT && sumMah > 0f
        val full = if (sumLevel > 0) sumMah / sumLevel * 100f else 0f
        val pct = if (ready && designMah > 0) min(100f, full / designMah * 100f) else 0f
        val cycles = if (designMah > 0) discharged / designMah else 0f
        return HealthInfo(designMah, sumLevel, HEALTH_NEEDED_PERCENT, full, pct, ready, cycles)
    }

    fun screen(list: List<Sample>): ScreenInfo {
        var onMs = 0L
        var offMs = 0L
        var onMah = 0f
        var offMah = 0f
        for (i in 1 until list.size) {
            val a = list[i - 1]
            val b = list[i]
            val dt = b.ts - a.ts
            if (dt <= 0L || dt > MAX_GAP_MS) continue
            if (a.charging || b.charging) continue
            val used = max(0f, -deltaMah(a, b))
            if (a.screenOn) {
                onMs += dt
                onMah += used
            } else {
                offMs += dt
                offMah += used
            }
        }
        return ScreenInfo(
            onMs, offMs, onMah, offMah,
            onMs >= SCREEN_NEEDED_MS && onMah >= 5f,
            offMs >= SCREEN_NEEDED_MS && offMah >= 5f
        )
    }

    fun homeStats(list: List<Sample>): HomeStats {
        val dayStart = startOfDay()
        var charged = 0f
        var used = 0f
        for (i in 1 until list.size) {
            val a = list[i - 1]
            val b = list[i]
            if (b.ts < dayStart) continue
            if (b.ts - a.ts > MAX_GAP_MS || a.charging != b.charging) continue
            val d = deltaMah(a, b)
            if (b.charging) charged += max(0f, d) else used += max(0f, -d)
        }
        var sCharging = false
        var sMah = 0f
        var sStart = list.firstOrNull()?.level ?: 0
        var sMs = 0L
        if (list.size >= 2) {
            var start = list.size - 1
            while (start > 0 &&
                list[start - 1].charging == list[start].charging &&
                list[start].ts - list[start - 1].ts <= MAX_GAP_MS
            ) start--
            val last = list.last()
            sCharging = last.charging
            sStart = list[start].level
            sMs = last.ts - list[start].ts
            var net = 0f
            for (i in (start + 1) until list.size) net += deltaMah(list[i - 1], list[i])
            sMah = abs(net)
        }
        return HomeStats(sCharging, sMah, sStart, sMs, charged, used)
    }
}
