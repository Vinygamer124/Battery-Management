package com.hiep.batterymanager.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hiep.batterymanager.MainActivity
import com.hiep.batterymanager.R
import com.hiep.batterymanager.data.BatteryReader
import com.hiep.batterymanager.data.Db
import com.hiep.batterymanager.data.Prefs
import com.hiep.batterymanager.data.Sample
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

class MonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val io: ExecutorService = Executors.newSingleThreadExecutor()
    private lateinit var prefs: Prefs
    private lateinit var db: Db
    private var lastRecord = 0L
    private var lastPrune = 0L

    private val tick = object : Runnable {
        override fun run() {
            record(true, null)
            handler.postDelayed(this, prefs.sampleSeconds * 1000L)
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> record(false, null)
                Intent.ACTION_SCREEN_ON -> record(true, true)
                Intent.ACTION_SCREEN_OFF -> record(true, false)
                else -> record(true, null)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        db = Db.get(this)

        val ch = NotificationChannel(CHANNEL, "Giám sát pin", NotificationManager.IMPORTANCE_LOW)
        ch.setShowBadge(false)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)

        try {
            val n = buildNotification(BatteryReader.read(this))
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, n)
            }
        } catch (e: Exception) {
            stopSelf()
            return
        }

        val f = IntentFilter()
        f.addAction(Intent.ACTION_BATTERY_CHANGED)
        f.addAction(Intent.ACTION_SCREEN_ON)
        f.addAction(Intent.ACTION_SCREEN_OFF)
        f.addAction(Intent.ACTION_POWER_CONNECTED)
        f.addAction(Intent.ACTION_POWER_DISCONNECTED)
        ContextCompat.registerReceiver(this, receiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)

        running = true
        handler.post(tick)
    }

    private fun record(force: Boolean, screen: Boolean?) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRecord < 10_000L) return
        lastRecord = now
        val s = BatteryReader.read(this, now, screen)
        io.execute {
            try {
                db.insert(s)
                if (now - lastPrune > 6L * 3_600_000L) {
                    lastPrune = now
                    db.prune(now - prefs.keepDays * 86_400_000L)
                }
            } catch (e: Exception) {
            }
        }
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(s))
        } catch (e: Exception) {
        }
    }

    private fun buildNotification(s: Sample): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val dir = if (s.charging) "Sạc" else "Xả"
        val text = "${s.level}% · $dir ${abs(s.currentMa).roundToInt()} mA · " +
            String.format("%.1f", s.tempC) + "°C"
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle("Battery Manager đang giám sát")
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(receiver)
        } catch (e: Exception) {
        }
        io.shutdown()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var running = false
        private const val CHANNEL = "battery_monitor"
        private const val NOTIF_ID = 1001

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, MonitorService::class.java))
            } catch (e: Exception) {
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, MonitorService::class.java))
        }
    }
}
