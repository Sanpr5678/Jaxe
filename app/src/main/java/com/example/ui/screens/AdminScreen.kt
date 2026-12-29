package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ADMIN_HANDLE
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.TxType
import com.example.model.WalletAccount
import com.example.model.WalletTransaction
import com.example.ui.components.AdminVerifiedBadge
import com.example.ui.components.TransactionRow
import com.example.ui.components.currencyAccentColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnGold
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SapphireCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminScreen(
    adminWallet: WalletAccount,
    allWallets: List<WalletAccount>,
    transactions: List<WalletTransaction>,
    isBusy: Boolean,
    onMintCurrency: (targetHandle: String, currency: CurrencyType, amount: Double, note: String?, onDone: () -> Unit) -> Unit,
    onTransactionClick: (WalletTransaction) -> Unit,
) {
    var targetHandle by remember { mutableStateOf(ADMIN_HANDLE) }
    var selectedCurrency by remember { mutableStateOf(CurrencyType.JAX) }
    var amountInput by remember { mutableStateOf("1000") }
    var memoInput by remember { mutableStateOf("Free Treasury Credit · sanpr11") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val mintHistory = remember(transactions) {
        transactions.filter { it.txType == TxType.ADMIN_MINT }
    }
    val totalJax = remember(mintHistory) {
        mintHistory.filter { it.sourceCurrency == CurrencyType.JAX }.sumOf { it.amount }
    }
    val totalInr = remember(mintHistory) {
        mintHistory.filter { it.sourceCurrency == CurrencyType.INR }.sumOf { it.amount }
    }
    val totalUsd = remember(mintHistory) {
        mintHistory.filter { it.sourceCurrency == CurrencyType.USD }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = ChampagneGoldContainer,
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(ChampagneGoldBright, EmeraldMint.copy(alpha = 0.6f))),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AdminVerifiedBadge(label = "TREASURY CONSOLE · @$ADMIN_HANDLE")
                    Text(
                        text = "Free Currency Mint",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Credit JAX crypto, Indian Rupees (₹), or US Dollars ($) to your own wallet or any registered Indus user.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MintStatBox("Minted JAX", CurrencyFormat.formatAmount(totalJax, CurrencyType.JAX, false), EmeraldMint, Modifier.weight(1f))
                        MintStatBox("Minted ₹", CurrencyFormat.formatAmount(totalInr, CurrencyType.INR), SaffronAmber, Modifier.weight(1f))
                        MintStatBox("Minted $", CurrencyFormat.formatAmount(totalUsd, CurrencyType.USD), SapphireCyan, Modifier.weight(1f))
                    }
                }
            }
        }

        // Mint Form Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Add Funds Free",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )

                    // Currency Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CurrencyType.entries.forEach { curr ->
                            val active = curr == selectedCurrency
                            val accent = currencyAccentColor(curr)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedCurrency = curr }
                                    .testTag("admin_mint_curr_${curr.code.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) accent.copy(alpha = 0.22f) else ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, if (active) accent else ObsidianOutline),
                            ) {
                                Text(
                                    text = "${curr.symbol} ${curr.code}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) accent else TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp),
                                )
                            }
                        }
                    }

                    // Target Handle Input
                    OutlinedTextField(
                        value = targetHandle,
                        onValueChange = {
                            targetHandle = it
                            validationError = null
                        },
                        label = { Text("Target Wallet @handle") },
                        prefix = { Text("@", color = ChampagneGoldBright) },
                        singleLine = true,
                        colors = indusTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_target_handle_input"),
                    )

                    // Quick amount presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(500, 1000, 10000, 50000, 100000).forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        amountInput = preset.toString()
                                        validationError = null
                                    },
                                shape = RoundedCornerShape(50),
                                color = ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = "+${if (preset >= 1000) "${preset / 1000}K" else preset}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGoldBright,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    // Amount
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountInput = it
                                validationError = null
                            }
                        },
                        label = { Text("Amount (${selectedCurrency.code})") },
                        prefix = { Text("${selectedCurrency.symbol} ", color = currencyAccentColor(selectedCurrency)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = indusTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_mint_amount_input"),
                    )

                    // Memo
                    OutlinedTextField(
                        value = memoInput,
                        onValueChange = { if (it.length <= 140) memoInput = it },
                        label = { Text("Ledger Memo") },
                        singleLine = true,
                        colors = indusTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (validationError != null) {
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
                    }

                    Button(
                        onClick = {
                            val clean = CurrencyFormat.sanitizeHandle(targetHandle)
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            when {
                                clean.length < 3 -> validationError = "Enter a valid @handle."
                                amt <= 0.0 -> validationError = "Enter an amount greater than 0."
                                else -> {
                                    validationError = null
                                    onMintCurrency(clean, selectedCurrency, amt, memoInput.ifBlank { null }) {
                                        // keep form ready for next mint
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = OnGold,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("admin_mint_submit_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = OnGold, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Mint Currency Free", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Registered wallets directory (tap to select recipient!)
        if (allWallets.isNotEmpty()) {
            item {
                Text(
                    text = "Registered Wallets (${allWallets.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }
            items(allWallets, key = { it.userId }) { account ->
                val selected = CurrencyFormat.sanitizeHandle(targetHandle) == account.handle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { targetHandle = account.handle },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) ChampagneGoldContainer.copy(alpha = 0.7f) else ObsidianSurface,
                    border = BorderStroke(1.dp, if (selected) ChampagneGold else ObsidianOutline),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ObsidianSurfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (account.hasAdminRole) ChampagneGoldBright else EmeraldMint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "@${account.handle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (account.hasAdminRole) ChampagneGoldBright else TextPrimary,
                            )
                            Text(
                                text = account.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormat.formatAmount(account.balanceJax, CurrencyType.JAX),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = EmeraldMint,
                            )
                            Text(
                                text = "${CurrencyFormat.formatAmount(account.balanceInr, CurrencyType.INR)} · ${CurrencyFormat.formatAmount(account.balanceUsd, CurrencyType.USD)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }
        }

        // Mint Audit Log
        item {
            Text(
                text = "Mint Audit Log (${mintHistory.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        }
        items(mintHistory.take(15), key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
            TransactionRow(
                tx = tx,
                currentUserId = adminWallet.userId,
                hideBalances = false,
                onClick = { onTransactionClick(tx) },
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MintStatBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TextMuted)
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = accent,
                maxLines = 1,
            )
        }
    }
}
