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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SupabaseConfig
import com.example.data.VipPlan
import com.example.data.formatPkr
import com.example.data.formatPkrCompact
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGoldButton
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.SectionHeader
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
    onRefresh: () -> Unit,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingVipPlan by remember { mutableStateOf<VipPlan?>(null) }

    val profile = state.profile
    val greetingName = profile?.fullName?.takeIf { it.isNotBlank() }
        ?: state.session?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Member"

    val vipChunks = remember(isWideScreen) {
        SupabaseConfig.VIP_PLANS.chunked(if (isWideScreen) 3 else 2)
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
                            Text(
                                text = "YOUR MEMBER SPACE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = RubyGlow
                            )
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
                    Text(
                        text = "Current Balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = formatPkr(profile?.balance ?: 0.0),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 31.sp
                        ),
                        color = TextPrimary,
                        modifier = Modifier.testTag("home_balance_text")
                    )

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

        if (!state.profileError.isNullOrBlank()) {
            item {
                NoticeBanner(text = state.profileError, isError = true)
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

        // Daily Profit Claim Card
        item {
            RubyCard(borderColor = HairlineGold.copy(alpha = 0.7f)) {
                Row(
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
                            text = "Claim once every 24 hours per active VIP plan",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                RubyGoldButton(
                    text = "Claim Daily Profit",
                    loading = state.isClaimingDaily,
                    icon = Icons.Rounded.TrendingUp,
                    onClick = onClaimDaily,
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

        // VIP Plans Header + 10% Referral Bonus Notice
        item {
            SectionHeader(title = "VIP Plans (1–10)")
            Spacer(Modifier.height(4.dp))
            NoticeBanner(
                text = "Referral Program — 10% Bonus: Invite a member and earn 10% of their approved VIP purchase price for any plan from VIP 1 to VIP 10.",
                icon = Icons.Rounded.Star,
                accentColor = ChampagneGold
            )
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
                        isSubmitting = state.isSubmittingVipLevel == plan.level,
                        onRequest = { pendingVipPlan = plan },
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
        ConfirmActionDialog(
            title = "Request ${plan.name}?",
            message = "Submit a purchase request for ${plan.name} at ${formatPkrCompact(plan.price)}? Daily profit: ${formatPkrCompact(plan.dailyProfit)} for ${plan.durationDays} days.",
            confirmLabel = "Submit Request",
            onConfirm = {
                pendingVipPlan = null
                onRequestVip(plan)
            },
            onDismiss = { pendingVipPlan = null }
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
    isSubmitting: Boolean,
    onRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(RubyDeep.copy(alpha = 0.85f), SurfaceCardElevated)
                )
            )
            .border(1.dp, HairlineRuby, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "LEVEL ${plan.level}",
                style = MaterialTheme.typography.labelSmall,
                color = RubyGlow
            )
            Text(
                text = plan.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary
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
            RubyGoldButton(
                text = "Request",
                loading = isSubmitting,
                onClick = onRequest,
                modifier = Modifier.testTag("vip_request_button_${plan.level}")
            )
        }
    }
}
