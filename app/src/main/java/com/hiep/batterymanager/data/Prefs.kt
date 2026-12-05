package com.hiep.batterymanager.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("battery_prefs", Context.MODE_PRIVATE)

    /** Dung lượng pin thiết kế (mAh). 0 = chưa setup. */
    var designMah: Int
        get() = sp.getInt("design_mah", 0)
        set(v) { sp.edit().putInt("design_mah", v).apply() }

    var sampleSeconds: Int
        get() = sp.getInt("sample_seconds", 60)
        set(v) { sp.edit().putInt("sample_seconds", v).apply() }

    var keepDays: Int
        get() = sp.getInt("keep_days", 60)
        set(v) { sp.edit().putInt("keep_days", v).apply() }

    var monitorEnabled: Boolean
        get() = sp.getBoolean("monitor_enabled", true)
        set(v) { sp.edit().putBoolean("monitor_enabled", v).apply() }

    /** 0 = tự động, 1 = máy trả về µA, 2 = máy trả về mA */
    var currentUnit: Int
        get() = sp.getInt("current_unit", 0)
        set(v) { sp.edit().putInt("current_unit", v).apply() }
}
