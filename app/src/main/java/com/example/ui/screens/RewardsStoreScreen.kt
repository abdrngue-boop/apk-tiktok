package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrizeEntity
import com.example.data.RedemptionEntity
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
fun RewardsStoreScreen(
    uiState: MainUiState,
    latestRedemption: RedemptionEntity?,
    onRedeemPrize: (PrizeEntity) -> Unit,
    onDismissRedemptionDialog: () -> Unit,
    onCodeCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = remember(uiState.prizes) {
        listOf("All") + uiState.prizes.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var pendingPrize by remember { mutableStateOf<PrizeEntity?>(null) }
    val clipboardManager = LocalClipboardManager.current

    val filteredPrizes = remember(uiState.prizes, selectedCategory) {
        if (selectedCategory == "All") uiState.prizes
        else uiState.prizes.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "store_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Redeem Prizes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SnowWhite
                    )
                    Text(
                        text = "Spend verified TikTok follow points on instant vouchers",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                Surface(
                    color = GoldPerkSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GoldPerk.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Stars, contentDescription = null, tint = GoldPerk, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${uiState.totalPoints} pts",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldPerk
                        )
                    }
                }
            }
        }

        item(key = "category_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HyperCoral.copy(alpha = 0.22f),
                            selectedLabelColor = SnowWhite
                        )
                    )
                }
            }
        }

        items(filteredPrizes, key = { it.id }) { prize ->
            PrizeCard(
                prize = prize,
                currentPoints = uiState.totalPoints,
                onClickRedeem = { pendingPrize = prize }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    pendingPrize?.let { prize ->
        AlertDialog(
            onDismissRequest = { pendingPrize = null },
            containerColor = ObsidianCard,
            icon = {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = GoldPerk, modifier = Modifier.size(32.dp))
            },
            title = {
                Text(text = "Redeem ${prize.title}?", style = MaterialTheme.typography.titleLarge, color = SnowWhite)
            },
            text = {
                Text(
                    text = "This will spend ${prize.pointsCost} pts from your balance and generate an instant redemption voucher in your Vault.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateLight
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRedeemPrize(prize)
                        pendingPrize = null
                    },
                    modifier = Modifier.testTag("confirm_redeem_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ScanMint, contentColor = ObsidianCanvas)
                ) {
                    Text(stringResource(R.string.btn_confirm_redeem))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPrize = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    latestRedemption?.let { voucher ->
        AlertDialog(
            onDismissRequest = onDismissRedemptionDialog,
            containerColor = ObsidianCard,
            icon = {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ScanMint, modifier = Modifier.size(36.dp))
            },
            title = {
                Text(text = "Prize Unlocked!", style = MaterialTheme.typography.headlineSmall, color = SnowWhite)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${voucher.prizeTitle} has been added to your Vault.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateLight
                    )
                    Surface(
                        color = ObsidianCanvas,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ScanMint.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = voucher.voucherCode,
                                style = MaterialTheme.typography.titleMedium,
                                color = ScanMint
                            )
                            TextButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(voucher.voucherCode))
                                    onCodeCopied(voucher.voucherCode)
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_copy_code))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onDismissRedemptionDialog) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun PrizeCard(
    prize: PrizeEntity,
    currentPoints: Int,
    onClickRedeem: () -> Unit
) {
    val canAfford = currentPoints >= prize.pointsCost
    val progress = (currentPoints.toFloat() / prize.pointsCost.coerceAtLeast(1)).coerceIn(0f, 1f)
    val pointsNeeded = (prize.pointsCost - currentPoints).coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, if (canAfford) ScanMint.copy(alpha = 0.55f) else ObsidianOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prize_card_${prize.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = prizeDrawableForKey(prize.imageKey)),
                    contentDescription = stringResource(R.string.cd_prize_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianCanvas.copy(alpha = 0.1f),
                                    ObsidianCard.copy(alpha = 0.88f)
                                )
                            )
                        )
                )

                Surface(
                    color = ObsidianCanvas.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = prize.stockLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ScanMint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    color = GoldPerk,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${prize.pointsCost} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianCanvas,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = prize.title, style = MaterialTheme.typography.titleLarge, color = SnowWhite)
                    Text(text = prize.subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (canAfford) "Ready to claim!" else "$pointsNeeded more pts needed",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canAfford) ScanMint else SlateLight
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (canAfford) ScanMint else HyperCoral,
                        trackColor = ObsidianCardElevated
                    )
                }

                Button(
                    onClick = onClickRedeem,
                    enabled = canAfford,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("redeem_prize_${prize.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) ScanMint else ObsidianCardElevated,
                        contentColor = if (canAfford) ObsidianCanvas else SlateMuted,
                        disabledContainerColor = ObsidianCardElevated,
                        disabledContentColor = SlateMuted
                    )
                ) {
                    Icon(
                        imageVector = if (canAfford) Icons.Filled.CardGiftcard else Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canAfford) "Redeem for ${prize.pointsCost} pts" else "Earn $pointsNeeded more pts",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

fun prizeDrawableForKey(key: String): Int {
    return when (key) {
        "tech" -> R.drawable.img_prize_tech_1796841998682
        "merch" -> R.drawable.img_prize_merch_1796841998211
        else -> R.drawable.img_prize_giftcard_1796841996754
    }
}
