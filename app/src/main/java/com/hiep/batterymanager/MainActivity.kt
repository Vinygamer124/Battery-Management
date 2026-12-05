package com.hiep.batterymanager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hiep.batterymanager.data.Perms
import com.hiep.batterymanager.data.Prefs
import com.hiep.batterymanager.service.MonitorService
import com.hiep.batterymanager.ui.BatteryTheme
import com.hiep.batterymanager.ui.MainScreen
import com.hiep.batterymanager.ui.SetupScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BatteryTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var designMah by remember { mutableIntStateOf(prefs.designMah) }
    var ignoring by remember { mutableStateOf(Perms.isIgnoringOptimizations(ctx)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        ignoring = Perms.isIgnoringOptimizations(ctx)
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // Sau khi setup xong: bật dịch vụ giám sát + xin quyền thông báo (Android 13+)
    LaunchedEffect(designMah) {
        if (designMah > 0) {
            if (prefs.monitorEnabled) MonitorService.start(ctx)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (designMah <= 0) {
        SetupScreen(onDone = { v ->
            prefs.designMah = v
            designMah = v
        })
    } else {
        MainScreen(prefs)
        if (!ignoring) {
            // Bắt buộc: không cho đóng cho tới khi đã tắt tối ưu pin
            AlertDialog(
                onDismissRequest = {},
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
                icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
                title = { Text("Cần tắt tối ưu pin") },
                text = {
                    Text(
                        "Để Battery Manager luôn chạy nền và ghi đầy đủ dữ liệu sạc/xả khi tắt màn hình, " +
                            "bạn cần chọn \"Cho phép\" ở hộp thoại tiếp theo (tắt tối ưu pin cho app này)."
                    )
                },
                confirmButton = {
                    Button(onClick = { Perms.requestIgnore(ctx) }) { Text("Tắt tối ưu pin") }
                }
            )
        }
    }
}
