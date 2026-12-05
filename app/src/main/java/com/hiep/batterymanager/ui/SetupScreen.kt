@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiep.batterymanager.data.BatteryReader

@Composable
fun SetupScreen(onDone: (Int) -> Unit) {
    val ctx = LocalContext.current
    val detected = remember { BatteryReader.detectDesignMah(ctx) }
    var text by remember { mutableStateOf(if (detected > 0) detected.toString() else "") }
    val value = text.toIntOrNull()
    val valid = value != null && value in 500..30000

    Scaffold { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("🔋", fontSize = 56.sp)
            Text("Thiết lập pin", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Nhập dung lượng pin thiết kế của máy (mAh). Con số này dùng để tính % sức khỏe pin và " +
                    "số chu kỳ sạc. Bạn có thể xem trong thông số máy hoặc trên hộp sản phẩm.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = text,
                onValueChange = { t -> text = t.filter { it.isDigit() }.take(5) },
                label = { Text("Dung lượng pin") },
                suffix = { Text("mAh") },
                singleLine = true,
                isError = text.isNotEmpty() && !valid,
                supportingText = {
                    if (detected > 0) Text("Hệ thống báo khoảng $detected mAh")
                    else if (text.isNotEmpty() && !valid) Text("Nhập từ 500 đến 30000")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Gợi ý nhanh", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3000, 4000, 5000, 6000).forEach { v ->
                    AssistChip(onClick = { text = v.toString() }, label = { Text("$v") })
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onDone(value ?: 0) },
                enabled = valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) { Text("Tiếp tục") }
        }
    }
}
