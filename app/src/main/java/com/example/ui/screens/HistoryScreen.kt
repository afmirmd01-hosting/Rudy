package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DepositRecord
import com.example.data.VipPurchaseRecord
import com.example.data.WithdrawalRecord
import com.example.data.formatIsoDate
import com.example.data.formatPkrCompact
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyPink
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
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { entry ->
                    val selected = filter == entry
                    val count = when (entry) {
                        HistoryFilter.ALL -> deposits.size + withdrawals.size + vipPurchases.size
                        HistoryFilter.DEPOSITS -> deposits.size
                        HistoryFilter.WITHDRAWALS -> withdrawals.size
                        HistoryFilter.VIP -> vipPurchases.size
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
                } else if (deposits.isEmpty()) {
                    EmptyStateCard(
                        title = "No deposits yet",
                        subtitle = "Submitted online deposit requests will appear here.",
                        icon = Icons.Rounded.AccountBalanceWallet
                    )
                } else {
                    RubyCard {
                        deposits.forEachIndexed { index, r ->
                            HistoryRowItem(
                                amount = formatPkrCompact(r.amount),
                                subtitle = listOf(r.paymentMethod.ifBlank { "Deposit" }, formatIsoDate(r.createdAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                details = buildList {
                                    if (r.tid.isNotBlank()) add("Transaction ID: ${r.tid}")
                                },
                                status = r.status
                            )
                            if (index < deposits.lastIndex) {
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
                } else if (withdrawals.isEmpty()) {
                    EmptyStateCard(
                        title = "No withdrawals yet",
                        subtitle = "Your withdrawal requests and statuses will appear here.",
                        icon = Icons.Rounded.ArrowUpward
                    )
                } else {
                    RubyCard {
                        withdrawals.forEachIndexed { index, r ->
                            HistoryRowItem(
                                amount = formatPkrCompact(r.amount),
                                subtitle = listOf(r.paymentMethod.ifBlank { "Withdrawal" }, formatIsoDate(r.createdAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                details = buildList {
                                    if (r.accountName.isNotBlank()) add("Account Holder: ${r.accountName}")
                                    if (r.accountNumber.isNotBlank()) add("Account / Wallet: ${r.accountNumber}")
                                },
                                status = r.status
                            )
                            if (index < withdrawals.lastIndex) {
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
                } else if (vipPurchases.isEmpty()) {
                    EmptyStateCard(
                        title = "No VIP purchases yet",
                        subtitle = "Request a VIP plan from the Home tab to get started.",
                        icon = Icons.Rounded.Diamond
                    )
                } else {
                    RubyCard {
                        vipPurchases.forEachIndexed { index, r ->
                            HistoryRowItem(
                                amount = "${r.planName} · ${formatPkrCompact(r.amount)}",
                                subtitle = formatIsoDate(r.createdAt),
                                details = emptyList(),
                                status = r.status,
                                accentGold = true
                            )
                            if (index < vipPurchases.lastIndex) {
                                HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun HistoryRowItem(
    amount: String,
    subtitle: String,
    details: List<String>,
    status: String,
    accentGold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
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
        StatusBadge(status = status)
    }
}
