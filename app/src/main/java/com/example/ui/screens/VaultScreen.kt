package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PointTransactionEntity
import com.example.data.RedemptionEntity
import com.example.ui.MainUiState
import com.example.ui.theme.GoldPerk
import com.example.ui.theme.HyperCoral
import com.example.ui.theme.HyperCoralSoft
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
fun VaultScreen(
    uiState: MainUiState,
    onCodeCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "vault_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Rewards Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SnowWhite
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("vault_tab_vouchers")
                    ) {
                        Text("My Prizes (${uiState.redemptions.size})")
                    }
                    SegmentedButton(
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("vault_tab_ledger")
                    ) {
                        Text("Points Ledger (${uiState.transactions.size})")
                    }
                }
            }
        }

        if (selectedSegment == 0) {
            if (uiState.redemptions.isEmpty()) {
                item(key = "empty_vouchers") {
                    VaultEmptyState(
                        icon = Icons.Filled.CardGiftcard,
                        title = "No redeemed prizes yet",
                        description = "Follow TikTok profiles with the ML Kit OCR overlay to earn points, then claim vouchers in the Prizes tab."
                    )
                }
            } else {
                items(uiState.redemptions, key = { it.id }) { redemption ->
                    VoucherCard(
                        redemption = redemption,
                        formattedDate = dateFormat.format(Date(redemption.redeemedAt)),
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(redemption.voucherCode))
                            onCodeCopied(redemption.voucherCode)
                        }
                    )
                }
            }
        } else {
            if (uiState.transactions.isEmpty()) {
                item(key = "empty_ledger") {
                    VaultEmptyState(
                        icon = Icons.Filled.ReceiptLong,
                        title = "No points activity yet",
                        description = "Every OCR-verified follow reward and prize redemption will appear here."
                    )
                }
            } else {
                items(uiState.transactions, key = { it.id }) { tx ->
                    TransactionRow(
                        tx = tx,
                        formattedDate = dateFormat.format(Date(tx.timestamp))
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun VoucherCard(
    redemption: RedemptionEntity,
    formattedDate: String,
    onCopy: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, ScanMint.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = prizeDrawableForKey(redemption.imageKey)),
                    contentDescription = stringResource(R.string.cd_prize_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = redemption.prizeTitle, style = MaterialTheme.typography.titleMedium, color = SnowWhite)
                    Text(
                        text = "Redeemed $formattedDate • ${redemption.pointsSpent} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }

            Surface(
                color = ObsidianCanvas,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "VOUCHER CODE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(text = redemption.voucherCode, style = MaterialTheme.typography.titleMedium, color = ScanMint)
                    }
                    FilledTonalButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_voucher_${redemption.id}")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_copy_code))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: PointTransactionEntity,
    formattedDate: String
) {
    val isEarn = tx.pointsDelta >= 0

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (isEarn) ScanMintSoft else HyperCoralSoft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = if (isEarn) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = if (isEarn) ScanMint else HyperCoral,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(text = tx.title, style = MaterialTheme.typography.titleSmall, color = SnowWhite)
                Text(text = "${tx.subtitle} • $formattedDate", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            }

            Text(
                text = if (isEarn) "+${tx.pointsDelta}" else "${tx.pointsDelta}",
                style = MaterialTheme.typography.titleMedium,
                color = if (isEarn) GoldPerk else HyperCoral
            )
        }
    }
}

@Composable
private fun VaultEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = ObsidianCardElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SlateLight,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = SnowWhite)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
    }
}
