package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ReferralRankInfo
import com.example.data.SupabaseConfig
import com.example.data.VipPlan
import com.example.data.formatPkr
import com.example.data.formatPkrCompact
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyGlow
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BonusBadgePill(bonusAmount: Double, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(EmeraldBg)
            .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = "+${formatPkr(bonusAmount, 2)} Bonus",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp
            ),
            color = EmeraldSuccess
        )
    }
}

@Composable
fun ReferralRankCard(
    rank: ReferralRankInfo,
    modifier: Modifier = Modifier
) {
    RubyCard(
        modifier = modifier,
        borderColor = HairlineGold.copy(alpha = 0.7f),
        backgroundColor = SurfaceCardElevated
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChampagneGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "MEMBER RANK",
                        style = MaterialTheme.typography.labelSmall,
                        color = RubyGlow
                    )
                    Text(
                        text = rank.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ChampagneGold
                    )
                }
            }
            Text(
                text = if (rank.nextMilestone != null) {
                    "${rank.currentInvites} / ${rank.nextMilestone} invites"
                } else {
                    "${rank.currentInvites} invites (MAX)"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { rank.progressFraction.coerceIn(0f, 1f) },
            color = ChampagneGold,
            trackColor = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (rank.nextMilestone != null) {
                val left = (rank.nextMilestone - rank.currentInvites).coerceAtLeast(1)
                "Invite $left more member${if (left > 1) "s" else ""} to unlock the next rank."
            } else {
                "You reached the highest Ruby Master rank!"
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
fun RewardsTiersDialog(
    currentBalance: Double,
    referralCount: Int,
    rank: ReferralRankInfo,
    onSelectPlan: (VipPlan) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCardElevated,
            border = BorderStroke(1.dp, HairlineGold)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .heightIn(max = 560.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Bonus & Rank Rewards",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close rewards sheet",
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferralRankCard(rank = rank)

                    NoticeBanner(
                        text = "Instant Purchase Bonus: Buy VIP 1 (Rs 204) to get Rs 1.99 bonus instantly—higher plans unlock bigger bonuses up to Rs 459.99! (Requires the updated Supabase purchase_vip_plan SQL.)",
                        icon = Icons.Rounded.WorkspacePremium,
                        accentColor = EmeraldSuccess
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Plan / Price", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("Instant Bonus", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                            }
                            HorizontalDivider(color = HairlineBorder)
                            SupabaseConfig.VIP_PLANS.forEachIndexed { idx, plan ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = formatPkrCompact(plan.price),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = ChampagneGold
                                        )
                                    }
                                    BonusBadgePill(bonusAmount = plan.purchaseBonus)
                                }
                                if (idx < SupabaseConfig.VIP_PLANS.lastIndex) {
                                    HorizontalDivider(color = HairlineBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }

                    Text(
                        text = "Rank Milestones: Bronze (0+) · Silver (3+) · Gold (10+) · Platinum (25+) · Ruby Master (50+ invites). Current invites: $referralCount.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Spacer(Modifier.height(10.dp))
                val affordableBest = SupabaseConfig.VIP_PLANS.lastOrNull { currentBalance + 0.001 >= it.price }
                if (affordableBest != null) {
                    RubyGoldButton(
                        text = "Buy ${affordableBest.name} (+${formatPkr(affordableBest.purchaseBonus, 2)})",
                        onClick = { onSelectPlan(affordableBest) }
                    )
                } else {
                    RubySecondaryButton(text = "Close", onClick = onDismiss)
                }
            }
        }
    }
}
