package com.velocity.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.app.data.local.VelocitySettings
import com.velocity.app.ui.components.CrystalGlassCard
import com.velocity.app.ui.theme.CrystalColors

@Composable
fun SettingsScreen(
    settings: VelocitySettings,
    onSetDefaultThreads: (Int) -> Unit,
    onSetMaxSimultaneous: (Int) -> Unit,
    onSetWifiOnlyDefault: (Boolean) -> Unit,
    onSetAutoCatch: (Boolean) -> Unit,
    onSetAdBlock: (Boolean) -> Unit,
    onSetForceDarkWeb: (Boolean) -> Unit,
    onPickFolder: () -> Unit,
    onResetFolder: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Crystal Settings",
                color = CrystalColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tune multi-thread speed, storage & browser privacy",
                color = CrystalColors.TextSecondary,
                fontSize = 12.5.sp
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CrystalGlassCard(cornerRadius = 20.dp, glowActive = true) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bolt, null, tint = CrystalColors.CyanGlow)
                                Spacer(Modifier.width(8.dp))
                                Text("Default Threads per File", color = CrystalColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${settings.defaultThreads}x",
                                color = CrystalColors.CyanGlow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Slider(
                            value = settings.defaultThreads.toFloat(),
                            onValueChange = { onSetDefaultThreads(it.toInt().coerceIn(1, 16)) },
                            valueRange = 1f..16f,
                            steps = 14,
                            colors = SliderDefaults.colors(
                                thumbColor = CrystalColors.CyanGlow,
                                activeTrackColor = CrystalColors.CyanGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            )
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, null, tint = CrystalColors.VioletPrism)
                                Spacer(Modifier.width(8.dp))
                                Text("Max Simultaneous Downloads", color = CrystalColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${settings.maxSimultaneousDownloads}",
                                color = CrystalColors.VioletPrism,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Slider(
                            value = settings.maxSimultaneousDownloads.toFloat(),
                            onValueChange = { onSetMaxSimultaneous(it.toInt().coerceIn(1, 5)) },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(
                                thumbColor = CrystalColors.VioletPrism,
                                activeTrackColor = CrystalColors.VioletPrism,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }

            item {
                CrystalGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = CrystalColors.IceBlue)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Destination Folder", color = CrystalColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = settings.destinationLabel,
                                        color = CrystalColors.TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (settings.destinationTreeUri != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                        modifier = Modifier.clickable { onResetFolder() }
                                    ) {
                                        Text("Reset", color = CrystalColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrystalColors.CyanGlow.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, CrystalColors.BorderCyan),
                                    modifier = Modifier.clickable { onPickFolder() }
                                ) {
                                    Text("Pick", color = CrystalColors.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                CrystalGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.Wifi,
                            tint = CrystalColors.CyanGlow,
                            title = "Wi-Fi Only by Default",
                            subtitle = "Pause mobile data usage unless overridden",
                            checked = settings.wifiOnlyDefault,
                            onCheckedChange = onSetWifiOnlyDefault
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Download,
                            tint = CrystalColors.IceBlue,
                            title = "Auto-Catch Browser Downloads",
                            subtitle = "Intercept file downloads inside Velocity Browser",
                            checked = settings.autoCatchDownloads,
                            onCheckedChange = onSetAutoCatch
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Shield,
                            tint = CrystalColors.EmeraldDone,
                            title = "Ad & Popup Blocker",
                            subtitle = "Block ad networks & tracking scripts",
                            checked = settings.adBlockEnabled,
                            onCheckedChange = onSetAdBlock
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.DarkMode,
                            tint = CrystalColors.VioletPrism,
                            title = "Force Dark Web Pages",
                            subtitle = "Apply dark crystal tint to light websites (Android 13+)",
                            checked = settings.forceCrystalDarkWeb,
                            onCheckedChange = onSetForceDarkWeb
                        )
                    }
                }
            }

            item {
                CrystalGlassCard(
                    cornerRadius = 18.dp,
                    onClick = {
                        onClearHistory()
                        Toast.makeText(context, "Browsing history cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = CrystalColors.RoseError)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Clear Browsing History", color = CrystalColors.RoseError, fontWeight = FontWeight.SemiBold)
                            Text("Removes saved non-incognito URLs", color = CrystalColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            item {
                CrystalGlassCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = CrystalColors.CyanGlow, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Using with Chrome", color = CrystalColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "In Chrome, tap Share → Velocity on any file or page link to launch multi-thread downloading.",
                                color = CrystalColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = CrystalColors.TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(subtitle, color = CrystalColors.TextSecondary, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrystalColors.AbyssTop,
                checkedTrackColor = CrystalColors.CyanGlow
            )
        )
    }
}
