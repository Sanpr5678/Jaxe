package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.BiometricAuthHelper
import com.example.data.VaultPreferences
import com.example.model.ADMIN_HANDLE
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.WalletAccount
import com.example.ui.components.AdminVerifiedBadge
import com.example.ui.components.IndusDiamondMark
import com.example.ui.components.currencyAccentColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileSecurityScreen(
    wallet: WalletAccount,
    email: String?,
    isAdmin: Boolean,
    preferences: VaultPreferences,
    onUpdateDisplayName: (String, () -> Unit) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSetConfirmSendsBio: (Boolean) -> Unit,
    onSetHideBalances: (Boolean) -> Unit,
    onSetPreferredCurrency: (CurrencyType) -> Unit,
    onLockNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val bioCap = remember(context) { BiometricAuthHelper.checkCapability(context) }
    var showEditName by remember { mutableStateOf(false) }
    var nameInput by remember(wallet.displayName) { mutableStateOf(wallet.displayName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Security & Profile",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
            )
        }

        // Identity Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, if (isAdmin) ChampagneGold.copy(alpha = 0.6f) else ObsidianOutline),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ObsidianSurfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            IndusDiamondMark(size = 38.dp, animated = false)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wallet.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "@${wallet.handle}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAdmin) ChampagneGoldBright else EmeraldMint,
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditName = true },
                            modifier = Modifier.testTag("edit_profile_name_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit display name", tint = ChampagneGoldBright)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = wallet.walletCode,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        if (isAdmin) {
                            AdminVerifiedBadge(label = "ADMIN · @$ADMIN_HANDLE")
                        }
                    }
                }
            }
        }

        // Biometric Security Controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(20.dp))
                        Text("Biometric Protection", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    Text(
                        text = bioCap.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bioCap.canAuthenticate) EmeraldMint else TextSecondary,
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "App Vault Lock",
                        subtitle = "Require fingerprint, face, or PIN when opening Indus",
                        checked = preferences.biometricLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && bioCap.canAuthenticate) {
                                BiometricAuthHelper.authenticate(
                                    context = context,
                                    title = "Enable Vault Lock",
                                    subtitle = "Confirm identity to activate biometric lock",
                                    onSuccess = { onSetBiometricLock(true) },
                                    onError = {},
                                )
                            } else {
                                onSetBiometricLock(enabled)
                            }
                        },
                        testTag = "biometric_lock_switch",
                    )

                    HorizontalDivider(color = ObsidianOutline)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Lock,
                        title = "Confirm Sends with Biometrics",
                        subtitle = "Verify identity before transferring funds",
                        checked = preferences.confirmSendsWithBiometric,
                        onCheckedChange = onSetConfirmSendsBio,
                        testTag = "biometric_send_switch",
                    )

                    HorizontalDivider(color = ObsidianOutline)

                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Privacy Mode",
                        subtitle = "Hide balances across dashboard and activity",
                        checked = preferences.hideBalances,
                        onCheckedChange = onSetHideBalances,
                        testTag = "privacy_mode_switch",
                    )

                    if (preferences.biometricLockEnabled) {
                        OutlinedButton(
                            onClick = onLockNow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Lock Vault Now", color = EmeraldMint)
                        }
                    }
                }
            }
        }

        // Default Display Currency
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Portfolio Currency", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyType.entries.forEach { curr ->
                            val active = preferences.preferredCurrency == curr
                            val accent = currencyAccentColor(curr)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetPreferredCurrency(curr) },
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
                                        .padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Exchange Rates Reference Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Indus Reference Exchange Rates", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    RateRow(CurrencyFormat.formatRate(CurrencyType.JAX, CurrencyType.INR))
                    RateRow(CurrencyFormat.formatRate(CurrencyType.USD, CurrencyType.INR))
                    RateRow(CurrencyFormat.formatRate(CurrencyType.USD, CurrencyType.JAX))
                    Text(
                        text = if (isAdmin) {
                            "Signed in as verified @$ADMIN_HANDLE admin with free currency mint privileges."
                        } else {
                            "Treasury minting is reserved exclusively for the verified @$ADMIN_HANDLE admin account."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAdmin) ChampagneGoldBright else TextMuted,
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CoralRose.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralRose, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = CoralRose, fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = ObsidianBase,
            title = { Text("Edit Display Name", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 50) nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = indusTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                Button(
                    onClick = { onUpdateDisplayName(nameInput) { showEditName = false } },
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = OnGold),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ChampagneGoldBright, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnGold,
                checkedTrackColor = ChampagneGold,
                uncheckedTrackColor = ObsidianSurfaceElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun RateRow(text: String) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.labelMedium,
        color = EmeraldMint,
    )
}
