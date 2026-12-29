package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.BiometricAuthHelper
import com.example.ui.components.IndusDiamondMark
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BiometricLockScreen(
    handle: String?,
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var authError by remember { mutableStateOf<String?>(null) }

    val capability = remember(context) { BiometricAuthHelper.checkCapability(context) }

    fun triggerPrompt() {
        authError = null
        if (!capability.canAuthenticate) {
            authError = "${capability.label}. Unlocking vault temporarily."
            onUnlocked()
            return
        }
        BiometricAuthHelper.authenticate(
            context = context,
            title = "Unlock Indus Vault",
            subtitle = if (!handle.isNullOrBlank()) "Verify identity for @$handle" else "Authenticate to access your balances",
            onSuccess = onUnlocked,
            onError = { msg -> authError = msg },
        )
    }

    LaunchedEffect(Unit) {
        if (capability.canAuthenticate) {
            triggerPrompt()
        }
    }

    val pulse = rememberInfiniteTransition(label = "bio_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianVoid, ColorPaletteVaultBg, ObsidianVoid)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            IndusDiamondMark(size = 54.dp)

            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    drawCircle(
                        color = EmeraldMint.copy(alpha = 0.14f),
                        radius = maxR * ringScale,
                        center = center,
                    )
                    drawCircle(
                        color = ChampagneGold.copy(alpha = 0.25f),
                        radius = maxR * (0.55f + (ringScale - 0.65f) * 0.5f),
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = "Biometric lock icon",
                    tint = EmeraldMint,
                    modifier = Modifier.size(64.dp),
                )
            }

            Text(
                text = "Indus Vault Locked",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (!handle.isNullOrBlank()) {
                    "Authenticate with fingerprint, face, or device PIN to unlock @$handle."
                } else {
                    "Authenticate with your biometric sensor or device PIN to continue."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (authError != null) {
                Text(
                    text = authError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralRose,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { triggerPrompt() },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = OnGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("biometric_unlock_button"),
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (capability.canAuthenticate) "Unlock with Biometrics" else "Continue to Vault",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            TextButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("lock_sign_out_button"),
            ) {
                Text(
                    text = "Switch Google Account",
                    color = TextSecondary,
                )
            }
        }
    }
}

private val ColorPaletteVaultBg = androidx.compose.ui.graphics.Color(0xFF0E1728)
