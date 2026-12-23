package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DepositRecord
import com.example.data.SupabaseConfig
import com.example.data.VipPurchaseRecord
import com.example.data.WithdrawalRecord
import com.example.data.formatIsoDate
import com.example.data.formatPkr
import com.example.data.formatPkrCompact
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfaceField
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    DEPOSITS("Deposits"),
    WITHDRAWALS("Withdrawals"),
    VIP("VIP Plans")
}

private enum class StatusFilter(val label: String, val value: String?) {
    ALL("Any Status", null),
    PENDING("Pending", "pending"),
    APPROVED("Approved", "approved"),
    REJECTED("Rejected", "rejected")
}

private data class ReceiptDetail(
    val title: String,
    val amount: String,
    val status: String,
    val rows: List<Pair<String, String>>,
    val copyTid: String? = null
)

@Composable
fun HistoryScreen(
    deposits: List<DepositRecord>,
    withdrawals: List<WithdrawalRecord>,
    vipPurchases: List<VipPurchaseRecord>,
    isLoading: Boolean,
    depositsError: String?,
    withdrawalsError: String?,
    vipError: String?,
    onRefresh: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var statusFilter by remember { mutableStateOf(StatusFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedReceipt by remember { mutableStateOf<ReceiptDetail?>(null) }

    val approvedDepositsTotal = remember(deposits) {
        deposits.filter { it.status.equals("approved", ignoreCase = true) }.sumOf { it.amount }
    }
    val approvedWithdrawalsTotal = remember(withdrawals) {
        withdrawals.filter { it.status.equals("approved", ignoreCase = true) }.sumOf { it.amount }
    }
    val pendingTotalCount = remember(deposits, withdrawals, vipPurchases) {
        deposits.count { it.status.equals("pending", ignoreCase = true) } +
            withdrawals.count { it.status.equals("pending", ignoreCase = true) } +
            vipPurchases.count { it.status.equals("pending", ignoreCase = true) }
    }

    val query = searchQuery.trim().lowercase()
    val filteredDeposits = remember(deposits, statusFilter, query) {
        deposits.filter { r ->
            val okStatus = statusFilter.value == null || r.status.equals(statusFilter.value, ignoreCase = true)
            val okQuery = query.isEmpty() ||
                r.tid.lowercase().contains(query) ||
                r.paymentMethod.lowercase().contains(query) ||
                r.amount.toString().contains(query) ||
                r.status.lowercase().contains(query)
            okStatus && okQuery
        }
    }
    val filteredWithdrawals = remember(withdrawals, statusFilter, query) {
        withdrawals.filter { r ->
            val okStatus = statusFilter.value == null || r.status.equals(statusFilter.value, ignoreCase = true)
            val okQuery = query.isEmpty() ||
                r.accountName.lowercase().contains(query) ||
                r.accountNumber.lowercase().contains(query) ||
                r.paymentMethod.lowercase().contains(query) ||
                r.amount.toString().contains(query) ||
                r.status.lowercase().contains(query)
            okStatus && okQuery
        }
    }
    val filteredVips = remember(vipPurchases, statusFilter, query) {
        vipPurchases.filter { r ->
            val okStatus = statusFilter.value == null || r.status.equals(statusFilter.value, ignoreCase = true)
            val okQuery = query.isEmpty() ||
                r.planName.lowercase().contains(query) ||
                r.amount.toString().contains(query) ||
                r.status.lowercase().contains(query)
            okStatus && okQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Transaction History",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh history",
                            tint = TextSecondary
                        )
                    }
                }
            )
            Spacer(Modifier.height(6.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search TID, amount, method, or VIP…", color = TextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceField,
                    unfocusedContainerColor = SurfaceField,
                    focusedBorderColor = RubyPink,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { entry ->
                    val selected = filter == entry
                    val count = when (entry) {
                        HistoryFilter.ALL -> filteredDeposits.size + filteredWithdrawals.size + filteredVips.size
                        HistoryFilter.DEPOSITS -> filteredDeposits.size
                        HistoryFilter.WITHDRAWALS -> filteredWithdrawals.size
                        HistoryFilter.VIP -> filteredVips.size
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { filter = entry },
                        label = { Text("${entry.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RubyPink.copy(alpha = 0.22f),
                            selectedLabelColor = TextPrimary,
                            containerColor = SurfaceField,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HairlineBorder,
                            selectedBorderColor = RubyPink
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusFilter.entries.forEach { st ->
                    val selected = statusFilter == st
                    FilterChip(
                        selected = selected,
                        onClick = { statusFilter = st },
                        label = { Text(st.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGold.copy(alpha = 0.2f),
                            selectedLabelColor = ChampagneGold,
                            containerColor = SurfaceCard,
                            labelColor = TextMuted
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

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RubyCard(modifier = Modifier.weight(1f)) {
                    Text("Total In", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text(
                        text = formatPkrCompact(approvedDepositsTotal),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldSuccess
                    )
                }
                RubyCard(modifier = Modifier.weight(1f)) {
                    Text("Total Out", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text(
                        text = formatPkrCompact(approvedWithdrawalsTotal),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ChampagneGold
                    )
                }
                RubyCard(modifier = Modifier.weight(0.75f)) {
                    Text("Pending", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text(
                        text = pendingTotalCount.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = RubyPink
                    )
                }
            }
        }

        if (isLoading && deposits.isEmpty() && withdrawals.isEmpty() && vipPurchases.isEmpty()) {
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
                        Text("Loading transaction history…", color = TextSecondary)
                    }
                }
            }
        }

        // Deposits section
        if (filter == HistoryFilter.ALL || filter == HistoryFilter.DEPOSITS) {
            item {
                SectionHeader(title = "Deposits")
                if (!depositsError.isNullOrBlank()) {
                    NoticeBanner(text = depositsError, isError = true)
                } else if (filteredDeposits.isEmpty()) {
                    EmptyStateCard(
                        title = "No matching deposits",
                        subtitle = "Submitted online deposit requests will appear here.",
                        icon = Icons.Rounded.AccountBalanceWallet
                    )
                } else {
                    RubyCard {
                        filteredDeposits.forEachIndexed { index, r ->
                            HistoryRowItem(
                                amount = formatPkrCompact(r.amount),
                                subtitle = listOf(r.paymentMethod.ifBlank { "Deposit" }, formatIsoDate(r.createdAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                details = buildList {
                                    if (r.tid.isNotBlank()) add("Transaction ID: ${r.tid}")
                                },
                                status = r.status,
                                copyValue = r.tid.takeIf { it.isNotBlank() },
                                onCopy = { tid ->
                                    clipboard.setText(AnnotatedString(tid))
                                    onShowToast("TID copied: $tid")
                                },
                                onClick = {
                                    selectedReceipt = ReceiptDetail(
                                        title = "Deposit Receipt",
                                        amount = formatPkrCompact(r.amount),
                                        status = r.status,
                                        rows = buildList {
                                            add("Method" to r.paymentMethod.ifBlank { "Deposit" })
                                            if (r.tid.isNotBlank()) add("Transaction ID" to r.tid)
                                            add("Submitted" to formatIsoDate(r.createdAt))
                                            add("Record ID" to r.id.take(12))
                                        },
                                        copyTid = r.tid.takeIf { it.isNotBlank() }
                                    )
                                }
                            )
                            if (index < filteredDeposits.lastIndex) {
                                HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Withdrawals section
        if (filter == HistoryFilter.ALL || filter == HistoryFilter.WITHDRAWALS) {
            item {
                SectionHeader(title = "Withdrawals")
                if (!withdrawalsError.isNullOrBlank()) {
                    NoticeBanner(text = withdrawalsError, isError = true)
                } else if (filteredWithdrawals.isEmpty()) {
                    EmptyStateCard(
                        title = "No matching withdrawals",
                        subtitle = "Your withdrawal requests and statuses will appear here.",
                        icon = Icons.Rounded.ArrowUpward
                    )
                } else {
                    RubyCard {
                        filteredWithdrawals.forEachIndexed { index, r ->
                            HistoryRowItem(
                                amount = formatPkrCompact(r.amount),
                                subtitle = listOf(r.paymentMethod.ifBlank { "Withdrawal" }, formatIsoDate(r.createdAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                details = buildList {
                                    if (r.accountName.isNotBlank()) add("Account Holder: ${r.accountName}")
                                    if (r.accountNumber.isNotBlank()) add("Account / Wallet: ${r.accountNumber}")
                                },
                                status = r.status,
                                onClick = {
                                    selectedReceipt = ReceiptDetail(
                                        title = "Withdrawal Receipt",
                                        amount = formatPkrCompact(r.amount),
                                        status = r.status,
                                        rows = buildList {
                                            add("Method" to r.paymentMethod.ifBlank { "Withdrawal" })
                                            if (r.accountName.isNotBlank()) add("Account Holder" to r.accountName)
                                            if (r.accountNumber.isNotBlank()) add("Account Number" to r.accountNumber)
                                            add("Submitted" to formatIsoDate(r.createdAt))
                                            add("Record ID" to r.id.take(12))
                                        }
                                    )
                                }
                            )
                            if (index < filteredWithdrawals.lastIndex) {
                                HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        // VIP Purchases section
        if (filter == HistoryFilter.ALL || filter == HistoryFilter.VIP) {
            item {
                SectionHeader(title = "VIP Purchases")
                if (!vipError.isNullOrBlank()) {
                    NoticeBanner(text = vipError, isError = true)
                } else if (filteredVips.isEmpty()) {
                    EmptyStateCard(
                        title = "No matching VIP purchases",
                        subtitle = "Buy a VIP plan from the Home tab to get started.",
                        icon = Icons.Rounded.Diamond
                    )
                } else {
                    RubyCard {
                        filteredVips.forEachIndexed { index, r ->
                            val bonus = SupabaseConfig.VIP_PLANS.find { it.level == r.vipLevel }?.purchaseBonus ?: 0.0
                            HistoryRowItem(
                                amount = "${r.planName} · ${formatPkrCompact(r.amount)}",
                                subtitle = formatIsoDate(r.createdAt),
                                details = if (bonus > 0.0) listOf("Cashback Bonus: +${formatPkr(bonus, 2)}") else emptyList(),
                                status = r.status,
                                accentGold = true,
                                onClick = {
                                    selectedReceipt = ReceiptDetail(
                                        title = "${r.planName} Purchase",
                                        amount = formatPkrCompact(r.amount),
                                        status = r.status,
                                        rows = buildList {
                                            add("Plan" to r.planName)
                                            if (bonus > 0.0) add("Instant Bonus" to "+${formatPkr(bonus, 2)}")
                                            add("Submitted" to formatIsoDate(r.createdAt))
                                            add("Record ID" to r.id.take(12))
                                        }
                                    )
                                }
                            )
                            if (index < filteredVips.lastIndex) {
                                HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }

    selectedReceipt?.let { receipt ->
        Dialog(onDismissRequest = { selectedReceipt = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCardElevated,
                border = BorderStroke(1.dp, HairlineGold)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(receipt.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        StatusBadge(status = receipt.status)
                    }
                    Text(
                        text = receipt.amount,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp
                        ),
                        color = ChampagneGold
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            receipt.rows.forEach { (k, v) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(k, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    Text(
                                        v,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!receipt.copyTid.isNullOrBlank()) {
                            RubySecondaryButton(
                                text = "Copy TID",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(receipt.copyTid))
                                    onShowToast("TID copied: ${receipt.copyTid}")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        RubyGradientButton(
                            text = "Share",
                            icon = Icons.Rounded.Share,
                            onClick = {
                                val text = buildString {
                                    appendLine("Ruby Rest 2 — ${receipt.title}")
                                    appendLine("Amount: ${receipt.amount} (${receipt.status.uppercase()})")
                                    receipt.rows.forEach { (k, v) -> appendLine("$k: $v") }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text.trim())
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Receipt"))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RubySecondaryButton(text = "Close", onClick = { selectedReceipt = null })
                }
            }
        }
    }
}

@Composable
private fun HistoryRowItem(
    amount: String,
    subtitle: String,
    details: List<String>,
    status: String,
    accentGold: Boolean = false,
    copyValue: String? = null,
    onCopy: ((String) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = if (accentGold) ChampagneGold else TextPrimary
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            details.forEach { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextMuted
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (copyValue != null && onCopy != null) {
                IconButton(onClick = { onCopy(copyValue) }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy transaction ID",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            StatusBadge(status = status)
        }
    }
}
