package com.hiep.batterymanager.data

/** Một mẫu đo pin tại thời điểm ts. */
data class Sample(
    val ts: Long,
    val level: Int,          // 0..100
    val tempC: Float,
    val voltageMv: Int,
    val currentMa: Float,    // dương = đang nạp vào pin, âm = đang xả
    val chargeUah: Long,     // CHARGE_COUNTER (µAh), -1 nếu máy không hỗ trợ
    val plugged: Int,        // 0 = không cắm
    val status: Int,
    val screenOn: Boolean
) {
    val charging: Boolean get() = plugged != 0
}
