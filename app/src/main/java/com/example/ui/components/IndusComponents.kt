package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.TxType
import com.example.model.WalletTransaction
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CoralRoseContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.IndigoSwap
import com.example.ui.theme.IndigoSwapContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SapphireContainer
import com.example.ui.theme.SapphireCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ActionFeedback
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

fun currencyAccentColor(currency: CurrencyType): Color = when (currency) {
    CurrencyType.JAX -> EmeraldMint
    CurrencyType.INR -> SaffronAmber
    CurrencyType.USD -> SapphireCyan
}

fun currencyContainerColor(currency: CurrencyType): Color = when (currency) {
    CurrencyType.JAX -> EmeraldMintContainer
    CurrencyType.INR -> SaffronContainer
    CurrencyType.USD -> SapphireContainer
}

@Composable
fun IndusDiamondMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    animated: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "indus_mark")
    val glowAlpha by if (animated) {
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glow",
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.4f) }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Soft radial aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ChampagneGold.copy(alpha = glowAlpha * 0.5f),
                    EmeraldMint.copy(alpha = glowAlpha * 0.25f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = Offset(cx, cy),
        )

        // Outer diamond
        val diamond = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.90f, cy)
            lineTo(cx, h * 0.92f)
            lineTo(w * 0.10f, cy)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                colors = listOf(ChampagneGoldBright, EmeraldMint, SapphireCyan),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            ),
        )

        // Inner obsidian core
        val inner = Path().apply {
            moveTo(cx, h * 0.24f)
            lineTo(w * 0.72f, cy)
            lineTo(cx, h * 0.76f)
            lineTo(w * 0.28f, cy)
            close()
        }
        drawPath(path = inner, color = Color(0xFF0A0F1A))

        // Vertical golden Indus pillar
        drawLine(
            brush = Brush.verticalGradient(listOf(ChampagneGoldBright, EmeraldMint)),
            start = Offset(cx, h * 0.30f),
            end = Offset(cx, h * 0.70f),
            strokeWidth = w * 0.075f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CurrencyBadge(
    currency: CurrencyType,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val accent = currencyAccentColor(currency)
    val bg = currencyContainerColor(currency)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.26f), bg)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (currency == CurrencyType.JAX) {
            Canvas(modifier = Modifier.size(size * 0.52f)) {
                val w = this.size.width
                val h = this.size.height
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.06f)
                    lineTo(w * 0.92f, h / 2f)
                    lineTo(w / 2f, h * 0.94f)
                    lineTo(w * 0.08f, h / 2f)
                    close()
                }
                drawPath(
                    path = p,
                    brush = Brush.linearGradient(listOf(ChampagneGoldBright, EmeraldMint)),
                )
            }
        } else {
            Text(
                text = currency.symbol,
                color = accent,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.48f).sp,
            )
        }
    }
}

@Composable
fun SparklineChart(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val range = (maxVal - minVal).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (points.size - 1)
        val padY = size.height * 0.14f
        val chartH = size.height - padY * 2f

        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { i, v ->
            val x = i * stepX
            val normalized = (v - minVal) / range
            val y = if (maxVal == minVal) size.height / 2f else size.height - padY - (normalized * chartH)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevNorm = (points[i - 1] - minVal) / range
                val prevY = if (maxVal == minVal) size.height / 2f else size.height - padY - (prevNorm * chartH)
                val midX = (prevX + x) / 2f
                path.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
            if (i == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.28f), Color.Transparent)
            ),
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun AdminVerifiedBadge(
    label: String = "ADMIN · sanpr11",
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ChampagneGoldContainer,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "Verified Admin",
                tint = ChampagneGoldBright,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGoldBright,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun TransactionRow(
    tx: WalletTransaction,
    currentUserId: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIncoming = tx.isIncomingFor(currentUserId)
    val isSwap = tx.txType == TxType.SWAP
    val isMint = tx.txType == TxType.ADMIN_MINT

    val (icon, iconTint, iconBg) = when {
        isMint -> Triple(Icons.Rounded.AutoAwesome, ChampagneGoldBright, ChampagneGoldContainer)
        isSwap -> Triple(Icons.Rounded.SwapHoriz, IndigoSwap, IndigoSwapContainer)
        isIncoming -> Triple(Icons.AutoMirrored.Rounded.CallReceived, EmeraldMint, EmeraldMintContainer)
        else -> Triple(Icons.AutoMirrored.Rounded.CallMade, CoralRose, CoralRoseContainer)
    }

    val title = when {
        isMint && tx.recipientId == currentUserId -> "Treasury Mint (@${tx.senderHandle})"
        isMint -> "Minted to @${tx.recipientHandle}"
        isSwap -> "Swapped ${tx.sourceCurrency.code} → ${tx.destCurrency?.code ?: ""}"
        isIncoming -> "From @${tx.senderHandle}"
        else -> "To @${tx.recipientHandle}"
    }

    val amountPrefix = when {
        isSwap -> ""
        isIncoming || (isMint && tx.recipientId == currentUserId) -> "+"
        else -> "-"
    }

    val amountColor = when {
        isMint -> ChampagneGoldBright
        isSwap -> IndigoSwap
        isIncoming -> EmeraldMint
        else -> TextPrimary
    }

    val formattedAmount = if (hideBalances) {
        "••••"
    } else if (isSwap && tx.destCurrency != null && tx.toAmount != null) {
        "+${CurrencyFormat.formatAmount(tx.toAmount, tx.destCurrency!!, withCodeForJax = false)}"
    } else {
        "$amountPrefix${CurrencyFormat.formatAmount(tx.amount, tx.sourceCurrency)}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("tx_row_${tx.id}"),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tx.txType.label,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = CurrencyFormat.formatTimestamp(tx.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                    )
                    if (!tx.note.isNullOrBlank()) {
                        Text(
                            text = "· ${tx.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedAmount,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = amountColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isMint) "FREE MINT" else if (isSwap) "-${CurrencyFormat.formatAmount(tx.amount, tx.sourceCurrency, false)}" else tx.sourceCurrency.code,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (isMint) ChampagneGold else TextMuted,
                )
            }
        }
    }
}

@Composable
fun QrCodeCard(
    payload: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 210.dp,
) {
    val qrBitmap = remember(payload) {
        generateQrBitmap(payload, 512)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(3.dp, ChampagneGold.copy(alpha = 0.7f)),
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (qrBitmap != null) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Indus wallet receive QR code",
                    modifier = Modifier.size(sizeDp),
                )
            } else {
                Text(
                    text = "QR unavailable",
                    color = Color.Black,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? = try {
    val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bitmap.setPixel(
                x,
                y,
                if (matrix[x, y]) AndroidColor.parseColor("#0B101D") else AndroidColor.WHITE,
            )
        }
    }
    bitmap
} catch (_: Exception) {
    null
}

@Composable
fun FeedbackBanner(
    feedback: ActionFeedback?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = feedback != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier,
    ) {
        if (feedback != null) {
            val isSuccess = feedback is ActionFeedback.Success
            val accent = if (isSuccess) EmeraldMint else CoralRose
            val bg = if (isSuccess) EmeraldMintContainer else CoralRoseContainer
            val title = when (feedback) {
                is ActionFeedback.Success -> feedback.title
                is ActionFeedback.Error -> "Action Failed"
            }
            val body = when (feedback) {
                is ActionFeedback.Success -> feedback.detail
                is ActionFeedback.Error -> feedback.message
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(18.dp),
                color = bg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SheetTopBar(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("sheet_close_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Close",
                tint = TextPrimary,
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
