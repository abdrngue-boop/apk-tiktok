package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FollowMissionEntity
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

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onLaunchOverlayAndOcr: () -> Unit,
    onLaunchOverlayOnly: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenTikTokProfile: (String) -> Unit,
    onSelectMission: (FollowMissionEntity) -> Unit,
    onVerifyMissionPhoto: (Long) -> Unit,
    onAddCustomMission: (handle: String, displayName: String, rewardPoints: Int) -> Unit,
    onDeleteCustomMission: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hero_balance") {
            HeroOverlayCard(
                uiState = uiState,
                hasOverlayPermission = hasOverlayPermission,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onLaunchOverlayAndOcr = onLaunchOverlayAndOcr,
                onLaunchOverlayOnly = onLaunchOverlayOnly,
                onStopOverlay = onStopOverlay
            )
        }

        item(key = "permissions_strip") {
            PermissionReadinessCard(
                hasOverlayPermission = hasOverlayPermission,
                isScreenCaptureReady = uiState.overlayState.isScreenCaptureReady,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestScreenCapture = onLaunchOverlayAndOcr
            )
        }

        item(key = "missions_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TikTok Follow Missions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SnowWhite
                    )
                    Text(
                        text = "Open a profile while the overlay runs to auto-verify 'Following'",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_profile_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ObsidianCardElevated,
                        contentColor = ScanMint
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.btn_add_profile),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Add")
                }
            }
        }

        items(uiState.missions, key = { it.id }) { mission ->
            val isTarget = uiState.activeMission?.id == mission.id
            MissionCard(
                mission = mission,
                isActiveTarget = isTarget,
                isPhotoScanning = uiState.isPhotoScanning,
                onSelectTarget = { onSelectMission(mission) },
                onOpenTikTok = {
                    onSelectMission(mission)
                    onOpenTikTokProfile(mission.handle)
                },
                onVerifyPhoto = { onVerifyMissionPhoto(mission.id) },
                onDeleteCustom = { onDeleteCustomMission(mission.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddDialog) {
        AddCustomMissionDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { handle, name, pts ->
                onAddCustomMission(handle, name, pts)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun HeroOverlayCard(
    uiState: MainUiState,
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onLaunchOverlayAndOcr: () -> Unit,
    onLaunchOverlayOnly: () -> Unit,
    onStopOverlay: () -> Unit
) {
    val overlay = uiState.overlayState

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(
            width = 1.dp,
            color = if (overlay.isOverlayRunning) ScanMint.copy(alpha = 0.65f) else ObsidianOutline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_rewards_1796841996940),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize(),
                alpha = 0.34f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianCanvas.copy(alpha = 0.45f),
                                ObsidianCard.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (overlay.isOverlayRunning) ScanMintSoft else ObsidianCardElevated.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (overlay.isOverlayRunning) ScanMint else ObsidianOutline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (overlay.isOverlayRunning) ScanMint else HyperCoral)
                            )
                            Text(
                                text = when {
                                    overlay.isOverlayRunning && overlay.isScreenCaptureReady -> "OVERLAY + ML KIT LIVE"
                                    overlay.isOverlayRunning -> "OVERLAY ACTIVE"
                                    else -> "OVERLAY STANDBY"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (overlay.isOverlayRunning) ScanMint else SlateLight
                            )
                        }
                    }

                    Surface(
                        color = GoldPerkSoft,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = stringResource(R.string.cd_verified_badge),
                                tint = GoldPerk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${uiState.completedMissionCount}/${uiState.missions.size} Verified",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldPerk
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "REWARD BALANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${uiState.totalPoints}",
                            style = MaterialTheme.typography.displayLarge,
                            color = SnowWhite,
                            modifier = Modifier.testTag("points_balance_text")
                        )
                        Text(
                            text = "PTS",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldPerk,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = overlay.isOverlayRunning) {
                    Surface(
                        color = ObsidianCanvas.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = ScanMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Target: @${overlay.activeTargetHandle} (+${overlay.activeTargetReward} pts)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SnowWhite
                                )
                                Text(
                                    text = overlay.statusHeadline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!overlay.isOverlayRunning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!hasOverlayPermission) {
                                    onRequestOverlayPermission()
                                } else {
                                    onLaunchOverlayAndOcr()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("launch_overlay_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HyperCoral,
                                contentColor = SnowWhite
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasOverlayPermission) "Launch Overlay & OCR" else "Grant Overlay Access",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (hasOverlayPermission) {
                            OutlinedButton(
                                onClick = onLaunchOverlayOnly,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("launch_widget_only_button"),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = "Launch floating widget without screen capture",
                                    tint = ScanMint
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!overlay.isScreenCaptureReady) {
                            Button(
                                onClick = onLaunchOverlayAndOcr,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("enable_live_ocr_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScanMint,
                                    contentColor = ObsidianCanvas
                                )
                            ) {
                                Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.btn_enable_ocr))
                            }
                        }
                        OutlinedButton(
                            onClick = onStopOverlay,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stop_overlay_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HyperCoral.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperCoral)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.btn_stop_overlay))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionReadinessCard(
    hasOverlayPermission: Boolean,
    isScreenCaptureReady: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestScreenCapture: () -> Unit
) {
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
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = ScanMint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Overlay & ML Kit OCR Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    color = SnowWhite
                )
            }

            PermissionRow(
                title = stringResource(R.string.perm_overlay_title),
                subtitle = stringResource(R.string.perm_overlay_desc),
                granted = hasOverlayPermission,
                actionTag = "perm_overlay_action",
                onAction = onRequestOverlayPermission
            )

            PermissionRow(
                title = stringResource(R.string.perm_capture_title),
                subtitle = stringResource(R.string.perm_capture_desc),
                granted = isScreenCaptureReady,
                actionTag = "perm_capture_action",
                onAction = onRequestScreenCapture
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCardElevated.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = SnowWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }

        if (granted) {
            Surface(
                color = ScanMintSoft,
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = ScanMint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.perm_granted),
                        style = MaterialTheme.typography.labelMedium,
                        color = ScanMint
                    )
                }
            }
        } else {
            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier.testTag(actionTag),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = HyperCoral,
                    contentColor = SnowWhite
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(text = stringResource(R.string.perm_enable), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: FollowMissionEntity,
    isActiveTarget: Boolean,
    isPhotoScanning: Boolean,
    onSelectTarget: () -> Unit,
    onOpenTikTok: () -> Unit,
    onVerifyPhoto: () -> Unit,
    onDeleteCustom: () -> Unit
) {
    val borderColor = when {
        mission.isCompleted -> ScanMint.copy(alpha = 0.45f)
        isActiveTarget -> HyperCoral.copy(alpha = 0.8f)
        else -> ObsidianOutline
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectTarget() }
            .testTag("mission_card_${mission.handle}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (mission.isCompleted) ScanMintSoft
                            else Brush.linearGradient(listOf(HyperCoral, Color(0xFFFF6B35))).let {
                                Color.Transparent
                            }
                        )
                        .then(
                            if (!mission.isCompleted) {
                                Modifier.background(
                                    Brush.linearGradient(listOf(HyperCoral, GoldPerk)),
                                    CircleShape
                                )
                            } else Modifier
                        )
                        .border(1.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (mission.isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.cd_verified_badge),
                            tint = ScanMint,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = mission.handle.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = SnowWhite
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${mission.handle}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SnowWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isActiveTarget && !mission.isCompleted) {
                            Surface(
                                color = HyperCoral.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HyperCoral,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${mission.displayName} • ${mission.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                Surface(
                    color = if (mission.isCompleted) ScanMintSoft else GoldPerkSoft,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (mission.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.Stars,
                            contentDescription = null,
                            tint = if (mission.isCompleted) ScanMint else GoldPerk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (mission.isCompleted) "Claimed" else "+${mission.rewardPoints}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (mission.isCompleted) ScanMint else GoldPerk
                        )
                    }
                }

                if (mission.addedByUser) {
                    IconButton(onClick = onDeleteCustom) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete custom profile",
                            tint = SlateMuted
                        )
                    }
                }
            }

            if (!mission.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenTikTok,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("open_tiktok_${mission.handle}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperCoral,
                            contentColor = SnowWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_open_tiktok),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onVerifyPhoto,
                        enabled = !isPhotoScanning,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("verify_photo_${mission.handle}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = ScanMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_verify_screenshot),
                            style = MaterialTheme.typography.labelMedium,
                            color = SnowWhite
                        )
                    }

                    IconButton(
                        onClick = onSelectTarget,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActiveTarget) ScanMintSoft else ObsidianCardElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Set as active OCR target",
                            tint = if (isActiveTarget) ScanMint else SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomMissionDialog(
    onDismiss: () -> Unit,
    onConfirm: (handle: String, displayName: String, rewardPoints: Int) -> Unit
) {
    var handle by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var pointsText by remember { mutableStateOf("150") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Text(
                text = "Add TikTok Profile Mission",
                style = MaterialTheme.typography.titleLarge,
                color = SnowWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Track any TikTok @handle with the floating ML Kit OCR scanner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("TikTok @username") },
                    placeholder = { Text("@creatorname") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_handle_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Creator Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { pointsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Reward Points (50 - 500)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = pointsText.toIntOrNull() ?: 150
                    onConfirm(handle, displayName, pts)
                },
                enabled = handle.trim().removePrefix("@").length >= 2,
                modifier = Modifier.testTag("confirm_add_profile_button")
            ) {
                Text("Add Mission")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
