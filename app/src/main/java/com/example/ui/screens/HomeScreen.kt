package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VaultPreferences
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.WalletAccount
import com.example.model.WalletTransaction
import com.example.ui.components.AdminVerifiedBadge
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.IndusDiamondMark
import com.example.ui.components.SparklineChart
import com.example.ui.components.TransactionRow
import com.example.ui.components.currencyAccentColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.IndigoSwap
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnGold
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    wallet: WalletAccount,
    isAdmin: Boolean,
    transactions: List<WalletTransaction>,
    preferences: VaultPreferences,
    onToggleHideBalances: () -> Unit,
    onSelectPortfolioCurrency: (CurrencyType) -> Unit,
    onOpenSend: (CurrencyType) -> Unit,
    onOpenReceive: (CurrencyType) -> Unit,
    onOpenSwap: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenAdmin: () -> Unit,
    onTransactionClick: (WalletTransaction) -> Unit,
) {
    val portfolioCurrency = preferences.preferredCurrency
    val totalValue = wallet.totalIn(portfolioCurrency)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IndusDiamondMark(size = 36.dp)
                    Column {
                        Text(
                            text = wallet.displayName.ifBlank { "Indus Wallet" },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "@${wallet.handle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAdmin) ChampagneGoldBright else EmeraldMint,
                        )
                    }
                }
                if (isAdmin) {
                    AdminVerifiedBadge(
                        label = "ADMIN · @sanpr11",
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenAdmin)
                            .testTag("home_admin_badge"),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianOutline),
                    ) {
                        Text(
                            text = wallet.walletCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Hero Vault Card
        item {
            PortfolioVaultCard(
                totalValue = totalValue,
                selectedCurrency = portfolioCurrency,
                hideBalances = preferences.hideBalances,
                onToggleHide = onToggleHideBalances,
                onSelectCurrency = onSelectPortfolioCurrency,
            )
        }

        // Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionButton(
                    icon = Icons.AutoMirrored.Rounded.CallMade,
                    label = "Send",
                    container = ChampagneGold,
                    content = OnGold,
                    onClick = { onOpenSend(portfolioCurrency) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_send_button"),
                )
                QuickActionButton(
                    icon = Icons.AutoMirrored.Rounded.CallReceived,
                    label = "Receive",
                    container = ObsidianSurfaceElevated,
                    content = EmeraldMint,
                    borderColor = EmeraldMint.copy(alpha = 0.45f),
                    onClick = { onOpenReceive(portfolioCurrency) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_receive_button"),
                )
                QuickActionButton(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Swap",
                    container = ObsidianSurfaceElevated,
                    content = IndigoSwap,
                    borderColor = IndigoSwap.copy(alpha = 0.45f),
                    onClick = onOpenSwap,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_swap_button"),
                )
            }
        }

        // Admin Quick Mint Banner (visible exclusively for verified sanpr11 admin)
        if (isAdmin) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenAdmin)
                        .testTag("admin_quick_mint_banner"),
                    shape = RoundedCornerShape(20.dp),
                    color = ChampagneGoldContainer,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ChampagneGold.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Admin Mint",
                                tint = ChampagneGoldBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "sanpr11 Admin Treasury",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = "Add free JAX, INR (₹), or USD ($) to any wallet instantly",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Admin Console",
                            tint = ChampagneGoldBright,
                        )
                    }
                }
            }
        }

        // Currencies section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your Assets",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Reference Rates",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CurrencyType.entries.forEach { currency ->
                    AssetRowCard(
                        currency = currency,
                        balance = wallet.balanceOf(currency),
                        hideBalances = preferences.hideBalances,
                        onClick = { onOpenSend(currency) },
                    )
                }
            }
        }

        // Recent Activity Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                TextButton(
                    onClick = onOpenActivity,
                    modifier = Modifier.testTag("see_all_activity_button"),
                ) {
                    Text("See All", color = ChampagneGoldBright)
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "No transactions yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = if (isAdmin) {
                                "Tap sanpr11 Admin Treasury above to mint free JAX, ₹, or $."
                            } else {
                                "Share your @${wallet.handle} or QR code to receive JAX, ₹, or $."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(transactions.take(5), key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                TransactionRow(
                    tx = tx,
                    currentUserId = wallet.userId,
                    hideBalances = preferences.hideBalances,
                    onClick = { onTransactionClick(tx) },
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun PortfolioVaultCard(
    totalValue: Double,
    selectedCurrency: CurrencyType,
    hideBalances: Boolean,
    onToggleHide: () -> Unit,
    onSelectCurrency: (CurrencyType) -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_hero_1798550805560)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(ChampagneGold.copy(alpha = 0.55f), EmeraldMint.copy(alpha = 0.35f), ObsidianOutline)
            ),
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_vault_hero_1798550805560,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = 0.24f,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianVoid.copy(alpha = 0.22f),
                                ObsidianVoid.copy(alpha = 0.78f),
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TOTAL PORTFOLIO VALUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        letterSpacing = 1.2.sp,
                    )
                    IconButton(
                        onClick = onToggleHide,
                        modifier = Modifier.testTag("toggle_balance_visibility"),
                    ) {
                        Icon(
                            imageVector = if (hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                AnimatedContent(
                    targetState = if (hideBalances) "••••••••" else CurrencyFormat.formatAmount(totalValue, selectedCurrency),
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "total_balance_anim",
                ) { displayText ->
                    Text(
                        text = displayText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        color = TextPrimary,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CurrencyType.entries.forEach { curr ->
                        val active = curr == selectedCurrency
                        val accent = currencyAccentColor(curr)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectCurrency(curr) }
                                .testTag("portfolio_curr_${curr.code.lowercase()}"),
                            shape = RoundedCornerShape(50),
                            color = if (active) accent.copy(alpha = 0.22f) else ObsidianVoid.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (active) accent else ObsidianOutline,
                            ),
                        ) {
                            Text(
                                text = "${curr.symbol} ${curr.code}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) accent else TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    borderColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = borderColor?.let { BorderStroke(1.dp, it) },
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = content,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AssetRowCard(
    currency: CurrencyType,
    balance: Double,
    hideBalances: Boolean,
    onClick: () -> Unit,
) {
    val accent = currencyAccentColor(currency)
    val inrEq = CurrencyFormat.convert(balance, currency, CurrencyType.INR)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("asset_card_${currency.code.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CurrencyBadge(currency = currency, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currency.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = when (currency) {
                        CurrencyType.JAX -> "1 JAX = ₹10.00"
                        CurrencyType.INR -> "Indian Fiat · ₹"
                        CurrencyType.USD -> "1 USD = ₹83.00"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
            SparklineChart(
                points = currency.sparkline,
                color = accent,
                modifier = Modifier
                    .width(56.dp)
                    .height(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hideBalances) "••••" else CurrencyFormat.formatAmount(balance, currency, withCodeForJax = false),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary,
                )
                Text(
                    text = if (hideBalances) "•••" else if (currency == CurrencyType.INR) "INR" else "≈ ${CurrencyFormat.formatAmount(inrEq, CurrencyType.INR)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (currency == CurrencyType.JAX) EmeraldMint else TextMuted,
                )
            }
        }
    }
}
