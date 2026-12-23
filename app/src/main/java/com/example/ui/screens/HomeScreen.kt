package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SupabaseConfig
import com.example.data.VipPlan
import com.example.data.computeReferralRank
import com.example.data.formatPkr
import com.example.data.formatPkrCompact
import com.example.ui.components.BonusBadgePill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RewardsTiersDialog
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGoldButton
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.VipLoungeStrip
import com.example.ui.components.vipTierStyle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.HairlineRuby
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyGlow
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.RubyUiState

@Composable
fun HomeScreen(
    state: RubyUiState,
    onNavigate: (AppDestination) -> Unit,
    onClaimDaily: () -> Unit,
    onRequestVip: (VipPlan) -> Unit,
    onDepositAmount: (Long) -> Unit,
    onRefresh: () -> Unit,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var pendingVipPlan by remember { mutableStateOf<VipPlan?>(null) }
    var hideBalance by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showRewardsDialog by remember { mutableStateOf(false) }
    var showBonusAnnouncement by remember { mutableStateOf(true) }
    var selectedVipFilter by remember { mutableStateOf("all") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val cooldownMs = 24L * 60L * 60L * 1000L
    val nextClaimAtMs = if (state.lastDailyClaimAtMs > 0L) state.lastDailyClaimAtMs + cooldownMs else 0L
    val remainingClaimMs = (nextClaimAtMs - nowMs).coerceAtLeast(0L)
    val isClaimReady = remainingClaimMs == 0L

    LaunchedEffect(nextClaimAtMs) {
        nowMs = System.currentTimeMillis()
        while (nextClaimAtMs > System.currentTimeMillis()) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
        nowMs = System.currentTimeMillis()
    }

    val totalSecLeft = remainingClaimMs / 1000L
    val claimHours = totalSecLeft / 3600L
    val claimMinutes = (totalSecLeft % 3600L) / 60L
    val claimSeconds = totalSecLeft % 60L
    val claimCountdownLabel = String.format(Locale.US, "%02d:%02d:%02d", claimHours, claimMinutes, claimSeconds)
    val claimProgress = if (isClaimReady || nextClaimAtMs == 0L) 1f else {
        ((cooldownMs - remainingClaimMs).toFloat() / cooldownMs.toFloat()).coerceIn(0f, 1f)
    }

    val currentBalance = state.profile?.balance ?: 0.0
    val rank = remember(state.referrals.size) { computeReferralRank(state.referrals.size) }
    val pendingDepositCount = remember(state.deposits) {
        state.deposits.count { it.status.equals("pending", ignoreCase = true) }
    }
    val activeApprovedVips = remember(state.vipPurchases) {
        state.vipPurchases.filter { it.status.equals("approved", ignoreCase = true) }
    }
    val ownedVipLevels = remember(activeApprovedVips) {
        activeApprovedVips.map { it.vipLevel }.toSet()
    }
    val pendingVipLevels = remember(state.vipPurchases) {
        state.vipPurchases
            .filter { it.status.equals("pending", ignoreCase = true) }
            .map { it.vipLevel }
            .toSet()
    }
    val activeDailyTotal = remember(activeApprovedVips) {
        activeApprovedVips.sumOf { purchase ->
            SupabaseConfig.VIP_PLANS.find { it.level == purchase.vipLevel }?.dailyProfit ?: 0.0
        }
    }

    val profile = state.profile
    val greetingName = profile?.fullName?.takeIf { it.isNotBlank() }
        ?: state.session?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Member"

    val filteredVipPlans = remember(selectedVipFilter, currentBalance) {
        when (selectedVipFilter) {
            "starter" -> SupabaseConfig.VIP_PLANS.filter { it.level in 1..3 }
            "pro" -> SupabaseConfig.VIP_PLANS.filter { it.level in 4..7 }
            "elite" -> SupabaseConfig.VIP_PLANS.filter { it.level in 8..10 }
            "affordable" -> SupabaseConfig.VIP_PLANS.filter { currentBalance + 0.001 >= it.price }
            else -> SupabaseConfig.VIP_PLANS
        }
    }
    val vipChunks = remember(filteredVipPlans, isWideScreen) {
        filteredVipPlans.chunked(if (isWideScreen) 3 else 2)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, HairlineRuby, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ruby_hero_1797937310169),
                    contentDescription = "Member dashboard crystal banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE00A0E1B),
                                    Color(0xB82D1432),
                                    Color(0x66121C30)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "YOUR MEMBER SPACE",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                    color = RubyGlow
                                )
                                if (activeApprovedVips.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(ChampagneGold.copy(alpha = 0.22f))
                                            .border(1.dp, ChampagneGold.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WorkspacePremium,
                                                contentDescription = null,
                                                tint = ChampagneGold,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = profile?.displayVipLevel ?: "VIP",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = ChampagneGold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Welcome, $greetingName",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("home_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh balance and data",
                                tint = TextPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current Balance",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = if (hideBalance) "Rs ••••••" else formatPkr(profile?.balance ?: 0.0),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 31.sp
                                ),
                                color = TextPrimary,
                                modifier = Modifier.testTag("home_balance_text")
                            )
                        }
                        IconButton(
                            onClick = { hideBalance = !hideBalance },
                            modifier = Modifier.testTag("toggle_balance_visibility")
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideBalance) "Show balance" else "Hide balance",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RubyGradientButton(
                            text = "Deposit",
                            icon = Icons.Rounded.Add,
                            onClick = { onNavigate(AppDestination.DEPOSIT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_deposit_button")
                        )
                        RubyGoldButton(
                            text = "Withdraw",
                            icon = Icons.Rounded.ArrowUpward,
                            onClick = { onNavigate(AppDestination.WITHDRAW) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_withdraw_button")
                        )
                    }
                }
            }
        }

        // Quick Actions Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill(
                    label = "Deposit",
                    icon = Icons.Rounded.Add,
                    accent = RubyPink,
                    onClick = { onNavigate(AppDestination.DEPOSIT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_deposit")
                )
                QuickActionPill(
                    label = "Withdraw",
                    icon = Icons.Rounded.ArrowUpward,
                    accent = ChampagneGold,
                    onClick = { onNavigate(AppDestination.WITHDRAW) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_withdraw")
                )
                QuickActionPill(
                    label = "Rewards",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = EmeraldSuccess,
                    onClick = { showRewardsDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_rewards")
                )
                QuickActionPill(
                    label = "Calc",
                    icon = Icons.Rounded.Calculate,
                    accent = RubyGlow,
                    onClick = { showCalculator = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_calculator")
                )
            }
        }

        // Dismissible Instant Purchase Bonus Announcement
        if (showBonusAnnouncement) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
                    onClick = { showRewardsDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bonus_announcement_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldSuccess.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Instant Cashback Bonus!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSuccess
                            )
                            Text(
                                text = "Buy VIP 1 (Rs 204) → +Rs 1.99 bonus · Higher plans earn up to +Rs 459.99. Tap to view all tiers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { showBonusAnnouncement = false },
                            modifier = Modifier.testTag("dismiss_bonus_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss bonus announcement",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!state.profileError.isNullOrBlank()) {
            item {
                NoticeBanner(text = state.profileError, isError = true)
            }
        }

        if (pendingDepositCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineGold.copy(alpha = 0.7f)),
                    onClick = { onNavigate(AppDestination.HISTORY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PendingActions,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "You have $pendingDepositCount pending deposit${if (pendingDepositCount > 1) "s" else ""} under review. Tap to view History.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4 Stats Grid
        item {
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "VIP Level",
                        value = profile?.displayVipLevel ?: "VIP 0",
                        icon = Icons.Rounded.Diamond,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Referral Bonus",
                        value = formatPkrCompact(profile?.effectiveReferralEarnings ?: 0.0),
                        icon = Icons.Rounded.Group,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Deposits",
                        value = state.deposits.size.toString(),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = RubyPink,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Withdrawals",
                        value = state.withdrawals.size.toString(),
                        icon = Icons.Rounded.ReceiptLong,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "VIP Level",
                            value = profile?.displayVipLevel ?: "VIP 0",
                            icon = Icons.Rounded.Diamond,
                            accent = ChampagneGold,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Referral Bonus",
                            value = formatPkrCompact(profile?.effectiveReferralEarnings ?: 0.0),
                            icon = Icons.Rounded.Group,
                            accent = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Deposit Requests",
                            value = state.deposits.size.toString(),
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accent = RubyPink,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Withdrawals",
                            value = state.withdrawals.size.toString(),
                            icon = Icons.Rounded.ReceiptLong,
                            accent = ChampagneGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Daily Profit Claim Card with live 24-hour countdown
        item {
            RubyCard(borderColor = if (isClaimReady) EmeraldSuccess.copy(alpha = 0.6f) else HairlineGold.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ChampagneGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Profit Claim",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isClaimReady) {
                                "Your daily claim is ready now"
                            } else {
                                "Next claim unlocks in $claimCountdownLabel"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isClaimReady) EmeraldSuccess else TextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isClaimReady) EmeraldSuccess.copy(alpha = 0.18f)
                                else ChampagneGold.copy(alpha = 0.16f)
                            )
                            .border(
                                1.dp,
                                if (isClaimReady) EmeraldSuccess.copy(alpha = 0.5f)
                                else HairlineGold,
                                RoundedCornerShape(99.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isClaimReady) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (isClaimReady) EmeraldSuccess else ChampagneGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isClaimReady) "READY" else claimCountdownLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = if (isClaimReady) EmeraldSuccess else ChampagneGold,
                                modifier = Modifier.testTag("daily_claim_timer_text")
                            )
                        }
                    }
                }
                if (!isClaimReady) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { claimProgress },
                        color = ChampagneGold,
                        trackColor = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                }
                Spacer(Modifier.height(14.dp))
                RubyGoldButton(
                    text = if (isClaimReady) "Claim Daily Profit" else "Wait $claimCountdownLabel",
                    enabled = isClaimReady,
                    loading = state.isClaimingDaily,
                    icon = if (isClaimReady) Icons.Rounded.TrendingUp else Icons.Rounded.Schedule,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClaimDaily()
                    },
                    modifier = Modifier.testTag("daily_claim_button")
                )
                if (!state.dailyClaimMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner(
                        text = state.dailyClaimMessage,
                        isError = state.dailyClaimIsError,
                        accentColor = if (state.dailyClaimIsError) Color(0xFFFF5C72) else EmeraldSuccess
                    )
                }
            }
        }

        // Active VIP Plans summary (only shown when user has real approved VIP plans)
        if (activeApprovedVips.isNotEmpty()) {
            item {
                RubyCard(borderColor = EmeraldSuccess.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My Active VIP Plans (${activeApprovedVips.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = activeApprovedVips.joinToString(" · ") { it.planName },
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Daily Rate",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = formatPkrCompact(activeDailyTotal),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }
        }

        // VIP Plans Header + Lounge strip + Filter Chips + Referral Notice
        item {
            SectionHeader(
                title = "VIP Lounge (1–10)",
                trailing = {
                    TextButton(
                        onClick = { showCalculator = true },
                        modifier = Modifier.testTag("open_profit_calculator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Calculator", color = ChampagneGold)
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
            VipLoungeStrip(
                activeVipCount = activeApprovedVips.size,
                dailyYield = activeDailyTotal,
                maxBonusLabel = "Rs 459.99"
            )
            Spacer(Modifier.height(10.dp))
            val chipOptions = listOf(
                "all" to "All (10)",
                "starter" to "Starter (1–3)",
                "pro" to "Pro (4–7)",
                "elite" to "Elite (8–10)",
                "affordable" to "Affordable"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chipOptions.forEach { (key, label) ->
                    val selected = selectedVipFilter == key
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedVipFilter = key
                        },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("vip_filter_$key"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGold.copy(alpha = 0.2f),
                            selectedLabelColor = ChampagneGold,
                            containerColor = SurfaceCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HairlineBorder,
                            selectedBorderColor = HairlineGold
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NoticeBanner(
                text = "Referral Program — 10% Bonus: Invite a member and earn 10% of their approved VIP purchase price for any plan from VIP 1 to VIP 10.",
                icon = Icons.Rounded.Star,
                accentColor = ChampagneGold
            )
        }

        if (filteredVipPlans.isEmpty()) {
            item {
                RubyCard {
                    Text(
                        text = "No plans match your current balance yet. Deposit Rs 204 or more to unlock VIP 1 (+Rs 1.99 bonus).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    RubyGoldButton(
                        text = "Deposit Rs 204",
                        onClick = { onDepositAmount(204L) }
                    )
                }
            }
        }

        // VIP Plan Cards Grid
        items(vipChunks) { rowPlans ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowPlans.forEach { plan ->
                    VipPlanCard(
                        plan = plan,
                        hasEnoughBalance = currentBalance + 0.001 >= plan.price,
                        isOwned = plan.level in ownedVipLevels,
                        isPending = plan.level in pendingVipLevels,
                        isSubmitting = state.isSubmittingVipLevel == plan.level,
                        onRequest = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pendingVipPlan = plan
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                val expectedCols = if (isWideScreen) 3 else 2
                repeat(expectedCols - rowPlans.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Official Support Card
        item {
            RubyCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldSuccess.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Official Support",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Get help or follow updates on WhatsApp",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RubySecondaryButton(
                        text = "Support",
                        icon = Icons.Rounded.SupportAgent,
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(SupabaseConfig.SUPPORT_WHATSAPP_URL))
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_support_button")
                    )
                    RubyGradientButton(
                        text = "Channel",
                        icon = Icons.Rounded.Campaign,
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(SupabaseConfig.WHATSAPP_CHANNEL_URL))
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_channel_button")
                    )
                }
            }
        }

        item {
            Text(
                text = "Ruby Rest 2 · Use responsibly",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    pendingVipPlan?.let { plan ->
        val canAfford = currentBalance + 0.001 >= plan.price
        if (canAfford) {
            val remaining = (currentBalance - plan.price).coerceAtLeast(0.0)
            val afterWithBonus = remaining + plan.purchaseBonus
            ConfirmActionDialog(
                title = "Buy ${plan.name}?",
                message = "Price: ${formatPkrCompact(plan.price)}\nInstant bonus: +${formatPkr(plan.purchaseBonus, 2)}\nCurrent balance: ${formatPkr(currentBalance)}\nBalance after purchase & bonus: ${formatPkr(afterWithBonus)}\n\nDaily profit: ${formatPkrCompact(plan.dailyProfit)} for ${plan.durationDays} days.",
                confirmLabel = "Buy Now (+${formatPkr(plan.purchaseBonus, 2)})",
                onConfirm = {
                    pendingVipPlan = null
                    onRequestVip(plan)
                },
                onDismiss = { pendingVipPlan = null }
            )
        } else {
            val shortfall = kotlin.math.ceil(plan.price - currentBalance).toLong().coerceAtLeast(1L)
            ConfirmActionDialog(
                title = "Insufficient Balance",
                message = "To buy ${plan.name} (${formatPkrCompact(plan.price)}) and unlock your +${formatPkr(plan.purchaseBonus, 2)} instant bonus, your balance must cover the plan price.\n\nCurrent balance: ${formatPkr(currentBalance)}\nAmount needed: ${formatPkrCompact(shortfall.toDouble())}\n\nDeposit Rs $shortfall now and come back to buy ${plan.name} once approved.",
                confirmLabel = "Deposit Rs $shortfall",
                onConfirm = {
                    pendingVipPlan = null
                    onDepositAmount(shortfall)
                },
                onDismiss = { pendingVipPlan = null }
            )
        }
    }

    if (showCalculator) {
        ProfitCalculatorDialog(
            currentBalance = currentBalance,
            onDismiss = { showCalculator = false },
            onSelectPlan = { plan ->
                showCalculator = false
                pendingVipPlan = plan
            }
        )
    }

    if (showRewardsDialog) {
        RewardsTiersDialog(
            currentBalance = currentBalance,
            referralCount = state.referrals.size,
            rank = rank,
            onSelectPlan = { plan ->
                showRewardsDialog = false
                pendingVipPlan = plan
            },
            onDismiss = { showRewardsDialog = false }
        )
    }
}

@Composable
private fun ProfitCalculatorDialog(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onSelectPlan: (VipPlan) -> Unit
) {
    var selectedPlan by remember { mutableStateOf(SupabaseConfig.VIP_PLANS.first()) }
    val weekly = selectedPlan.dailyProfit * 7
    val monthly = selectedPlan.dailyProfit * 30
    val refBonus = selectedPlan.price * 0.10
    val canAfford = currentBalance + 0.001 >= selectedPlan.price

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCardElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, HairlineGold)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "VIP Profit Calculator",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupabaseConfig.VIP_PLANS.forEach { plan ->
                        val selected = selectedPlan.level == plan.level
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPlan = plan },
                            label = { Text(plan.name, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                selectedLabelColor = ChampagneGold,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = HairlineBorder,
                                selectedBorderColor = ChampagneGold
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalcRow("Plan Price", formatPkrCompact(selectedPlan.price), ChampagneGold)
                        CalcRow("Instant Purchase Bonus", "+${formatPkr(selectedPlan.purchaseBonus, 2)}", EmeraldSuccess)
                        CalcRow("Daily Profit", formatPkrCompact(selectedPlan.dailyProfit), EmeraldSuccess)
                        CalcRow("7-Day Estimate", formatPkrCompact(weekly), TextPrimary)
                        CalcRow("30-Day Estimate", formatPkrCompact(monthly), TextPrimary)
                        CalcRow("45-Day Total Return", formatPkrCompact(selectedPlan.totalReturn), EmeraldSuccess)
                        CalcRow("10% Referral Bonus", formatPkrCompact(refBonus), RubyGlow)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RubySecondaryButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    RubyGoldButton(
                        text = if (canAfford) "Buy ${selectedPlan.name}" else "Deposit",
                        onClick = { onSelectPlan(selectedPlan) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalcRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VipPlanCard(
    plan: VipPlan,
    hasEnoughBalance: Boolean,
    isOwned: Boolean,
    isPending: Boolean,
    isSubmitting: Boolean,
    onRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = remember(plan.level) { vipTierStyle(plan.level) }
    val borderColor = when {
        isOwned -> EmeraldSuccess.copy(alpha = 0.75f)
        tier.ribbonLabel != null -> tier.accentColor.copy(alpha = 0.7f)
        hasEnoughBalance -> HairlineGold
        else -> HairlineRuby
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(tier.cardGradientStart, SurfaceCardElevated)
                )
            )
            .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEVEL ${plan.level}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tier.accentColor
                )
                when {
                    isOwned -> Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(EmeraldSuccess.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active plan",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = EmeraldSuccess
                            )
                        }
                    }
                    isPending -> Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(ChampagneGold.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PENDING",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = ChampagneGold
                        )
                    }
                    tier.ribbonLabel != null -> Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(tier.accentColor.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tier.ribbonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = tier.accentColor
                        )
                    }
                }
            }
            Text(
                text = plan.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary
            )
            Text(
                text = tier.prestigeTitle,
                style = MaterialTheme.typography.labelSmall,
                color = tier.accentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatPkrCompact(plan.price),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = ChampagneGold
            )
            BonusBadgePill(bonusAmount = plan.purchaseBonus)
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${plan.durationDays} days",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Text(
                text = "Daily: ${formatPkrCompact(plan.dailyProfit)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = EmeraldSuccess
            )
            Text(
                text = "Total: ${formatPkrCompact(plan.totalReturn)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            if (hasEnoughBalance) {
                RubyGoldButton(
                    text = if (isOwned) "Buy Again" else "Buy Plan",
                    loading = isSubmitting,
                    onClick = onRequest,
                    modifier = Modifier.testTag("vip_request_button_${plan.level}")
                )
            } else {
                RubySecondaryButton(
                    text = "Deposit",
                    loading = isSubmitting,
                    onClick = onRequest,
                    modifier = Modifier.testTag("vip_request_button_${plan.level}")
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
