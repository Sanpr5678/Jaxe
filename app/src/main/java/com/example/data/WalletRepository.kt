package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ADMIN_HANDLE
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CurrencyFormat
import com.example.model.CurrencyType
import com.example.model.HandleEntry
import com.example.model.TxType
import com.example.model.WalletAccount
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class WalletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access Indus Vault.")

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun ensureWalletExists(
        userId: String,
        displayNameFallback: String?,
        emailFallback: String?,
    ): Result<WalletAccount> {
        val walletRef = db.collection("wallets").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session mismatch; refusing cross-user wallet setup." }

            val existing = walletRef.get().await()
            if (existing.exists()) {
                val account = existing.toObject(
                    WalletAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ) ?: error("Wallet record could not be read.")
                // Ensure handle directory entry exists
                val handleRef = db.collection("handles").document(account.handle)
                if (!handleRef.get().await().exists()) {
                    handleRef.set(
                        mapOf(
                            "userId" to userId,
                            "handle" to account.handle,
                            "displayName" to account.displayName,
                            "walletCode" to account.walletCode,
                            "verifiedAdmin" to account.hasAdminRole,
                            "directoryVisible" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                return Result.success(account)
            }

            val isAdmin = isCurrentUserBootstrappedAdmin() ||
                db.collection("admins").document(userId).get().await().exists()

            val cleanName = (displayNameFallback?.trim()?.takeIf { it.isNotBlank() }
                ?: emailFallback?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Indus User").take(50)

            val candidateHandle = if (isAdmin) {
                ADMIN_HANDLE
            } else {
                generateUniqueHandle(userId, emailFallback, cleanName)
            }
            val walletCode = CurrencyFormat.generateWalletCode(userId)
            val role = if (isAdmin) "admin" else "user"

            val batch = db.batch()
            val walletPayload = mapOf(
                "userId" to userId,
                "handle" to candidateHandle,
                "displayName" to cleanName,
                "walletCode" to walletCode,
                "role" to role,
                "balanceJax" to 0.0,
                "balanceInr" to 0.0,
                "balanceUsd" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(walletRef, walletPayload)

            val handleRef = db.collection("handles").document(candidateHandle)
            val handlePayload = mapOf(
                "userId" to userId,
                "handle" to candidateHandle,
                "displayName" to cleanName,
                "walletCode" to walletCode,
                "verifiedAdmin" to isAdmin,
                "directoryVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(handleRef, handlePayload)

            if (isAdmin && isCurrentUserBootstrappedAdmin()) {
                val adminRef = db.collection("admins").document(userId)
                batch.set(
                    adminRef,
                    mapOf(
                        "userId" to userId,
                        "handle" to ADMIN_HANDLE,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()

            val created = walletRef.get().await().toObject(
                WalletAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: WalletAccount(
                id = userId,
                userId = userId,
                handle = candidateHandle,
                displayName = cleanName,
                walletCode = walletCode,
                role = role,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, walletRef.path)
            Result.failure(e)
        }
    }

    private suspend fun generateUniqueHandle(
        uid: String,
        email: String?,
        displayName: String,
    ): String {
        val seedBase = CurrencyFormat.sanitizeHandle(
            email?.substringBefore("@") ?: displayName
        ).let { base ->
            when {
                base == ADMIN_HANDLE -> "user_${uid.take(4).lowercase(Locale.US)}"
                base.length >= 3 -> base.take(18)
                else -> "indus"
            }
        }
        val primary = if (seedBase == ADMIN_HANDLE) "indus_${uid.take(5).lowercase(Locale.US)}" else seedBase
        val existing = db.collection("handles").document(primary).get().await()
        if (!existing.exists()) return primary

        val suffix = uid.filter { it.isLetterOrDigit() }.lowercase(Locale.US).take(4).ifBlank { "101" }
        val fallback = "${primary.take(18)}_$suffix"
        return if (fallback == ADMIN_HANDLE) "user_$suffix" else fallback
    }

    fun observeWallet(userId: String): Flow<WalletAccount?> = flow {
        val path = "wallets/$userId"
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        WalletAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDirectory(currentUserId: String): Flow<List<HandleEntry>> = flow {
        val path = "handles"
        emitAll(
            db.collection("handles")
                .whereEqualTo("directoryVisible", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HandleEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareByDescending<HandleEntry> { it.verifiedAdmin }.thenBy { it.handle })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllWalletsForAdmin(adminUserId: String): Flow<List<WalletAccount>> = flow {
        val path = "wallets"
        emitAll(
            db.collection("wallets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareByDescending<WalletAccount> { it.hasAdminRole }.thenBy { it.handle })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUserId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun lookupHandle(rawHandle: String): Result<HandleEntry?> {
        val clean = CurrencyFormat.sanitizeHandle(rawHandle)
        if (clean.length < 3 || clean.length > 24) {
            return Result.success(null)
        }
        val docRef = db.collection("handles").document(clean)
        return try {
            val snap = docRef.get().await()
            val entry = snap.toObject(
                HandleEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendFunds(
        senderWallet: WalletAccount,
        recipientHandleInput: String,
        currency: CurrencyType,
        amountRaw: Double,
        note: String?,
    ): Result<String> {
        val amount = CurrencyFormat.round2(amountRaw)
        val cleanHandle = CurrencyFormat.sanitizeHandle(recipientHandleInput)
        val cleanNote = note?.trim()?.takeIf { it.isNotBlank() }?.take(140)
        return try {
            val uid = requireUserId()
            check(uid == senderWallet.userId) { "Session mismatch." }
            require(cleanHandle.length in 3..24) { "Enter a valid recipient @handle (3–24 chars)." }
            require(amount > 0.0 && amount <= 1_000_000_000_000.0) { "Enter an amount greater than 0." }
            require(cleanHandle != senderWallet.handle) { "Cannot send funds to your own wallet." }

            val handleSnap = db.collection("handles").document(cleanHandle).get().await()
            val recipientEntry = handleSnap.toObject(
                HandleEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalArgumentException("No Indus wallet found for @$cleanHandle."))

            val recipientUid = recipientEntry.userId
            check(recipientUid != uid) { "Cannot send funds to your own wallet." }

            val currentSenderBal = senderWallet.balanceOf(currency)
            if (currentSenderBal + 0.0001 < amount) {
                return Result.failure(
                    IllegalStateException("Insufficient ${currency.code} balance (${CurrencyFormat.formatAmount(currentSenderBal, currency)} available).")
                )
            }

            val txRef = db.collection("transactions").document()
            val txId = txRef.id
            val senderRef = db.collection("wallets").document(uid)
            val recipientRef = db.collection("wallets").document(recipientUid)
            val fieldName = balanceFieldName(currency)

            val txPayload = buildMap<String, Any> {
                put("senderId", uid)
                put("senderHandle", senderWallet.handle)
                put("recipientId", recipientUid)
                put("recipientHandle", recipientEntry.handle)
                put("participantUids", listOf(uid, recipientUid))
                put("type", TxType.TRANSFER.raw)
                put("currency", currency.code)
                put("amount", amount)
                if (cleanNote != null) put("note", cleanNote)
                put("status", "COMPLETED")
                put("createdAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.update(
                senderRef,
                mapOf(
                    fieldName to FieldValue.increment(-amount),
                    "lastTxId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                recipientRef,
                mapOf(
                    fieldName to FieldValue.increment(amount),
                    "lastTxId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(txId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/transfer")
            Result.failure(e)
        }
    }

    suspend fun swapCurrency(
        wallet: WalletAccount,
        fromCurrency: CurrencyType,
        toCurrency: CurrencyType,
        fromAmountRaw: Double,
    ): Result<Pair<String, Double>> {
        val fromAmount = CurrencyFormat.round2(fromAmountRaw)
        val toAmount = CurrencyFormat.convert(fromAmount, fromCurrency, toCurrency)
        return try {
            val uid = requireUserId()
            check(uid == wallet.userId) { "Session mismatch." }
            require(fromCurrency != toCurrency) { "Choose two different currencies to swap." }
            require(fromAmount > 0.0) { "Enter an amount greater than 0." }
            require(toAmount > 0.0) { "Converted amount is too small." }

            val available = wallet.balanceOf(fromCurrency)
            if (available + 0.0001 < fromAmount) {
                return Result.failure(
                    IllegalStateException("Insufficient ${fromCurrency.code} balance.")
                )
            }

            val txRef = db.collection("transactions").document()
            val txId = txRef.id
            val walletRef = db.collection("wallets").document(uid)

            val txPayload = mapOf(
                "senderId" to uid,
                "senderHandle" to wallet.handle,
                "recipientId" to uid,
                "recipientHandle" to wallet.handle,
                "participantUids" to listOf(uid),
                "type" to TxType.SWAP.raw,
                "currency" to fromCurrency.code,
                "amount" to fromAmount,
                "toCurrency" to toCurrency.code,
                "toAmount" to toAmount,
                "note" to "Swap ${fromCurrency.code} → ${toCurrency.code}",
                "status" to "COMPLETED",
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.update(
                walletRef,
                mapOf(
                    balanceFieldName(fromCurrency) to FieldValue.increment(-fromAmount),
                    balanceFieldName(toCurrency) to FieldValue.increment(toAmount),
                    "lastTxId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(txId to toAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/swap")
            Result.failure(e)
        }
    }

    suspend fun adminMintFunds(
        adminWallet: WalletAccount,
        targetHandleInput: String,
        currency: CurrencyType,
        amountRaw: Double,
        note: String?,
    ): Result<String> {
        val amount = CurrencyFormat.round2(amountRaw)
        val cleanHandle = CurrencyFormat.sanitizeHandle(targetHandleInput)
        val cleanNote = (note?.trim()?.takeIf { it.isNotBlank() } ?: "Treasury Mint by @sanpr11").take(140)
        return try {
            val uid = requireUserId()
            check(uid == adminWallet.userId) { "Session mismatch." }
            require(cleanHandle.length in 3..24) { "Enter a valid target @handle." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) { "Enter an amount between 0.01 and 1,000,000,000." }

            val handleSnap = db.collection("handles").document(cleanHandle).get().await()
            val targetEntry = handleSnap.toObject(
                HandleEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalArgumentException("Target wallet @$cleanHandle not found."))

            val targetUid = targetEntry.userId
            val txRef = db.collection("transactions").document()
            val txId = txRef.id
            val participants = if (targetUid == uid) listOf(uid) else listOf(uid, targetUid)

            val txPayload = mapOf(
                "senderId" to uid,
                "senderHandle" to adminWallet.handle,
                "recipientId" to targetUid,
                "recipientHandle" to targetEntry.handle,
                "participantUids" to participants,
                "type" to TxType.ADMIN_MINT.raw,
                "currency" to currency.code,
                "amount" to amount,
                "note" to cleanNote,
                "status" to "COMPLETED",
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.update(
                db.collection("wallets").document(targetUid),
                mapOf(
                    balanceFieldName(currency) to FieldValue.increment(amount),
                    "lastTxId" to txId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(txId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/admin_mint")
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(wallet: WalletAccount, newDisplayName: String): Result<Unit> {
        val clean = newDisplayName.trim().take(50)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        return try {
            val uid = requireUserId()
            check(uid == wallet.userId) { "Session mismatch." }
            val batch = db.batch()
            batch.update(
                db.collection("wallets").document(uid),
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("handles").document(wallet.handle),
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallets/${wallet.userId}")
            Result.failure(e)
        }
    }

    private fun balanceFieldName(currency: CurrencyType): String = when (currency) {
        CurrencyType.JAX -> "balanceJax"
        CurrencyType.INR -> "balanceInr"
        CurrencyType.USD -> "balanceUsd"
    }
}
