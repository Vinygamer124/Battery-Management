@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiep.batterymanager.data.Analytics
import com.hiep.batterymanager.data.Db
import com.hiep.batterymanager.data.Sample
import com.hiep.batterymanager.data.Session
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val RANGES = listOf("6 giờ" to 6L, "24 giờ" to 24L, "7 ngày" to 168L, "30 ngày" to 720L)

@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    var rangeIdx by rememberSaveable { mutableStateOf(1) }
    var samples by remember { mutableStateOf<List<Sample>>(emptyList()) }
    var sessions by remember { mutableStateOf<List<Session>>(emptyList()) }

    PollWhileStarted(10000L, rangeIdx) {
        val since = System.currentTimeMillis() - RANGES[rangeIdx].second * 3_600_000L
        val pair = withContext(Dispatchers.IO) {
            val l = Db.get(ctx).samplesSince(since)
            Pair(l, Analytics.sessions(l).filter { it.end - it.start >= 120_000L }.reversed())
        }
        samples = pair.first
        sessions = pair.second
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RANGES.forEachIndexed { i, r ->
                    FilterChip(selected = i == rangeIdx, onClick = { rangeIdx = i }, label = { Text(r.first) })
                }
            }
        }
        item { ChartCard("Mức pin (%)", samples, MaterialTheme.colorScheme.primary, 0f, 100f) { it.level.toFloat() } }
        item { ChartCard("Dòng điện (mA, dương = sạc)", samples, MaterialTheme.colorScheme.tertiary) { it.currentMa } }
        item { ChartCard("Nhiệt độ (°C)", samples, MaterialTheme.colorScheme.error) { it.tempC } }
        item { Text("Các phiên sạc / xả", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (sessions.isEmpty()) {
            item {
                Text(
                    "Chưa có phiên nào. Hãy để app chạy nền một lúc, dữ liệu sẽ tự xuất hiện.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(sessions.take(200)) { SessionCard(it) }
        }
    }
}

@Composable
private fun SessionCard(s: Session) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (s.charging) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        if (s.charging) "SẠC" else "XẢ",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(fmtTime(s.start) + " → " + fmtTime(s.end), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        fmtDur(s.end - s.start),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider()
            InfoRow("Mức pin", "${s.startLevel}% → ${s.endLevel}%")
            InfoRow(if (s.charging) "Đã sạc vào" else "Đã tiêu thụ", fmtN(s.mah) + " mAh")
            InfoRow("Dòng trung bình", fmtN(abs(s.avgMa)) + " mA")
            InfoRow("Nhiệt độ", "TB " + fmtF(s.avgTemp) + "° · cao nhất " + fmtF(s.maxTemp) + "°")
            if (!s.charging) {
                InfoRow("Màn hình", "bật " + fmtDur(s.screenOnMs) + " · tắt " + fmtDur(s.screenOffMs))
            }
        }
    }
}
