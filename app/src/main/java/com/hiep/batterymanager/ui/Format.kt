package com.hiep.batterymanager.ui

import android.os.BatteryManager
import com.hiep.batterymanager.data.Sample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

fun fmtF(v: Float, d: Int = 1): String = String.format(Locale.getDefault(), "%." + d + "f", v)

fun fmtN(v: Float): String = String.format(Locale.getDefault(), "%,d", v.roundToInt())

fun fmtDur(ms: Long): String {
    val totalMin = ms / 60_000L
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "${h}g ${m}p" else "${m}p"
}

fun fmtTime(ts: Long): String = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(ts))

fun fmtHours(h: Float): String = if (h >= 100f) fmtN(h) + " giờ" else fmtF(h, 1) + " giờ"

fun statusText(s: Sample): String = when {
    s.status == BatteryManager.BATTERY_STATUS_FULL || (s.charging && s.level >= 100) -> "Đã đầy"
    s.charging && s.status == BatteryManager.BATTERY_STATUS_CHARGING ->
        if (abs(s.currentMa) >= 2000f) "Đang sạc nhanh" else "Đang sạc"
    s.charging -> "Đã cắm sạc"
    else -> "Đang xả pin"
}

fun sourceText(s: Sample): String = when {
    (s.plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "Sạc không dây"
    (s.plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "Sạc cắm tường (AC)"
    (s.plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "Sạc USB"
    s.charging -> "Đang cắm nguồn"
    else -> "Dùng pin"
}

fun tempLabel(c: Float): String = when {
    c < 15f -> "Lạnh"
    c < 35f -> "Bình thường"
    c < 40f -> "Ấm"
    c < 45f -> "Nóng"
    else -> "Quá nóng"
}

fun healthLabel(p: Float): String = when {
    p >= 90f -> "Rất tốt"
    p >= 80f -> "Tốt"
    p >= 70f -> "Khá"
    p >= 60f -> "Đã suy giảm"
    else -> "Suy giảm nhiều"
}
