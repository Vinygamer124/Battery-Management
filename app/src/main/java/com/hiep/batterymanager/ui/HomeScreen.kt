@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiep.batterymanager.data.Analytics
import com.hiep.batterymanager.data.BatteryReader
import com.hiep.batterymanager.data.Db
import com.hiep.batterymanager.data.HomeStats
import com.hiep.batterymanager.data.Prefs
import com.hiep.batterymanager.data.Sample
import com.hiep.batterymanager.service.MonitorService
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    var live by remember { mutableStateOf(BatteryReader.read(ctx)) }
    var stats by remember { mutableStateOf<HomeStats?>(null) }
    var recent by remember { mutableStateOf<List<Sample>>(emptyList()) }
    var running by remember { mutableStateOf(MonitorService.running) }

    PollWhileStarted(2000L) {
        live = BatteryReader.read(ctx)
        running = MonitorService.running
    }
    PollWhileStarted(15000L) {
        val now = System.currentTimeMillis()
        val list = withContext(Dispatchers.IO) { Db.get(ctx).samplesSince(now - 24L * 3_600_000L) }
        stats = Analytics.homeStats(list)
        recent = list.filter { it.ts >= now - 6L * 3_600_000L }
    }

    val s = live
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!running) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dịch vụ giám sát chưa chạy", fontWeight = FontWeight.SemiBold)
                    Text("Bật lại để app tiếp tục ghi lịch sử pin khi tắt màn hình.", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        prefs.monitorEnabled = true
                        MonitorService.start(ctx)
                    }) { Text("Bật giám sát") }
                }
            }
        }

        BatteryHeroCard(s)

        TileRow(
            { m -> MetricTile(if (s.charging) "Dòng sạc" else "Dòng xả", fmtN(abs(s.currentMa)) + " mA", statusText(s), m) },
            { m ->
                val w = abs(s.currentMa) * s.voltageMv / 1_000_000f
                MetricTile("Công suất", fmtF(w, 1) + " W", if (s.charging) "đang nạp vào" else "đang tiêu thụ", m)
            }
        )
        TileRow(
            { m -> MetricTile("Nhiệt độ", fmtF(s.tempC, 1) + " °C", tempLabel(s.tempC), m) },
            { m -> MetricTile("Điện áp", fmtF(s.voltageMv / 1000f, 2) + " V", "", m) }
        )
        TileRow(
            { m ->
                val rem = if (s.chargeUah > 0L) fmtN(s.chargeUah / 1000f) + " mAh" else "—"
                MetricTile("Dung lượng còn", rem, if (s.chargeUah > 0L) "theo bộ đếm pin" else "máy không hỗ trợ", m)
            },
            { m -> MetricTile("Dung lượng thiết kế", fmtN(prefs.designMah.toFloat()) + " mAh", "", m) }
        )

        val st = stats
        if (st != null && st.sessionMs > 0L) {
            TileRow(
                { m ->
                    MetricTile(
                        if (st.sessionCharging) "Đã sạc phiên này" else "Đã xả phiên này",
                        fmtN(st.sessionMah) + " mAh",
                        "${st.sessionStartLevel}% → ${s.level}% · ${fmtDur(st.sessionMs)}",
                        m
                    )
                },
                { m -> MetricTile("Hôm nay", "+" + fmtN(st.todayChargedMah) + " mAh", "xả " + fmtN(st.todayUsedMah) + " mAh", m) }
            )
        } else {
            MetricTile("Phiên hiện tại", "—", "Đang thu thập dữ liệu…", Modifier.fillMaxWidth())
        }

        ChartCard("Mức pin · 6 giờ qua (%)", recent, MaterialTheme.colorScheme.primary, 0f, 100f) { it.level.toFloat() }
        ChartCard("Dòng điện · 6 giờ qua (mA)", recent, MaterialTheme.colorScheme.tertiary) { it.currentMa }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TileRow(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        a(Modifier.weight(1f).fillMaxHeight())
        b(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun BatteryHeroCard(s: Sample) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text("${s.level}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                Text("%", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(statusText(s), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(sourceText(s), style = MaterialTheme.typography.bodyMedium)
                }
            }
            LinearProgressIndicator(
                progress = { s.level / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
        }
    }
}
