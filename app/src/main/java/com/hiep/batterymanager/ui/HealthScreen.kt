@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hiep.batterymanager.data.Analytics
import com.hiep.batterymanager.data.Db
import com.hiep.batterymanager.data.HealthInfo
import com.hiep.batterymanager.data.Prefs
import com.hiep.batterymanager.data.ScreenInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HealthScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    var health by remember { mutableStateOf<HealthInfo?>(null) }
    var screen by remember { mutableStateOf<ScreenInfo?>(null) }
    var rows by remember { mutableStateOf(0) }

    PollWhileStarted(30000L) {
        val design = prefs.designMah
        val r = withContext(Dispatchers.IO) {
            val list = Db.get(ctx).samplesSince(0L)
            Triple(Analytics.health(list, design), Analytics.screen(list), list.size)
        }
        health = r.first
        screen = r.second
        rows = r.third
    }

    val h = health
    val sc = screen
    if (h == null || sc == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HealthHero(h)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Chi tiết", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                InfoRow("Dung lượng thiết kế", fmtN(h.designMah.toFloat()) + " mAh")
                InfoRow("Dung lượng thực (ước tính)", if (h.ready) fmtN(h.fullMah) + " mAh" else "—")
                InfoRow("Chu kỳ sạc tương đương", if (h.cycles > 0f) fmtF(h.cycles, 1) else "—")
                InfoRow("Độ tin cậy", if (!h.ready) "—" else if (h.observedPercent < 60) "Thấp" else if (h.observedPercent < 150) "Khá" else "Cao")
                InfoRow("Số mẫu đã ghi", fmtN(rows.toFloat()))
            }
        }

        val capacity = if (h.ready) h.fullMah else h.designMah.toFloat()
        ScreenCard("Bật màn hình", sc.onReady, sc.onRate, sc.onMs, capacity)
        ScreenCard("Tắt màn hình", sc.offReady, sc.offRate, sc.offMs, capacity)

        Text(
            "Ước tính dựa trên dữ liệu thật app đã ghi. Càng dùng lâu và sạc/xả nhiều lần, kết quả càng chính xác.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HealthHero(h: HealthInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (h.ready) {
                val pct = h.healthPercent
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.size(180.dp),
                        strokeWidth = 14.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${pct.roundToInt()}%", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                        Text("Sức khỏe pin", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(healthLabel(pct), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Dung lượng thực ≈ " + fmtN(h.fullMah) + " mAh trên " + fmtN(h.designMah.toFloat()) + " mAh thiết kế",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            } else {
                Text("Đang thu thập dữ liệu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(
                    progress = { (h.observedPercent / h.neededPercent.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Text(
                    "Đã quan sát ${h.observedPercent}% / cần ${h.neededPercent}% pin thay đổi (cộng dồn các lần sạc hoặc xả).",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Cứ dùng máy bình thường, app chạy nền sẽ tự tính khi đủ dữ liệu.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ScreenCard(title: String, ready: Boolean, rate: Float, ms: Long, capacityMah: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (ready && rate > 0f) {
                val hours = capacityMah / rate
                Text(
                    "~" + fmtHours(hours),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("cho một lần đầy pin", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                InfoRow("Tiêu thụ", fmtN(rate) + " mAh/giờ")
                InfoRow("Tương đương", fmtF(rate / capacityMah * 100f, 1) + " %/giờ")
                InfoRow("Dữ liệu đã ghi", fmtDur(ms))
            } else {
                Text(
                    "Cần thêm dữ liệu: đã ghi " + fmtDur(ms) + " / " + fmtDur(Analytics.SCREEN_NEEDED_MS) + " (lúc xả pin).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { (ms.toFloat() / Analytics.SCREEN_NEEDED_MS).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}
