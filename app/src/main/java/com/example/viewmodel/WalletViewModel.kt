package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultPreferences
import com.example.data.WalletPreferencesRepository
import com.example.data.WalletRepository
import com.example.data.userFriendlyError
import com.example.model.CurrencyType
import com.example.model.HandleEntry
import com.example.model.TxType
import com.example.model.UiState
import com.example.model.WalletAccount
import com.example.model.WalletTransaction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ActionFeedback {
    data class Success(val title: String, val detail: String, val txId: String? = null) : ActionFeedback
    data class Error(val message: String) : ActionFeedback
}

class WalletViewModel(
    private val repository: WalletRepository,
    private val prefsRepository: WalletPreferencesRepository,
    val currentUserId: String,
    private val userDisplayName: String?,
    private val userEmail: String?,
) : ViewModel() {

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _lookupResult = MutableStateFlow<HandleEntry?>(null)
    val lookupResult: StateFlow<HandleEntry?> = _lookupResult.asStateFlow()

    val walletState: StateFlow<UiState<WalletAccount?>> = repository.observeWallet(currentUserId)
        .map<WalletAccount?, UiState<WalletAccount?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing wallet", fsError ?: error)
            emit(UiState.Error(userFriendlyError(fsError ?: error, "Unable to load your wallet.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> = repository.observeTransactions(currentUserId)
        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing transactions", fsError ?: error)
            emit(UiState.Error(userFriendlyError(fsError ?: error, "Unable to load transaction history.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val directoryState: StateFlow<UiState<List<HandleEntry>>> = repository.observeDirectory(currentUserId)
        .map<List<HandleEntry>, UiState<List<HandleEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing directory", fsError ?: error)
            emit(UiState.Error(userFriendlyError(fsError ?: error, "Unable to load recipient directory.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    @Suppress("OPT_IN_USAGE")
    val adminWalletsState: StateFlow<List<WalletAccount>> = walletState
        .flatMapLatest { state ->
            val account = (state as? UiState.Success)?.data
            if (account?.hasAdminRole == true || repository.isCurrentUserBootstrappedAdmin()) {
                repository.observeAllWalletsForAdmin(currentUserId)
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing admin wallets", fsError ?: error)
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val preferences: StateFlow<VaultPreferences> = prefsRepository.observe(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = VaultPreferences(),
        )

    init {
        ensureInitialized()
    }

    fun ensureInitialized() {
        viewModelScope.launch {
            _isInitializing.value = true
            _initError.value = null
            repository.ensureWalletExists(
                userId = currentUserId,
                displayNameFallback = userDisplayName,
                emailFallback = userEmail,
            ).onFailure { err ->
                _initError.value = userFriendlyError(err, "Could not initialize your Indus wallet.")
            }
            _isInitializing.value = false
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearLookup() {
        _lookupResult.value = null
    }

    fun lookupRecipient(rawHandle: String) {
        viewModelScope.launch {
            repository.lookupHandle(rawHandle)
                .onSuccess { _lookupResult.value = it }
                .onFailure { _lookupResult.value = null }
        }
    }

    fun sendFunds(
        sender: WalletAccount,
        recipientHandle: String,
        currency: CurrencyType,
        amount: Double,
        note: String?,
        onSuccess: (String) -> Unit,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _feedback.value = null
            repository.sendFunds(sender, recipientHandle, currency, amount, note)
                .onSuccess { txId ->
                    _feedback.value = ActionFeedback.Success(
                        title = "Transfer Sent",
                        detail = "Sent ${com.example.model.CurrencyFormat.formatAmount(amount, currency)} to @${com.example.model.CurrencyFormat.sanitizeHandle(recipientHandle)}",
                        txId = txId,
                    )
                    onSuccess(txId)
                }
                .onFailure { err ->
                    _feedback.value = ActionFeedback.Error(
                        userFriendlyError(err, "Transfer could not be completed.")
                    )
                }
            _isBusy.value = false
        }
    }

    fun swapCurrency(
        wallet: WalletAccount,
        from: CurrencyType,
        to: CurrencyType,
        fromAmount: Double,
        onSuccess: (String, Double) -> Unit,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _feedback.value = null
            repository.swapCurrency(wallet, from, to, fromAmount)
                .onSuccess { (txId, toAmount) ->
                    _feedback.value = ActionFeedback.Success(
                        title = "Swap Completed",
                        detail = "${com.example.model.CurrencyFormat.formatAmount(fromAmount, from)} → ${com.example.model.CurrencyFormat.formatAmount(toAmount, to)}",
                        txId = txId,
                    )
                    onSuccess(txId, toAmount)
                }
                .onFailure { err ->
                    _feedback.value = ActionFeedback.Error(
                        userFriendlyError(err, "Swap failed. Please try again.")
                    )
                }
            _isBusy.value = false
        }
    }

    fun adminMintFunds(
        adminWallet: WalletAccount,
        targetHandle: String,
        currency: CurrencyType,
        amount: Double,
        note: String?,
        onSuccess: (String) -> Unit,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _feedback.value = null
            repository.adminMintFunds(adminWallet, targetHandle, currency, amount, note)
                .onSuccess { txId ->
                    _feedback.value = ActionFeedback.Success(
                        title = "Currency Minted Free",
                        detail = "Added ${com.example.model.CurrencyFormat.formatAmount(amount, currency)} to @${com.example.model.CurrencyFormat.sanitizeHandle(targetHandle)}",
                        txId = txId,
                    )
                    onSuccess(txId)
                }
                .onFailure { err ->
                    _feedback.value = ActionFeedback.Error(
                        userFriendlyError(err, "Mint failed. Verify admin permissions.")
                    )
                }
            _isBusy.value = false
        }
    }

    fun updateDisplayName(wallet: WalletAccount, newName: String, onDone: () -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateDisplayName(wallet, newName)
                .onSuccess {
                    _feedback.value = ActionFeedback.Success("Profile Updated", "Your display name has been saved.")
                    onDone()
                }
                .onFailure { err ->
                    _feedback.value = ActionFeedback.Error(userFriendlyError(err, "Could not update profile."))
                }
            _isBusy.value = false
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setBiometricLockEnabled(currentUserId, enabled) }
    }

    fun setConfirmSendsWithBiometric(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setConfirmSendsWithBiometric(currentUserId, enabled) }
    }

    fun setHideBalances(hidden: Boolean) {
        viewModelScope.launch { prefsRepository.setHideBalances(currentUserId, hidden) }
    }

    fun setPreferredCurrency(currency: CurrencyType) {
        viewModelScope.launch { prefsRepository.setPreferredCurrency(currentUserId, currency) }
    }

    fun totalMinted(currency: CurrencyType, txs: List<WalletTransaction>): Double =
        txs.filter { it.txType == TxType.ADMIN_MINT && it.sourceCurrency == currency }.sumOf { it.amount }

    private companion object {
        const val TAG = "WalletVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
