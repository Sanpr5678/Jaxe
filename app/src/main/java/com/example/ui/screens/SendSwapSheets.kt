package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.BiometricAuthHelper
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.HandleEntry
import com.example.model.WalletAccount
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.QrCodeCard
import com.example.ui.components.SheetTopBar
import com.example.ui.components.currencyAccentColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoSwap
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendFundsSheet(
    wallet: WalletAccount,
    initialCurrency: CurrencyType,
    directory: List<HandleEntry>,
    confirmWithBiometric: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSend: (recipientHandle: String, currency: CurrencyType, amount: Double, note: String?, onDone: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var recipientInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val available = wallet.balanceOf(selectedCurrency)
    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val sanitizedRecipient = CurrencyFormat.sanitizeHandle(recipientInput)
    val suggestions = remember(directory, wallet.userId) {
        directory.filter { it.userId != wallet.userId }.take(8)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTopBar(
                title = "Send Funds",
                subtitle = "Transfer JAX, INR (₹), or USD ($) instantly",
                onClose = onDismiss,
            )

            // Currency selector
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
                            .clickable {
                                selectedCurrency = curr
                                validationError = null
                            }
                            .testTag("send_curr_${curr.code.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) accent.copy(alpha = 0.2f) else ObsidianSurface,
                        border = BorderStroke(1.dp, if (active) accent else ObsidianOutline),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "${curr.symbol} ${curr.code}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) accent else TextPrimary,
                            )
                            Text(
                                text = CurrencyFormat.formatAmount(wallet.balanceOf(curr), curr, false),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            // Recipient input
            OutlinedTextField(
                value = recipientInput,
                onValueChange = {
                    recipientInput = it
                    validationError = null
                },
                label = { Text("Recipient @handle") },
                placeholder = { Text("e.g. sanpr11 or rohan42") },
                prefix = { Text("@", color = ChampagneGoldBright) },
                singleLine = true,
                colors = indusTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_recipient_input"),
            )

            if (suggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggestions.forEach { entry ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    recipientInput = entry.handle
                                    validationError = null
                                },
                            shape = RoundedCornerShape(50),
                            color = if (entry.verifiedAdmin) ChampagneGoldContainer else ObsidianSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (entry.verifiedAdmin) ChampagneGold.copy(alpha = 0.6f) else ObsidianOutline,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (entry.verifiedAdmin) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = ChampagneGoldBright,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = "@${entry.handle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (entry.verifiedAdmin) ChampagneGoldBright else TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // Amount input
            OutlinedTextField(
                value = amountInput,
                onValueChange = { value ->
                    if (value.isEmpty() || value.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountInput = value
                        validationError = null
                    }
                },
                label = { Text("Amount (${selectedCurrency.code})") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "${selectedCurrency.symbol} ",
                        color = currencyAccentColor(selectedCurrency),
                        fontWeight = FontWeight.Bold,
                    )
                },
                trailingIcon = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (available > 0) {
                                    amountInput = String.format(java.util.Locale.US, "%.2f", available)
                                    validationError = null
                                }
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianSurfaceElevated,
                    ) {
                        Text(
                            text = "MAX",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = indusTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_amount_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Available: ${CurrencyFormat.formatAmount(available, selectedCurrency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                if (parsedAmount > 0 && selectedCurrency != CurrencyType.INR) {
                    val eq = CurrencyFormat.convert(parsedAmount, selectedCurrency, CurrencyType.INR)
                    Text(
                        text = "≈ ${CurrencyFormat.formatAmount(eq, CurrencyType.INR)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldMint,
                    )
                }
            }

            // Note input
            OutlinedTextField(
                value = noteInput,
                onValueChange = { if (it.length <= 140) noteInput = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("Dinner, rent, crypto payout...") },
                singleLine = true,
                colors = indusTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralRose,
                )
            }

            Button(
                onClick = {
                    when {
                        sanitizedRecipient.length < 3 ->
                            validationError = "Enter a valid recipient @handle (at least 3 characters)."
                        sanitizedRecipient == wallet.handle ->
                            validationError = "You cannot send funds to yourself."
                        parsedAmount <= 0.0 ->
                            validationError = "Enter an amount greater than 0."
                        parsedAmount > available + 0.0001 ->
                            validationError = "Insufficient ${selectedCurrency.code} balance."
                        else -> {
                            validationError = null
                            val performSend = {
                                onSend(
                                    sanitizedRecipient,
                                    selectedCurrency,
                                    parsedAmount,
                                    noteInput.ifBlank { null },
                                    onDismiss,
                                )
                            }
                            if (confirmWithBiometric && BiometricAuthHelper.checkCapability(context).canAuthenticate) {
                                BiometricAuthHelper.authenticate(
                                    context = context,
                                    title = "Confirm Transfer",
                                    subtitle = "Send ${CurrencyFormat.formatAmount(parsedAmount, selectedCurrency)} to @$sanitizedRecipient",
                                    onSuccess = performSend,
                                    onError = { msg -> validationError = "Authentication cancelled: $msg" },
                                )
                            } else {
                                performSend()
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
                    .testTag("confirm_send_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = OnGold, strokeWidth = 2.dp)
                } else {
                    if (confirmWithBiometric) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (parsedAmount > 0) "Send ${CurrencyFormat.formatAmount(parsedAmount, selectedCurrency)}" else "Send Funds",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveFundsSheet(
    wallet: WalletAccount,
    initialCurrency: CurrencyType,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var copied by remember { mutableStateOf(false) }

    val qrPayload = "indus://pay?handle=${wallet.handle}&code=${wallet.walletCode}&currency=${selectedCurrency.code}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTopBar(
                title = "Receive Funds",
                subtitle = "Scan QR or share your @${wallet.handle}",
                onClose = onDismiss,
            )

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
                            .clickable { selectedCurrency = curr },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) accent.copy(alpha = 0.2f) else ObsidianSurface,
                        border = BorderStroke(1.dp, if (active) accent else ObsidianOutline),
                    ) {
                        Text(
                            text = "${curr.symbol} ${curr.code}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) accent else TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }

            QrCodeCard(payload = qrPayload, sizeDp = 210.dp)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "@${wallet.handle}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChampagneGoldBright,
                    )
                    Text(
                        text = wallet.walletCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        color = TextSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Indus Handle", "@${wallet.handle}"))
                        copied = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("copy_handle_button"),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = if (copied) EmeraldMint else ChampagneGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copied) "Copied!" else "Copy Handle",
                        color = if (copied) EmeraldMint else ChampagneGoldBright,
                    )
                }

                Button(
                    onClick = {
                        val shareText = "Send me ${selectedCurrency.code} (${selectedCurrency.symbol}) on Indus Wallet!\nHandle: @${wallet.handle}\nWallet Code: ${wallet.walletCode}"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Indus Wallet"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = OnGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_wallet_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapCurrencySheet(
    wallet: WalletAccount,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSwap: (from: CurrencyType, to: CurrencyType, fromAmount: Double, onDone: () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromCurrency by remember { mutableStateOf(CurrencyType.INR) }
    var toCurrency by remember { mutableStateOf(CurrencyType.JAX) }
    var amountInput by remember { mutableStateOf("") }
    var rotationTarget by remember { mutableFloatStateOf(0f) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val spinAngle by animateFloatAsState(targetValue = rotationTarget, label = "swap_spin")
    val available = wallet.balanceOf(fromCurrency)
    val fromAmount = amountInput.toDoubleOrNull() ?: 0.0
    val toAmount = CurrencyFormat.convert(fromAmount, fromCurrency, toCurrency)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTopBar(
                title = "Instant Swap",
                subtitle = "Convert seamlessly at Indus reference rates",
                onClose = onDismiss,
            )

            // From Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("YOU PAY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = "Bal: ${CurrencyFormat.formatAmount(available, fromCurrency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyType.entries.forEach { curr ->
                            val active = curr == fromCurrency
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (curr == toCurrency) toCurrency = fromCurrency
                                        fromCurrency = curr
                                        errorText = null
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (active) currencyAccentColor(curr).copy(alpha = 0.22f) else ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, if (active) currencyAccentColor(curr) else ObsidianOutline),
                            ) {
                                Text(
                                    text = "${curr.symbol} ${curr.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) currencyAccentColor(curr) else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountInput = it
                                errorText = null
                            }
                        },
                        placeholder = { Text("0.00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = indusTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("swap_amount_input"),
                    )
                }
            }

            // Animated Flip Button
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            val tmp = fromCurrency
                            fromCurrency = toCurrency
                            toCurrency = tmp
                            rotationTarget += 180f
                            errorText = null
                        }
                        .testTag("swap_flip_button"),
                    shape = CircleShape,
                    color = IndigoSwap.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, IndigoSwap),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Flip currencies",
                            tint = IndigoSwap,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(spinAngle),
                        )
                    }
                }
            }

            // To Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("YOU RECEIVE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = CurrencyFormat.formatRate(fromCurrency, toCurrency),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyType.entries.forEach { curr ->
                            val active = curr == toCurrency
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (curr == fromCurrency) fromCurrency = toCurrency
                                        toCurrency = curr
                                        errorText = null
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (active) currencyAccentColor(curr).copy(alpha = 0.22f) else ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, if (active) currencyAccentColor(curr) else ObsidianOutline),
                            ) {
                                Text(
                                    text = "${curr.symbol} ${curr.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) currencyAccentColor(curr) else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CurrencyBadge(currency = toCurrency, size = 36.dp)
                        Text(
                            text = CurrencyFormat.formatAmount(toAmount, toCurrency),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = EmeraldMint,
                        )
                    }
                }
            }

            if (errorText != null) {
                Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = CoralRose)
            }

            Button(
                onClick = {
                    when {
                        fromCurrency == toCurrency -> errorText = "Pick two different currencies."
                        fromAmount <= 0.0 -> errorText = "Enter an amount to swap."
                        fromAmount > available + 0.0001 -> errorText = "Insufficient ${fromCurrency.code} balance."
                        toAmount <= 0.0 -> errorText = "Converted amount is too small."
                        else -> {
                            errorText = null
                            onSwap(fromCurrency, toCurrency, fromAmount, onDismiss)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoSwap, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_swap_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Swap Now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun indusTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ChampagneGold,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = ChampagneGoldBright,
    unfocusedLabelColor = TextSecondary,
    cursorColor = ChampagneGoldBright,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = ObsidianSurface,
    unfocusedContainerColor = ObsidianSurface,
)
