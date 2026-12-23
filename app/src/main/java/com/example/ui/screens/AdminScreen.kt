package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminQueueState

private enum class AdminTab { DEPOSITS, WITHDRAWALS, VIP }

@Composable
fun AdminScreen(
    adminState: AdminQueueState,
    onRefresh: () -> Unit,
    onReview: (AdminRequestItem, String) -> Unit,
    onViewProof: (String) -> Unit,
    onDismissPreview: () -> Unit,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableStateOf(AdminTab.DEPOSITS) }
    var pendingDecision by remember { mutableStateOf<Pair<AdminRequestItem, String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to profile",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Admin Control",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("admin_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh admin queue",
                    tint = ChampagneGold
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        NoticeBanner(
            text = "Protected admin area. Requires your account in admin_users with Supabase review RPCs configured.",
            icon = Icons.Rounded.Shield,
            accentColor = ChampagneGold
        )

        if (adminState.hasAccess == false && !adminState.isCheckingAccess) {
            Spacer(Modifier.height(16.dp))
            EmptyStateCard(
                title = "Admin Access Denied",
                subtitle = "Your account is not listed in public.admin_users on Supabase. Add your user ID to admin_users in the SQL Editor, then tap Refresh.",
                icon = Icons.Rounded.Shield
            )
            return@Column
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminFilterTab(
                label = "Deposits (${adminState.deposits.size})",
                selected = selectedTab == AdminTab.DEPOSITS,
                onClick = { selectedTab = AdminTab.DEPOSITS },
                modifier = Modifier.testTag("admin_tab_deposits")
            )
            AdminFilterTab(
                label = "Withdrawals (${adminState.withdrawals.size})",
                selected = selectedTab == AdminTab.WITHDRAWALS,
                onClick = { selectedTab = AdminTab.WITHDRAWALS },
                modifier = Modifier.testTag("admin_tab_withdrawals")
            )
            AdminFilterTab(
                label = "VIP Plans (${adminState.vipPurchases.size})",
                selected = selectedTab == AdminTab.VIP,
                onClick = { selectedTab = AdminTab.VIP },
                modifier = Modifier.testTag("admin_tab_vip")
            )
        }

        Spacer(Modifier.height(12.dp))

        val (items, errorMsg, emptyMsg) = when (selectedTab) {
            AdminTab.DEPOSITS -> Triple(adminState.deposits, adminState.depositsError, "No pending deposit requests.")
            AdminTab.WITHDRAWALS -> Triple(adminState.withdrawals, adminState.withdrawalsError, "No pending withdrawal requests.")
            AdminTab.VIP -> Triple(adminState.vipPurchases, adminState.vipError, "No pending VIP purchase requests.")
        }

        if (adminState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ChampagneGold)
            }
        } else if (!errorMsg.isNullOrBlank()) {
            NoticeBanner(text = errorMsg, isError = true)
        } else if (items.isEmpty()) {
            EmptyStateCard(
                title = "All Clear",
                subtitle = emptyMsg,
                icon = Icons.Rounded.CheckCircle
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    AdminRequestCard(
                        item = item,
                        isProcessing = adminState.isProcessingId == item.id,
                        isLoadingPreview = adminState.isLoadingPreview,
                        onViewProof = onViewProof,
                        onApprove = { pendingDecision = item to "approve" },
                        onReject = { pendingDecision = item to "reject" },
                        onShowToast = onShowToast
                    )
                }
            }
        }
    }

    adminState.previewImageUrl?.let { url ->
        ReceiptPreviewDialog(
            imageUrl = url,
            onDismiss = onDismissPreview
        )
    }

    pendingDecision?.let { (item, decision) ->
        val verb = if (decision == "approve") "Approve" else "Reject"
        ConfirmActionDialog(
            title = "$verb ${item.title}?",
            message = "Member: ${item.memberName}\n${if (item.tid.isNotBlank()) "TID: ${item.tid}\n" else ""}Are you sure you want to $verb this request?",
            confirmLabel = verb,
            isDestructive = decision == "reject",
            onConfirm = {
                pendingDecision = null
                onReview(item, decision)
            },
            onDismiss = { pendingDecision = null }
        )
    }
}

@Composable
private fun AdminFilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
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

@Composable
private fun AdminRequestCard(
    item: AdminRequestItem,
    isProcessing: Boolean,
    isLoadingPreview: Boolean,
    onViewProof: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    RubyCard(borderColor = HairlineGold.copy(alpha = 0.45f)) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = ChampagneGold
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Member: ${item.memberName}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary
        )
        Text(
            text = "Phone: ${item.memberPhone}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = "ID: ${item.userId}",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp
            ),
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.accountName.isNotBlank() || item.accountNumber.isNotBlank()) {
            Text(
                text = "Account: ${listOf(item.accountName, item.accountNumber).filter { it.isNotBlank() }.joinToString(" · ")}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        if (item.tid.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TID: ${item.tid}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(item.tid))
                        onShowToast("TID copied!")
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy transaction ID",
                        tint = ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (item.createdAt.isNotBlank()) {
            Text(
                text = "Submitted: ${formatIsoDate(item.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        if (item.screenshotPath.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            RubySecondaryButton(
                text = "View Payment Receipt",
                icon = Icons.Rounded.Image,
                loading = isLoadingPreview,
                onClick = { onViewProof(item.screenshotPath) },
                modifier = Modifier.testTag("admin_view_proof_${item.id}")
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onApprove,
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBg,
                    contentColor = EmeraldSuccess
                ),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_approve_${item.id}")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = EmeraldSuccess,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Approve", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onReject,
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DangerBg,
                    contentColor = DangerCoral
                ),
                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_reject_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reject", fontWeight = FontWeight.Bold)
            }
        }
    }
}
