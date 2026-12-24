package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Profile
import com.example.data.ReferralMember
import com.example.data.SupabaseConfig
import com.example.data.computeReferralRank
import com.example.data.formatIsoDate
import com.example.data.formatPkrCompact
import com.example.data.makeRefCode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ReferralRankCard
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfaceField
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReferralsScreen(
    userId: String,
    profile: Profile?,
    referrals: List<ReferralMember>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val refCode = profile?.effectiveRefCode ?: makeRefCode(userId)
    val inviteUrl = "${SupabaseConfig.INVITE_BASE_URL}$refCode"
    val inviteMessage = "Join Ruby Rest 2 using my referral code $refCode and earn instant bonuses on VIP plans: $inviteUrl"
    val earnings = profile?.effectiveReferralEarnings ?: 0.0
    val rank = remember(referrals.size) { computeReferralRank(referrals.size) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "My Referrals",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh referrals",
                            tint = TextSecondary
                        )
                    }
                }
            )
        }

        // Member Rank Progress Card
        item {
            ReferralRankCard(rank = rank)
        }

        // Referral Code Card
        item {
            RubyCard(
                borderColor = HairlineGold.copy(alpha = 0.7f),
                backgroundColor = SurfaceCardElevated
            ) {
                Text(
                    text = "YOUR REFERRAL CODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = refCode,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = TextPrimary,
                    modifier = Modifier.testTag("referral_code_text")
                )
                Spacer(Modifier.height(12.dp))
                NoticeBanner(
                    text = "Referral Reward: 10% — Earn a 10% bonus whenever someone you invite buys an approved VIP plan (VIP 1 through VIP 10).",
                    icon = Icons.Rounded.CardGiftcard,
                    accentColor = ChampagneGold
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceField)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invitation Link",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Text(
                            text = inviteUrl,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            maxLines = 2,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(inviteUrl))
                        onShowToast("Invitation link copied!")
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Copy invitation link",
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RubySecondaryButton(
                        text = "Copy Code",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            clipboard.setText(AnnotatedString(refCode))
                            onShowToast("Referral code copied: $refCode")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_ref_code_button")
                    )
                    RubyGradientButton(
                        text = "Share Invite",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, inviteMessage)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Invitation"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_invite_button")
                    )
                }
                Spacer(Modifier.height(8.dp))
                RubySecondaryButton(
                    text = "Share on WhatsApp",
                    icon = Icons.Rounded.Chat,
                    onClick = {
                        val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(inviteMessage)}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                    },
                    modifier = Modifier.testTag("whatsapp_invite_share_button")
                )
            }
        }

        // Totals Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RubyCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Invites",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = referrals.size.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = RubyPink
                    )
                }
                RubyCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Referral Earnings",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatPkrCompact(earnings),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldSuccess
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Referral List")
        }

        if (isLoading) {
            item {
                RubyCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = RubyPink,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Loading referrals…", color = TextSecondary)
                    }
                }
            }
        } else if (!errorMessage.isNullOrBlank()) {
            item {
                NoticeBanner(text = errorMessage, isError = true)
            }
        } else if (referrals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No referrals yet",
                    subtitle = "Share your code to start earning 10% bonuses on approved VIP purchases.",
                    icon = Icons.Rounded.Group
                )
            }
        } else {
            item {
                RubyCard {
                    referrals.forEachIndexed { index, member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = RubyPink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = member.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = formatIsoDate(member.createdAt, dateOnly = true),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        if (index < referrals.lastIndex) {
                            HorizontalDivider(color = HairlineBorder)
                        }
                    }
                }
            }
        }
    }
}
