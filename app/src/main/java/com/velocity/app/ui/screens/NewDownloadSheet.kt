package com.velocity.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.app.data.local.VelocitySettings
import com.velocity.app.data.model.PendingDownloadRequest
import com.velocity.app.ui.components.CrystalGlassCard
import com.velocity.app.ui.theme.CrystalColors
import com.velocity.app.util.Formatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewDownloadSheet(
    request: PendingDownloadRequest,
    settings: VelocitySettings,
    onDismiss: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onConfirm: (
        url: String,
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        threadCount: Int,
        wifiOnly: Boolean,
        headers: Map<String, String>,
        scheduledAtMillis: Long?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var urlText by remember(request) { mutableStateOf(request.url) }
    var fileNameText by remember(request) { mutableStateOf(request.suggestedFileName) }
    var threadCount by remember(settings.defaultThreads) { mutableIntStateOf(settings.defaultThreads) }
    var wifiOnly by remember(settings.wifiOnlyDefault) { mutableStateOf(settings.wifiOnlyDefault) }
    var scheduleEnabled by remember { mutableStateOf(false) }
    var delayMinutes by remember { mutableIntStateOf(30) }

    val scheduledTimeMillis = remember(scheduleEnabled, delayMinutes) {
        if (!scheduleEnabled) null else System.currentTimeMillis() + delayMinutes * 60_000L
    }
    val formattedScheduleTime = remember(scheduledTimeMillis) {
        scheduledTimeMillis?.let {
            SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(it))
        } ?: ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B1224),
        contentColor = CrystalColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CrystalColors.CyanGlow.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = CrystalColors.CyanGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Velocity Boost Download",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrystalColors.TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrystalColors.VioletPrism.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CrystalColors.VioletPrism.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = request.sourceLabel,
                        fontSize = 11.sp,
                        color = CrystalColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (request.totalBytes > 0L) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Detected size: ${Formatters.formatBytes(request.totalBytes)} • ${request.mimeType}",
                    color = CrystalColors.CyanGlow,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = fileNameText,
                onValueChange = { fileNameText = it },
                label = { Text("File Name") },
                singleLine = true,
                colors = crystalFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text("Download URL") },
                singleLine = true,
                colors = crystalFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            // Parallel Connections Slider Card
            CrystalGlassCard(cornerRadius = 18.dp, glowActive = true) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parallel Crystal Threads",
                            color = CrystalColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "$threadCount connections",
                            color = CrystalColors.CyanGlow,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Slider(
                        value = threadCount.toFloat(),
                        onValueChange = { threadCount = it.toInt().coerceIn(1, 16) },
                        valueRange = 1f..16f,
                        steps = 14,
                        colors = SliderDefaults.colors(
                            thumbColor = CrystalColors.CyanGlow,
                            activeTrackColor = CrystalColors.CyanGlow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        )
                    )
                    Text(
                        text = "Splits file into $threadCount concurrent byte-range streams for maximum speed.",
                        color = CrystalColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Destination folder selector
            CrystalGlassCard(
                cornerRadius = 16.dp,
                onClick = onPickFolder
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = CrystalColors.IceBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Save Location", color = CrystalColors.TextSecondary, fontSize = 11.sp)
                            Text(
                                text = settings.destinationLabel,
                                color = CrystalColors.TextPrimary,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "Change",
                        color = CrystalColors.CyanGlow,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Wi-Fi Only + Scheduler toggles
            CrystalGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wifi, null, tint = CrystalColors.CyanGlow, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Wi-Fi Only", color = CrystalColors.TextPrimary, fontSize = 14.sp)
                        }
                        Switch(
                            checked = wifiOnly,
                            onCheckedChange = { wifiOnly = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CrystalColors.AbyssTop,
                                checkedTrackColor = CrystalColors.CyanGlow
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, null, tint = CrystalColors.VioletPrism, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Schedule Download", color = CrystalColors.TextPrimary, fontSize = 14.sp)
                                if (scheduleEnabled) {
                                    Text(
                                        text = "Starts $formattedScheduleTime",
                                        color = CrystalColors.CyanGlow,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = scheduleEnabled,
                            onCheckedChange = { scheduleEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CrystalColors.VioletPrism
                            )
                        )
                    }

                    AnimatedVisibility(visible = scheduleEnabled) {
                        Column(modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val presets = listOf(
                                    10 to "+10m",
                                    30 to "+30m",
                                    60 to "+1 hr",
                                    180 to "+3 hrs",
                                    minutesUntil2Am() to "2:00 AM"
                                )
                                presets.forEach { (mins, label) ->
                                    val selected = delayMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) CrystalColors.VioletPrism.copy(alpha = 0.35f)
                                                else Color.White.copy(alpha = 0.06f)
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) CrystalColors.VioletPrism else Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { delayMinutes = mins }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else CrystalColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenInBrowser(urlText.trim()) },
                    border = BorderStroke(1.dp, CrystalColors.BorderCyan),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Public, null, tint = CrystalColors.CyanGlow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Web", color = CrystalColors.CyanGlow)
                }

                Button(
                    onClick = {
                        if (urlText.isNotBlank()) {
                            onConfirm(
                                urlText.trim(),
                                fileNameText.trim().ifBlank { "velocity_file" },
                                request.mimeType,
                                request.totalBytes,
                                threadCount,
                                wifiOnly,
                                request.headers,
                                scheduledTimeMillis
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .background(
                            Brush.horizontalGradient(
                                listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                            ),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Text(
                        text = if (scheduleEnabled) "Schedule" else "Download Now",
                        color = CrystalColors.AbyssTop,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun crystalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CrystalColors.CyanGlow,
    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
    focusedTextColor = CrystalColors.TextPrimary,
    unfocusedTextColor = CrystalColors.TextPrimary,
    focusedLabelColor = CrystalColors.CyanGlow,
    unfocusedLabelColor = CrystalColors.TextSecondary,
    cursorColor = CrystalColors.CyanGlow
)

private fun minutesUntil2Am(): Int {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 2)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
    }
    return ((target.timeInMillis - now.timeInMillis) / 60_000L).toInt().coerceAtLeast(15)
}
