package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.WalletPreferencesRepository
import com.example.data.WalletRepository
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CurrencyType
import com.example.model.UiState
import com.example.model.WalletTransaction
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.IndusDiamondMark
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSecurityScreen
import com.example.ui.screens.ReceiveFundsSheet
import com.example.ui.screens.SendFundsSheet
import com.example.ui.screens.SwapCurrencySheet
import com.example.ui.screens.TransactionReceiptSheet
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.WalletViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

enum class IndusTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Vault", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ACTIVITY("activity", "History", Icons.Rounded.History, Icons.Outlined.History),
    ADMIN("admin", "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
    SECURITY("security", "Security", Icons.Rounded.Security, Icons.Outlined.Security),
}

@Composable
fun IndusAppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedIndusWallet(user = user)
        }
    }
}

@Composable
private fun AuthenticatedIndusWallet(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: WalletViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val repo = WalletRepository(db)
                val prefs = WalletPreferencesRepository(app)
                WalletViewModel(
                    repository = repo,
                    prefsRepository = prefs,
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                )
            }
        },
    )

    val isInitializing by vm.isInitializing.collectAsStateWithLifecycle()
    val initError by vm.initError.collectAsStateWithLifecycle()
    val walletState by vm.walletState.collectAsStateWithLifecycle()
    val txState by vm.transactionsState.collectAsStateWithLifecycle()
    val dirState by vm.directoryState.collectAsStateWithLifecycle()
    val adminWallets by vm.adminWalletsState.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(IndusTab.HOME) }
    var isVaultUnlocked by remember { mutableStateOf(false) }
    var sendSheetCurrency by remember { mutableStateOf<CurrencyType?>(null) }
    var receiveSheetCurrency by remember { mutableStateOf<CurrencyType?>(null) }
    var showSwapSheet by remember { mutableStateOf(false) }
    var selectedTx by remember { mutableStateOf<WalletTransaction?>(null) }

    val wallet = (walletState as? UiState.Success)?.data
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val directory = (dirState as? UiState.Success)?.data ?: emptyList()

    val isVerifiedAdmin = wallet?.hasAdminRole == true ||
        (user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true))

    // Auto-dismiss feedback banner
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(4200)
            vm.clearFeedback()
        }
    }

    // Respect back button on secondary tabs
    BackHandler(enabled = currentTab != IndusTab.HOME) {
        currentTab = IndusTab.HOME
    }

    // Lock screen gate if enabled by user
    if (prefs.biometricLockEnabled && !isVaultUnlocked) {
        BiometricLockScreen(
            handle = wallet?.handle,
            onUnlocked = { isVaultUnlocked = true },
            onSignOut = { signOutUser(credentialManager, scope) },
        )
        return
    }

    // Loading / Initialization state
    if (wallet == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IndusDiamondMark(size = 76.dp)
                val errorMsg = initError ?: (walletState as? UiState.Error)?.message
                if (errorMsg != null && !isInitializing) {
                    Text(
                        text = "Unable to Open Vault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralRose,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { vm.ensureInitialized() },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = OnGold),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { signOutUser(credentialManager, scope) },
                    ) {
                        Text("Sign Out", color = TextSecondary)
                    }
                } else {
                    CircularProgressIndicator(color = ChampagneGoldBright, strokeWidth = 3.dp)
                    Text(
                        text = "Securing your Indus Vault…",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            }
        }
        return
    }

    val navTabs = remember(isVerifiedAdmin) {
        if (isVerifiedAdmin) IndusTab.entries
        else IndusTab.entries.filter { it != IndusTab.ADMIN }
    }
    if (currentTab !in navTabs) {
        currentTab = IndusTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = ObsidianBase,
                    contentColor = TextPrimary,
                    header = {
                        Spacer(Modifier.height(12.dp))
                        IndusDiamondMark(size = 36.dp)
                        Spacer(Modifier.height(12.dp))
                    },
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ChampagneGoldBright,
                                selectedTextColor = ChampagneGoldBright,
                                indicatorColor = ChampagneGoldContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}"),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        Surface(
                            color = ObsidianBase,
                            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
                        ) {
                            NavigationBar(
                                containerColor = ObsidianBase,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ChampagneGoldBright,
                                            selectedTextColor = ChampagneGoldBright,
                                            indicatorColor = ChampagneGoldContainer,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .align(Alignment.TopCenter),
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_switch",
                        ) { tab ->
                            when (tab) {
                                IndusTab.HOME -> HomeScreen(
                                    wallet = wallet,
                                    isAdmin = isVerifiedAdmin,
                                    transactions = transactions,
                                    preferences = prefs,
                                    onToggleHideBalances = { vm.setHideBalances(!prefs.hideBalances) },
                                    onSelectPortfolioCurrency = { vm.setPreferredCurrency(it) },
                                    onOpenSend = { sendSheetCurrency = it },
                                    onOpenReceive = { receiveSheetCurrency = it },
                                    onOpenSwap = { showSwapSheet = true },
                                    onOpenActivity = { currentTab = IndusTab.ACTIVITY },
                                    onOpenAdmin = { currentTab = IndusTab.ADMIN },
                                    onTransactionClick = { selectedTx = it },
                                )
                                IndusTab.ACTIVITY -> ActivityScreen(
                                    currentUserId = user.uid,
                                    transactions = transactions,
                                    hideBalances = prefs.hideBalances,
                                    onTransactionClick = { selectedTx = it },
                                )
                                IndusTab.ADMIN -> AdminScreen(
                                    adminWallet = wallet,
                                    allWallets = adminWallets,
                                    transactions = transactions,
                                    isBusy = isBusy,
                                    onMintCurrency = { target, curr, amt, memo, onDone ->
                                        vm.adminMintFunds(wallet, target, curr, amt, memo) { onDone() }
                                    },
                                    onTransactionClick = { selectedTx = it },
                                )
                                IndusTab.SECURITY -> ProfileSecurityScreen(
                                    wallet = wallet,
                                    email = user.email,
                                    isAdmin = isVerifiedAdmin,
                                    preferences = prefs,
                                    onUpdateDisplayName = { newName, onDone ->
                                        vm.updateDisplayName(wallet, newName, onDone)
                                    },
                                    onSetBiometricLock = { enabled ->
                                        vm.setBiometricLock(enabled)
                                        if (enabled) isVaultUnlocked = true
                                    },
                                    onSetConfirmSendsBio = { vm.setConfirmSendsWithBiometric(it) },
                                    onSetHideBalances = { vm.setHideBalances(it) },
                                    onSetPreferredCurrency = { vm.setPreferredCurrency(it) },
                                    onLockNow = { isVaultUnlocked = false },
                                    onSignOut = { signOutUser(credentialManager, scope) },
                                )
                            }
                        }
                    }

                    FeedbackBanner(
                        feedback = feedback,
                        onDismiss = { vm.clearFeedback() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 580.dp),
                    )
                }
            }
        }
    }

    // Modal Bottom Sheets
    sendSheetCurrency?.let { initCurr ->
        SendFundsSheet(
            wallet = wallet,
            initialCurrency = initCurr,
            directory = directory,
            confirmWithBiometric = prefs.confirmSendsWithBiometric,
            isBusy = isBusy,
            onDismiss = { sendSheetCurrency = null },
            onSend = { handle, curr, amt, note, onDone ->
                vm.sendFunds(wallet, handle, curr, amt, note) { onDone() }
            },
        )
    }

    receiveSheetCurrency?.let { initCurr ->
        ReceiveFundsSheet(
            wallet = wallet,
            initialCurrency = initCurr,
            onDismiss = { receiveSheetCurrency = null },
        )
    }

    if (showSwapSheet) {
        SwapCurrencySheet(
            wallet = wallet,
            isBusy = isBusy,
            onDismiss = { showSwapSheet = false },
            onSwap = { from, to, amt, onDone ->
                vm.swapCurrency(wallet, from, to, amt) { _, _ -> onDone() }
            },
        )
    }

    selectedTx?.let { tx ->
        TransactionReceiptSheet(
            tx = tx,
            onDismiss = { selectedTx = null },
        )
    }
}
