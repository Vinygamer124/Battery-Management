@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hiep.batterymanager.data.Db
import com.hiep.batterymanager.data.Perms
import com.hiep.batterymanager.data.Prefs
import com.hiep.batterymanager.service.MonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun <T> ChoiceChips(options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, v) ->
            FilterChip(selected = v == selected, onClick = { onSelect(v) }, label = { Text(label) })
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
fun SettingsScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var design by remember { mutableStateOf(prefs.designMah.toString()) }
    var designMsg by remember { mutableStateOf("") }
    var sampleSec by remember { mutableStateOf(prefs.sampleSeconds) }
    var keepDays by remember { mutableStateOf(prefs.keepDays) }
    var unit by remember { mutableStateOf(prefs.currentUnit) }
    var monitor by remember { mutableStateOf(prefs.monitorEnabled) }
    var ignoring by remember { mutableStateOf(Perms.isIgnoringOptimizations(ctx)) }
    var rows by remember { mutableStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        ignoring = Perms.isIgnoringOptimizations(ctx)
    }
    PollWhileStarted(5000L) {
        rows = withContext(Dispatchers.IO) { Db.get(ctx).count() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingCard("Dung lượng pin thiết kế") {
            OutlinedTextField(
                value = design,
                onValueChange = { t -> design = t.filter { it.isDigit() }.take(5); designMsg = "" },
                suffix = { Text("mAh") },
                singleLine = true,
                supportingText = { if (designMsg.isNotEmpty()) Text(designMsg) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            FilledTonalButton(onClick = {
                val v = design.toIntOrNull()
                if (v != null && v in 500..30000) {
                    prefs.designMah = v
                    designMsg = "Đã lưu"
                } else {
                    designMsg = "Nhập từ 500 đến 30000"
                }
            }) { Text("Lưu") }
        }

        SettingCard("Giám sát nền") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Luôn ghi dữ liệu pin")
                    Text(
                        "Dịch vụ nền ghi lịch sử kể cả khi tắt màn hình.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = monitor, onCheckedChange = { on ->
                    monitor = on
                    prefs.monitorEnabled = on
                    if (on) MonitorService.start(ctx) else MonitorService.stop(ctx)
                })
            }
            Text("Chu kỳ lấy mẫu", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                listOf("30 giây" to 30, "1 phút" to 60, "2 phút" to 120, "5 phút" to 300),
                sampleSec
            ) { sampleSec = it; prefs.sampleSeconds = it }
        }

        SettingCard("Tối ưu pin hệ thống") {
            Text(
                if (ignoring) "Đã tắt tối ưu pin cho app — app có thể chạy nền liên tục."
                else "Đang bị tối ưu — hệ thống có thể tắt app khi tắt màn hình.",
                color = if (ignoring) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            if (!ignoring) {
                Button(onClick = { Perms.requestIgnore(ctx) }) { Text("Tắt tối ưu pin") }
            }
            Text(
                "Một số máy (Xiaomi, Oppo, Vivo, Samsung…) còn có mục \"Tự khởi động\" hoặc \"Không hạn chế pin\" riêng trong Cài đặt > Ứng dụng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingCard("Đơn vị dòng điện") {
            ChoiceChips(listOf("Tự động" to 0, "µA" to 1, "mA" to 2), unit) { unit = it; prefs.currentUnit = it }
            Text(
                "Nếu số mA hiển thị sai gấp 1000 lần, hãy chọn đơn vị mà máy bạn trả về.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingCard("Dữ liệu") {
            Text("Giữ lịch sử", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(listOf("30 ngày" to 30, "60 ngày" to 60, "180 ngày" to 180, "1 năm" to 365), keepDays) {
                keepDays = it
                prefs.keepDays = it
            }
            Text(
                "Đang lưu " + fmtN(rows.toFloat()) + " mẫu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { confirmClear = true }) { Text("Xoá toàn bộ lịch sử") }
        }

        Text(
            "Battery Manager 1.0.0",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Xoá lịch sử?") },
            text = { Text("Toàn bộ dữ liệu đo sẽ bị xoá và sức khỏe pin phải thu thập lại từ đầu.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    scope.launch(Dispatchers.IO) { Db.get(ctx).clear() }
                }) { Text("Xoá") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Huỷ") } }
        )
    }
}
