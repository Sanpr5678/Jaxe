package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.TxType
import com.example.model.WalletTransaction
import com.example.ui.components.SheetTopBar
import com.example.ui.components.TransactionRow
import com.example.ui.components.currencyAccentColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class ActivityFilter(val label: String) {
    ALL("All"),
    RECEIVED("Received"),
    SENT("Sent"),
    SWAPS("Swaps"),
    MINT("Admin Mint"),
}

@Composable
fun ActivityScreen(
    currentUserId: String,
    transactions: List<WalletTransaction>,
    hideBalances: Boolean,
    onTransactionClick: (WalletTransaction) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var selectedCurrency by remember { mutableStateOf<CurrencyType?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(transactions, selectedFilter, selectedCurrency, query, currentUserId) {
        transactions.filter { tx ->
            val matchType = when (selectedFilter) {
                ActivityFilter.ALL -> true
                ActivityFilter.RECEIVED -> tx.txType == TxType.TRANSFER && tx.recipientId == currentUserId
                ActivityFilter.SENT -> tx.txType == TxType.TRANSFER && tx.senderId == currentUserId
                ActivityFilter.SWAPS -> tx.txType == TxType.SWAP
                ActivityFilter.MINT -> tx.txType == TxType.ADMIN_MINT
            }
            val matchCurrency = selectedCurrency == null ||
                tx.sourceCurrency == selectedCurrency ||
                tx.destCurrency == selectedCurrency
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.senderHandle.lowercase().contains(q) ||
                tx.recipientHandle.lowercase().contains(q) ||
                (tx.note?.lowercase()?.contains(q) == true) ||
                tx.id.lowercase().contains(q)
            matchType && matchCurrency && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Transaction History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "${transactions.size} verified ledger entries",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search @handle, memo, or TX ID") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                singleLine = true,
                colors = indusTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActivityFilter.entries.forEach { filter ->
                    val active = filter == selectedFilter
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedFilter = filter }
                            .testTag("filter_${filter.name.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (active) ChampagneGold.copy(alpha = 0.22f) else ObsidianSurface,
                        border = BorderStroke(1.dp, if (active) ChampagneGold else ObsidianOutline),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) ChampagneGoldBright else TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterCurrencyChip(
                    label = "All",
                    active = selectedCurrency == null,
                    accent = ChampagneGoldBright,
                    onClick = { selectedCurrency = null },
                )
                CurrencyType.entries.forEach { curr ->
                    FilterCurrencyChip(
                        label = "${curr.symbol} ${curr.code}",
                        active = selectedCurrency == curr,
                        accent = currencyAccentColor(curr),
                        onClick = { selectedCurrency = if (selectedCurrency == curr) null else curr },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                        Text("No matching transactions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Try adjusting your filters or search query.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                TransactionRow(
                    tx = tx,
                    currentUserId = currentUserId,
                    hideBalances = hideBalances,
                    onClick = { onTransactionClick(tx) },
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun FilterCurrencyChip(
    label: String,
    active: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.2f) else ObsidianSurface,
        border = BorderStroke(1.dp, if (active) accent else ObsidianOutline),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionReceiptSheet(
    tx: WalletTransaction,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var copied by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTopBar(
                title = "Transaction Receipt",
                subtitle = tx.txType.label,
                onClose = onDismiss,
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReceiptRow("Status", tx.status, EmeraldMint)
                    HorizontalDivider(color = ObsidianOutline)
                    ReceiptRow("Type", tx.txType.label)
                    ReceiptRow("From", "@${tx.senderHandle}")
                    ReceiptRow("To", "@${tx.recipientHandle}")
                    ReceiptRow("Amount", CurrencyFormat.formatAmount(tx.amount, tx.sourceCurrency), ChampagneGoldBright)
                    if (tx.destCurrency != null && tx.toAmount != null) {
                        ReceiptRow("Received", CurrencyFormat.formatAmount(tx.toAmount, tx.destCurrency!!), EmeraldMint)
                    }
                    ReceiptRow("Date", CurrencyFormat.formatTimestamp(tx.createdAt))
                    if (!tx.note.isNullOrBlank()) {
                        ReceiptRow("Memo", tx.note)
                    }
                    ReceiptRow("TX ID", tx.id.take(18) + if (tx.id.length > 18) "…" else "")
                }
            }

            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Indus TX ID", tx.id))
                    copied = true
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = ChampagneGoldBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (copied) "TX ID Copied" else "Copy Full TX ID", color = ChampagneGoldBright)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
