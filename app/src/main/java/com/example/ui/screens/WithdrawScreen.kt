package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SupabaseConfig
import com.example.data.formatPkr
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGoldButton
import com.example.ui.components.RubyTextField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBg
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
fun WithdrawScreen(
    currentBalance: Double,
    savedAccountName: String,
    savedAccountNumber: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onSubmit: (amount: String, method: String, accountName: String, accountNumber: String, onReset: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var amountText by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(SupabaseConfig.PAYMENT_METHODS_WITHDRAW.first()) }
    var accountName by remember { mutableStateOf(savedAccountName) }
    var accountNumber by remember { mutableStateOf(savedAccountNumber) }

    androidx.compose.runtime.LaunchedEffect(savedAccountName, savedAccountNumber) {
        if (accountName.isBlank() && savedAccountName.isNotBlank()) accountName = savedAccountName
        if (accountNumber.isBlank() && savedAccountNumber.isNotBlank()) accountNumber = savedAccountNumber
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = "Withdrawal Request")

        // Balance Summary Card
        RubyCard(
            borderColor = HairlineGold.copy(alpha = 0.7f),
            backgroundColor = SurfaceCardElevated
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Available Displayed Balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = formatPkr(currentBalance),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ChampagneGold
                    )
                }
            }
        }

        // Withdrawal Form
        RubyCard {
            RubyTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) amountText = input
                },
                label = "Amount (PKR)",
                placeholder = "Enter amount to withdraw",
                leadingIcon = Icons.Rounded.Payments,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                useMonospace = true,
                modifier = Modifier.testTag("withdraw_amount_input")
            )

            if (currentBalance >= 1.0) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("25%" to 0.25, "50%" to 0.50, "Max" to 1.0).forEach { (label, factor) ->
                        val computed = kotlin.math.floor(currentBalance * factor).toLong()
                        if (computed > 0L) {
                            FilterChip(
                                selected = amountText == computed.toString(),
                                onClick = { amountText = computed.toString() },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGold.copy(alpha = 0.2f),
                                    selectedLabelColor = ChampagneGold,
                                    containerColor = SurfaceField,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = amountText == computed.toString(),
                                    borderColor = HairlineBorder,
                                    selectedBorderColor = ChampagneGold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupabaseConfig.PAYMENT_METHODS_WITHDRAW.forEach { method ->
                    val selected = selectedMethod == method
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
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

            Spacer(Modifier.height(14.dp))
            RubyTextField(
                value = accountName,
                onValueChange = { if (it.length <= 100) accountName = it },
                label = "Account Holder Name",
                placeholder = "Full name on JazzCash / EasyPaisa / Bank",
                leadingIcon = Icons.Rounded.Badge,
                modifier = Modifier.testTag("withdraw_name_input")
            )

            Spacer(Modifier.height(14.dp))
            RubyTextField(
                value = accountNumber,
                onValueChange = { if (it.length <= 100) accountNumber = it },
                label = "Account / Wallet Number",
                placeholder = "e.g. 03XXXXXXXXX",
                leadingIcon = Icons.Rounded.PhoneAndroid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                useMonospace = true,
                modifier = Modifier.testTag("withdraw_account_input")
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                NoticeBanner(text = errorMessage, isError = true)
            }
            if (!successMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldBg)
                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = successMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            RubyGoldButton(
                text = "Submit Withdrawal Request",
                loading = isSubmitting,
                icon = Icons.Rounded.ArrowUpward,
                onClick = {
                    onSubmit(amountText, selectedMethod, accountName, accountNumber) {
                        amountText = ""
                        accountName = ""
                        accountNumber = ""
                    }
                },
                modifier = Modifier.testTag("withdraw_submit_button")
            )
        }

        NoticeBanner(
            text = "All withdrawal requests are verified on the server by an administrator before payout and balance deduction.",
            accentColor = TextMuted
        )
        Spacer(Modifier.height(8.dp))
    }
}
