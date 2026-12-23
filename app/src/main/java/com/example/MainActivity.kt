package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.RubyBrandMark
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DepositScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralsScreen
import com.example.ui.screens.WithdrawScreen
import com.example.ui.theme.MidnightTop
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyPink
import com.example.ui.theme.RubyRestTheme
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.RubyRestViewModel
import com.example.ui.viewmodel.RubyUiState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            RubyRestTheme {
                RubyRestApp()
            }
        }
    }
}

private data class NavTabItem(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    NavTabItem(AppDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(AppDestination.DEPOSIT, "Deposit", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_deposit"),
    NavTabItem(AppDestination.WITHDRAW, "Withdraw", Icons.Rounded.ArrowUpward, Icons.Outlined.ArrowUpward, "nav_withdraw"),
    NavTabItem(AppDestination.REFERRALS, "Referrals", Icons.Rounded.Group, Icons.Outlined.Group, "nav_referrals"),
    NavTabItem(AppDestination.HISTORY, "History", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_history")
)

@Composable
private fun RubyRestApp(viewModel: RubyRestViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showToast: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to MidnightTop,
                        0.42f to ObsidianBg,
                        1.0f to ObsidianBg
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    state.isInitializing -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                RubyBrandMark()
                                CircularProgressIndicator(color = RubyPink, strokeWidth = 2.5.dp)
                            }
                        }
                    }

                    state.session == null -> {
                        AuthScreen(
                            authMode = state.authMode,
                            isBusy = state.isAuthBusy,
                            errorMessage = state.authError,
                            onSetMode = viewModel::setAuthMode,
                            onLogin = viewModel::login,
                            onRegister = viewModel::register
                        )
                    }

                    else -> {
                        AuthenticatedShell(
                            state = state,
                            viewModel = viewModel,
                            onShowToast = showToast
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    state: RubyUiState,
    viewModel: RubyRestViewModel,
    onShowToast: (String) -> Unit
) {
    val session = state.session ?: return

    // Handle back navigation on secondary tabs back to Home
    BackHandler(enabled = state.currentDestination != AppDestination.HOME) {
        viewModel.navigateBack()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        val mainContent: @Composable (Modifier) -> Unit = { mod ->
            Box(
                modifier = mod.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp)
                ) {
                    // Persistent Top App Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        RubyBrandMark()
                        IconButton(
                            onClick = { viewModel.navigateTo(AppDestination.PROFILE) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (state.currentDestination == AppDestination.PROFILE ||
                                        state.currentDestination == AppDestination.ADMIN
                                    ) RubyDeep else SurfaceCardElevated
                                )
                                .testTag("topbar_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Open profile and admin settings",
                                tint = if (state.currentDestination == AppDestination.PROFILE ||
                                    state.currentDestination == AppDestination.ADMIN
                                ) RubyPink else TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Active screen content
                    Box(modifier = Modifier.weight(1f)) {
                        when (state.currentDestination) {
                            AppDestination.HOME -> HomeScreen(
                                state = state,
                                onNavigate = viewModel::navigateTo,
                                onClaimDaily = viewModel::claimDailyProfit,
                                onRequestVip = viewModel::requestVipPlan,
                                onDepositAmount = viewModel::openDepositWithAmount,
                                onRefresh = viewModel::refreshDashboard,
                                isWideScreen = isWide
                            )

                            AppDestination.DEPOSIT -> DepositScreen(
                                prefilledAmount = state.prefilledDepositAmount,
                                onConsumePrefilledAmount = viewModel::clearPrefilledDepositAmount,
                                isSubmitting = state.isSubmittingDeposit,
                                errorMessage = state.depositError,
                                successMessage = state.depositSuccessMessage,
                                onSubmit = viewModel::submitDeposit,
                                onShowToast = onShowToast
                            )

                            AppDestination.WITHDRAW -> WithdrawScreen(
                                currentBalance = state.profile?.balance ?: 0.0,
                                savedAccountName = state.profile?.accountName.orEmpty(),
                                savedAccountNumber = state.profile?.accountNumber.orEmpty(),
                                isSubmitting = state.isSubmittingWithdrawal,
                                errorMessage = state.withdrawalError,
                                successMessage = state.withdrawalSuccessMessage,
                                onSubmit = viewModel::submitWithdrawal
                            )

                            AppDestination.REFERRALS -> ReferralsScreen(
                                userId = session.userId,
                                profile = state.profile,
                                referrals = state.referrals,
                                isLoading = state.isLoadingReferrals,
                                errorMessage = state.referralsError,
                                onRefresh = viewModel::refreshReferrals,
                                onShowToast = onShowToast
                            )

                            AppDestination.HISTORY -> HistoryScreen(
                                deposits = state.deposits,
                                withdrawals = state.withdrawals,
                                vipPurchases = state.vipPurchases,
                                isLoading = state.isLoadingHistory,
                                depositsError = state.depositsHistoryError,
                                withdrawalsError = state.withdrawalsHistoryError,
                                vipError = state.vipHistoryError,
                                onRefresh = viewModel::refreshHistory,
                                onShowToast = onShowToast
                            )

                            AppDestination.PROFILE -> {
                                val approvedVips = state.vipPurchases.filter { it.status.equals("approved", ignoreCase = true) }
                                val dailyYield = approvedVips.sumOf { purchase ->
                                    com.example.data.SupabaseConfig.VIP_PLANS.find { it.level == purchase.vipLevel }?.dailyProfit ?: 0.0
                                }
                                ProfileScreen(
                                    email = session.email,
                                    userId = session.userId,
                                    profile = state.profile,
                                    activeVipCount = approvedVips.size,
                                    activeDailyYield = dailyYield,
                                    referralCount = state.referrals.size,
                                    isAdminAllowed = state.isAdminEmailAllowed,
                                    isSaving = state.isSavingProfile,
                                    onSaveProfile = viewModel::saveProfile,
                                    onOpenAdmin = { viewModel.navigateTo(AppDestination.ADMIN) },
                                    onLogout = viewModel::logout,
                                    onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                    onShowToast = onShowToast
                                )
                            }

                            AppDestination.ADMIN -> if (state.isAdminEmailAllowed) {
                                AdminScreen(
                                    adminState = state.adminState,
                                    onRefresh = viewModel::loadAdminPanel,
                                    onReview = viewModel::reviewAdminRequest,
                                    onViewProof = viewModel::openProofPreview,
                                    onDismissPreview = viewModel::dismissProofPreview,
                                    onBack = { viewModel.navigateTo(AppDestination.PROFILE) },
                                    onShowToast = onShowToast
                                )
                            } else {
                                ProfileScreen(
                                    email = session.email,
                                    userId = session.userId,
                                    profile = state.profile,
                                    isAdminAllowed = false,
                                    isSaving = state.isSavingProfile,
                                    onSaveProfile = viewModel::saveProfile,
                                    onOpenAdmin = {},
                                    onLogout = viewModel::logout,
                                    onBack = { viewModel.navigateTo(AppDestination.HOME) },
                                    onShowToast = onShowToast
                                )
                            }
                        }
                    }
                }
            }
        }

        val pendingCount = state.deposits.count { it.status.equals("pending", ignoreCase = true) } +
            state.withdrawals.count { it.status.equals("pending", ignoreCase = true) } +
            state.vipPurchases.count { it.status.equals("pending", ignoreCase = true) }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = SurfaceCard,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    NavigationRail(
                        containerColor = SurfaceCard,
                        modifier = Modifier
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = state.currentDestination == tab.destination
                            val badgeCount = if (tab.destination == AppDestination.HISTORY) pendingCount else 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.destination) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(containerColor = RubyPink) {
                                                    Text(badgeCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RubyPink,
                                    selectedTextColor = RubyPink,
                                    indicatorColor = RubyDeep,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
                mainContent(Modifier.weight(1f))
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                mainContent(Modifier.weight(1f))
                NavigationBar(
                    containerColor = SurfaceCard,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    primaryTabs.forEach { tab ->
                        val selected = state.currentDestination == tab.destination
                        val badgeCount = if (tab.destination == AppDestination.HISTORY) pendingCount else 0
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(tab.destination) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (badgeCount > 0) {
                                            Badge(containerColor = RubyPink) {
                                                Text(badgeCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RubyPink,
                                selectedTextColor = RubyPink,
                                indicatorColor = RubyDeep,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    }
}
