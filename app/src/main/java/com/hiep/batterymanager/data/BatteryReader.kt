package com.hiep.batterymanager.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import kotlin.math.abs

object BatteryReader {

    fun read(ctx: Context, now: Long = System.currentTimeMillis(), screenOverride: Boolean? = null): Sample {
        val app = ctx.applicationContext
        val intent = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = app.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager

        val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val level = if (rawLevel >= 0 && scale > 0) (rawLevel * 100) / scale
        else bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        var mv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        if (mv > 20000) mv /= 1000
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN

        val raw = try {
            bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        } catch (e: Exception) {
            Long.MIN_VALUE
        }
        val unit = Prefs(app).currentUnit
        val mag: Float = if (raw == Long.MIN_VALUE || raw == Int.MIN_VALUE.toLong()) {
            0f
        } else {
            val a = abs(raw).toFloat()
            when (unit) {
                1 -> a / 1000f
                2 -> a
                else -> if (a >= 10000f) a / 1000f else a
            }
        }
        // Dấu của dòng điện không thống nhất giữa các hãng -> suy ra từ trạng thái cắm sạc
        val currentMa = if (plugged != 0) mag else -mag

        val cc = try {
            bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        } catch (e: Exception) {
            Long.MIN_VALUE
        }
        val uah = if (cc == Long.MIN_VALUE || cc <= 0L) -1L else cc

        val screen = screenOverride ?: pm.isInteractive
        return Sample(now, level.coerceIn(0, 100), temp, mv, currentMa, uah, plugged, status, screen)
    }

    /** Thử đọc dung lượng thiết kế từ PowerProfile của hệ thống (có thể không được trên mọi máy). */
    fun detectDesignMah(ctx: Context): Int {
        return try {
            val cls = Class.forName("com.android.internal.os.PowerProfile")
            val obj = cls.getConstructor(Context::class.java).newInstance(ctx.applicationContext)
            val v = cls.getMethod("getBatteryCapacity").invoke(obj) as Double
            v.toInt()
        } catch (e: Throwable) {
            0
        }
    }
}
