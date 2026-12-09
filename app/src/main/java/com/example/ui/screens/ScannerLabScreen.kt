package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OcrScanLogEntity
import com.example.ocr.FollowButtonState
import com.example.ui.MainUiState
import com.example.ui.theme.GoldPerk
import com.example.ui.theme.GoldPerkSoft
import com.example.ui.theme.HyperCoral
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ScanMint
import com.example.ui.theme.ScanMintSoft
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SnowWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScannerLabScreen(
    uiState: MainUiState,
    onTriggerLiveScan: () -> Unit,
    onRequestLiveOcr: () -> Unit,
    onPickScreenshotForOcr: () -> Unit,
    onSetScanInterval: (Long) -> Unit,
    onToggleAutoScan: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overlay = uiState.overlayState
    val last = overlay.lastAnalysis

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "telemetry_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(
                    1.dp,
                    if (last?.state == FollowButtonState.FOLLOWING_VERIFIED) ScanMint else ObsidianOutline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Radar,
                                contentDescription = null,
                                tint = ScanMint
                            )
                            Text(
                                text = "ML Kit OCR Live Telemetry",
                                style = MaterialTheme.typography.titleLarge,
                                color = SnowWhite
                            )
                        }
                        Surface(
                            color = ObsidianCardElevated,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${overlay.scanCount} scans",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateLight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = overlay.statusHeadline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (last?.state == FollowButtonState.FOLLOWING_VERIFIED) ScanMint else SlateLight
                    )

                    if (last != null) {
                        val confidenceFraction = (last.confidenceScore / 100f).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Verdict: ${last.state.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (last.state) {
                                        FollowButtonState.FOLLOWING_VERIFIED -> ScanMint
                                        FollowButtonState.NOT_FOLLOWED -> GoldPerk
                                        FollowButtonState.PROFILE_NOT_DETECTED -> SlateMuted
                                    }
                                )
                                Text(
                                    text = "${last.confidenceScore}% confidence",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateLight
                                )
                            }
                            LinearProgressIndicator(
                                progress = { confidenceFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = when (last.state) {
                                    FollowButtonState.FOLLOWING_VERIFIED -> ScanMint
                                    FollowButtonState.NOT_FOLLOWED -> GoldPerk
                                    FollowButtonState.PROFILE_NOT_DETECTED -> SlateMuted
                                },
                                trackColor = ObsidianCardElevated
                            )
                        }

                        if (last.rawSnippet.isNotBlank()) {
                            Surface(
                                color = ObsidianCanvas,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "DETECTED TEXT STREAM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted
                                    )
                                    Text(
                                        text = last.rawSnippet,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateLight,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickScreenshotForOcr,
                            enabled = !uiState.isPhotoScanning,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_screenshot_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScanMint,
                                contentColor = ObsidianCanvas
                            )
                        ) {
                            if (uiState.isPhotoScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianCanvas
                                )
                            } else {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_scan_screenshot),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (overlay.isScreenCaptureReady) onTriggerLiveScan() else onRequestLiveOcr()
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("live_scan_action_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianOutline)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = "Scan live screen",
                                tint = HyperCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "scanner_settings") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = GoldPerk, modifier = Modifier.size(18.dp))
                        Text(text = "Scanner Configuration", style = MaterialTheme.typography.titleMedium, color = SnowWhite)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Scan TikTok Screen", style = MaterialTheme.typography.titleSmall, color = SnowWhite)
                            Text("Continuously checks for 'Following' while overlay is active", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                        Switch(
                            checked = uiState.preferences.autoScanEnabled,
                            onCheckedChange = onToggleAutoScan,
                            modifier = Modifier.testTag("auto_scan_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianCanvas,
                                checkedTrackColor = ScanMint
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reward Haptic Pulse", style = MaterialTheme.typography.titleSmall, color = SnowWhite)
                            Text("Vibrate subtly when OCR awards follow points", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                        Switch(
                            checked = uiState.preferences.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            modifier = Modifier.testTag("haptics_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianCanvas,
                                checkedTrackColor = ScanMint
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("OCR Scan Cadence", style = MaterialTheme.typography.titleSmall, color = SnowWhite)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(1500L to "1.5s Fast", 2500L to "2.5s Balanced", 4000L to "4s Saver")
                            options.forEach { (ms, label) ->
                                val selected = uiState.preferences.scanIntervalMs == ms
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetScanInterval(ms) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ScanMintSoft,
                                        selectedLabelColor = ScanMint
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "logs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent ML Kit Scan Log",
                    style = MaterialTheme.typography.titleLarge,
                    color = SnowWhite
                )
                if (uiState.scanLogs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        if (uiState.scanLogs.isEmpty()) {
            item(key = "empty_logs") {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HourglassTop,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No OCR scans logged yet", style = MaterialTheme.typography.titleMedium, color = SnowWhite)
                        Text(
                            text = "Launch the floating overlay over TikTok or tap 'Scan Screenshot with ML Kit' above to verify a follow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        } else {
            items(uiState.scanLogs, key = { it.id }) { log ->
                ScanLogRow(log = log)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ScanLogRow(log: OcrScanLogEntity) {
    val isVerified = log.followState == FollowButtonState.FOLLOWING_VERIFIED.label
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, if (isVerified) ScanMint.copy(alpha = 0.4f) else ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isVerified) ScanMint else GoldPerk)
                    )
                    Text(
                        text = log.followState,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isVerified) ScanMint else SnowWhite
                    )
                }
                Text(
                    text = timeFormat.format(Date(log.scannedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Target: @${log.targetHandle}  •  Seen: ${if (log.detectedHandle == "none") "—" else "@${log.detectedHandle}"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight
                )
                if (log.awardedPoints > 0) {
                    Surface(color = GoldPerkSoft, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GoldPerk, modifier = Modifier.size(12.dp))
                            Text(
                                text = "+${log.awardedPoints} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPerk
                            )
                        }
                    }
                }
            }

            if (log.rawSnippet.isNotBlank()) {
                Text(
                    text = log.rawSnippet,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
