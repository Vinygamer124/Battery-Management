package com.hiep.batterymanager.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hiep.batterymanager.data.Prefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p = Prefs(context)
        if (p.designMah > 0 && p.monitorEnabled) MonitorService.start(context)
    }
}
