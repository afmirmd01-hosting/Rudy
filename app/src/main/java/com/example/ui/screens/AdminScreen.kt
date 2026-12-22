package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminRequestItem
import com.example.data.formatIsoDate
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.RubyCard
import com.example.ui.components.RubySecondaryButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DangerBg
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceField
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminQueueState

private enum class AdminTab(val label: String) {
    DEPOSITS("Deposits"),
    WITHDRAWALS("Withdrawals"),
    VIP("VIP Plans")
}

private data class PendingDecision(
    val item: AdminRequestItem,
    val decision: String
)

@Composable
fun AdminScreen(
    adminState: AdminQueueState,
    onRefresh: () -> Unit,
    onReview: (AdminRequestItem, String) -> Unit,
    onViewProof: (String) -> Unit,
    onDismissPreview: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(AdminTab.DEPOSITS) }
    var pendingDecision by remember { mutableStateOf<PendingDecision?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to profile",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "Admin Control",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh admin requests",
                        tint = ChampagneGold
                    )
                }
            }
        }

        item {
            NoticeBanner(
                text = "This section requires your account to be listed in admin_users with secure Supabase review RPCs configured.",
                icon = Icons.Rounded.Shield,
                accentColor = ChampagneGold
            )
        }

        if (adminState.isCheckingAccess || (adminState.isLoading && adminState.hasAccess == null)) {
            item {
                RubyCard(borderColor = HairlineGold) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text("Checking administrator access…", color = TextSecondary)
                    }
                }
            }
        } else if (adminState.hasAccess == false) {
            item {
                NoticeBanner(
                    text = "Your account does not have admin access. Verify admin_users and RLS policies in Supabase.",
                    isError = true
                )
                Spacer(Modifier.height(10.dp))
                RubySecondaryButton(text = "Retry Check", onClick = onRefresh)
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTab.entries.forEach { tab ->
                        val count = when (tab) {
                            AdminTab.DEPOSITS -> adminState.deposits.size
                            AdminTab.WITHDRAWALS -> adminState.withdrawals.size
                            AdminTab.VIP -> adminState.vipPurchases.size
                        }
                        val selected = selectedTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            label = { Text("${tab.label} ($count)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold.copy(alpha = 0.2f),
                                selectedLabelColor = ChampagneGold,
                                containerColor = SurfaceField,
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
            }

            val (queue, queueError, emptyLabel) = when (selectedTab) {
                AdminTab.DEPOSITS -> Triple(adminState.deposits, adminState.depositsError, "No pending deposit requests.")
                AdminTab.WITHDRAWALS -> Triple(adminState.withdrawals, adminState.withdrawalsError, "No pending withdrawal requests.")
                AdminTab.VIP -> Triple(adminState.vipPurchases, adminState.vipError, "No pending VIP purchase requests.")
            }

            if (adminState.isLoading) {
                item {
                    RubyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = RubyPink, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Text("Loading pending ${selectedTab.label.lowercase()}…", color = TextSecondary)
                        }
                    }
                }
            } else if (!queueError.isNullOrBlank()) {
                item {
                    NoticeBanner(text = queueError, isError = true)
                }
            } else if (queue.isEmpty()) {
                item {
                    EmptyStateCard(title = emptyLabel, subtitle = "All requests in this queue are processed.")
                }
            } else {
                items(queue, key = { "${it.table}-${it.id}" }) { item ->
                    AdminRequestCard(
                        item = item,
                        isProcessing = adminState.isProcessingId == item.id,
                        isLoadingPreview = adminState.isLoadingPreview,
                        onApprove = { pendingDecision = PendingDecision(item, "approve") },
                        onReject = { pendingDecision = PendingDecision(item, "reject") },
                        onViewProof = { onViewProof(item.screenshotPath) }
                    )
                }
            }
        }
    }

    pendingDecision?.let { pending ->
        val isApprove = pending.decision == "approve"
        ConfirmActionDialog(
            title = if (isApprove) "Approve Request?" else "Reject Request?",
            message = "Are you sure you want to ${pending.decision} ${pending.item.title} for ${pending.item.memberName}?",
            confirmLabel = if (isApprove) "Approve" else "Reject",
            isDestructive = !isApprove,
            onConfirm = {
                pendingDecision = null
                onReview(pending.item, pending.decision)
            },
            onDismiss = { pendingDecision = null }
        )
    }

    adminState.previewImageUrl?.let { url ->
        ReceiptPreviewDialog(
            imageUrl = url,
            onDismiss = onDismissPreview
        )
    }
}

@Composable
private fun AdminRequestCard(
    item: AdminRequestItem,
    isProcessing: Boolean,
    isLoadingPreview: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onViewProof: () -> Unit
) {
    RubyCard(borderColor = HairlineGold.copy(alpha = 0.55f)) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = ChampagneGold
        )
        if (item.subtitle.isNotBlank()) {
            Text(text = item.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        Text(text = "Member: ${item.memberName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Text(text = "Phone: ${item.memberPhone}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = "ID: ${item.userId}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp),
            color = TextMuted
        )
        if (item.tid.isNotBlank()) {
            Text(
                text = "Transaction ID: ${item.tid}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = TextPrimary
            )
        }
        if (item.accountName.isNotBlank() || item.accountNumber.isNotBlank()) {
            Text(
                text = "Account: ${item.accountName} ${item.accountNumber}".trim(),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        if (item.createdAt.isNotBlank()) {
            Text(
                text = "Submitted: ${formatIsoDate(item.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        if (item.table == "deposits" && item.screenshotPath.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onViewProof,
                enabled = !isLoadingPreview,
                modifier = Modifier.testTag("admin_view_proof_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = RubyPink
                )
                Spacer(Modifier.size(6.dp))
                Text("View Payment Receipt", color = RubyPink)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onApprove,
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBg,
                    contentColor = EmeraldSuccess
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_approve_${item.id}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Approve")
            }
            Button(
                onClick = onReject,
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DangerBg,
                    contentColor = DangerCoral
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_reject_${item.id}")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Reject")
            }
        }
    }
}
