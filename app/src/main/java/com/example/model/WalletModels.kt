package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

const val BOOTSTRAPPED_ADMIN_EMAIL = "ytr66202@gmail.com"
const val ADMIN_HANDLE = "sanpr11"

enum class CurrencyType(
    val code: String,
    val displayName: String,
    val symbol: String,
    val rateInInr: Double,
    val change24hPercent: Double,
    val sparkline: List<Float>,
) {
    JAX(
        code = "JAX",
        displayName = "Jax Coin",
        symbol = "◈",
        rateInInr = 10.0,
        change24hPercent = 4.82,
        sparkline = listOf(8.9f, 9.15f, 9.02f, 9.38f, 9.25f, 9.64f, 9.51f, 9.88f, 9.75f, 10.0f),
    ),
    INR(
        code = "INR",
        displayName = "Indian Rupee",
        symbol = "₹",
        rateInInr = 1.0,
        change24hPercent = 0.0,
        sparkline = listOf(1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f),
    ),
    USD(
        code = "USD",
        displayName = "US Dollar",
        symbol = "$",
        rateInInr = 83.0,
        change24hPercent = 0.14,
        sparkline = listOf(82.6f, 82.72f, 82.65f, 82.81f, 82.78f, 82.90f, 82.88f, 82.95f, 82.92f, 83.0f),
    );

    companion object {
        fun fromCode(raw: String?): CurrencyType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: JAX
    }
}

enum class TxType(val raw: String, val label: String) {
    TRANSFER("TRANSFER", "Transfer"),
    ADMIN_MINT("ADMIN_MINT", "Admin Mint"),
    SWAP("SWAP", "Swap");

    companion object {
        fun fromRaw(raw: String?): TxType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: TRANSFER
    }
}

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val walletCode: String = "",
    val role: String = "user",
    val balanceJax: Double = 0.0,
    val balanceInr: Double = 0.0,
    val balanceUsd: Double = 0.0,
    val lastTxId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val hasAdminRole: Boolean
        get() = role.equals("admin", ignoreCase = true)

    fun balanceOf(currency: CurrencyType): Double = when (currency) {
        CurrencyType.JAX -> balanceJax
        CurrencyType.INR -> balanceInr
        CurrencyType.USD -> balanceUsd
    }

    fun totalIn(target: CurrencyType): Double {
        val totalInr = balanceJax * CurrencyType.JAX.rateInInr +
            balanceInr * CurrencyType.INR.rateInInr +
            balanceUsd * CurrencyType.USD.rateInInr
        return totalInr / target.rateInInr
    }
}

@Keep
@IgnoreExtraProperties
data class HandleEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val walletCode: String = "",
    val verifiedAdmin: Boolean = false,
    val directoryVisible: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderHandle: String = "",
    val recipientId: String = "",
    val recipientHandle: String = "",
    val participantUids: List<String> = emptyList(),
    val type: String = TxType.TRANSFER.raw,
    val currency: String = CurrencyType.JAX.code,
    val amount: Double = 0.0,
    val toCurrency: String? = null,
    val toAmount: Double? = null,
    val note: String? = null,
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val txType: TxType get() = TxType.fromRaw(type)
    val sourceCurrency: CurrencyType get() = CurrencyType.fromCode(currency)
    val destCurrency: CurrencyType? get() = toCurrency?.let { CurrencyType.fromCode(it) }

    fun isIncomingFor(uid: String): Boolean = when (txType) {
        TxType.ADMIN_MINT -> recipientId == uid
        TxType.TRANSFER -> recipientId == uid && senderId != uid
        TxType.SWAP -> false
    }
}

object CurrencyFormat {
    fun convert(amount: Double, from: CurrencyType, to: CurrencyType): Double {
        if (from == to) return amount
        val inInr = amount * from.rateInInr
        return round2(inInr / to.rateInInr)
    }

    fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun formatAmount(amount: Double, currency: CurrencyType, withCodeForJax: Boolean = true): String {
        val absVal = abs(amount)
        val formatted = when (currency) {
            CurrencyType.INR -> {
                val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                    minimumFractionDigits = 2
                    maximumFractionDigits = 2
                }
                "₹${nf.format(absVal)}"
            }
            CurrencyType.USD -> {
                val nf = NumberFormat.getNumberInstance(Locale.US).apply {
                    minimumFractionDigits = 2
                    maximumFractionDigits = 2
                }
                "$${nf.format(absVal)}"
            }
            CurrencyType.JAX -> {
                val df = DecimalFormat("#,##0.00")
                if (withCodeForJax) "${df.format(absVal)} JAX" else "◈ ${df.format(absVal)}"
            }
        }
        return if (amount < 0) "-$formatted" else formatted
    }

    fun formatRate(from: CurrencyType, to: CurrencyType): String {
        val converted = convert(1.0, from, to)
        return "1 ${from.code} = ${formatAmount(converted, to)}"
    }

    fun formatTimestamp(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
    }

    fun formatDateGroup(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Today"
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
    }

    fun sanitizeHandle(input: String): String =
        input.trim().removePrefix("@").lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "")

    fun generateWalletCode(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }.uppercase(Locale.US).padEnd(8, '7')
        return "IND-${clean.substring(0, 4)}-${clean.substring(4, 8)}"
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
