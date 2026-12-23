package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Profile
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.RubyTextField
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DangerBg
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyCoral
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfaceField
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val faqItems = listOf(
    "How do deposits work?" to "Select a wallet and amount on the Deposit tab, transfer the exact PKR amount to the official number shown, then enter your TID and upload the receipt screenshot. Balance updates once approved.",
    "Why can't I buy a VIP plan yet?" to "Your account balance must cover the full price of the VIP plan before purchase. Tap Deposit on any plan card to open checkout pre-filled with the exact shortfall.",
    "How does Daily Claim work?" to "Each approved active VIP plan can be claimed once every 24 hours from the Home tab. Profit is added straight to your balance.",
    "How do I earn the 10% Referral Bonus?" to "Share your RUBY referral code or invite link from the Referrals tab. When your invited member completes an approved VIP purchase (VIP 1–10), you receive 10% of the plan price.",
    "How do withdrawals work?" to "Save your default payout account below so Withdraw auto-fills your details. All withdrawal requests are reviewed before payout and balance deduction."
)

@Composable
fun ProfileScreen(
    email: String,
    userId: String,
    profile: Profile?,
    isAdminAllowed: Boolean,
    isSaving: Boolean,
    onSaveProfile: (fullName: String, phone: String, accountName: String, accountNumber: String) -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    var fullName by remember { mutableStateOf(profile?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var accountName by remember { mutableStateOf(profile?.accountName.orEmpty()) }
    var accountNumber by remember { mutableStateOf(profile?.accountNumber.orEmpty()) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(profile?.id, profile?.fullName, profile?.phone, profile?.accountName, profile?.accountNumber) {
        if (profile != null) {
            if (fullName.isBlank()) fullName = profile.fullName
            if (phone.isBlank()) phone = profile.phone
            if (accountName.isBlank()) accountName = profile.accountName
            if (accountNumber.isBlank()) accountNumber = profile.accountNumber
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to dashboard",
                    tint = TextPrimary
                )
            }
            Text(
                text = "My Profile",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        }

        // Identity header card
        RubyCard(backgroundColor = SurfaceCardElevated) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(RubyPink, RubyCoral))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (profile?.fullName?.firstOrNull()
                            ?: email.firstOrNull()
                            ?: 'M').uppercaseChar().toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile?.fullName?.ifBlank { "Member" } ?: "Member",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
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
                        text = "Member Account ID",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text(
                        text = userId.take(18) + if (userId.length > 18) "…" else "",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp
                        ),
                        color = TextPrimary
                    )
                }
                IconButton(onClick = {
                    clipboard.setText(AnnotatedString(userId))
                    onShowToast("Account ID copied.")
                }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy member account ID",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Edit profile & Saved Payout Account card
        RubyCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Profile & Saved Payout Account",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Text(
                text = "Saved account details automatically pre-fill on the Withdraw screen.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(Modifier.height(12.dp))
            RubyTextField(
                value = fullName,
                onValueChange = { if (it.length <= 80) fullName = it },
                label = "Full Name",
                placeholder = "Your display name",
                leadingIcon = Icons.Rounded.Person,
                modifier = Modifier.testTag("profile_name_input")
            )
            Spacer(Modifier.height(12.dp))
            RubyTextField(
                value = phone,
                onValueChange = { if (it.length <= 25) phone = it },
                label = "Phone Number",
                placeholder = "e.g. 03XXXXXXXXX",
                leadingIcon = Icons.Rounded.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                useMonospace = true,
                modifier = Modifier.testTag("profile_phone_input")
            )
            Spacer(Modifier.height(12.dp))
            RubyTextField(
                value = accountName,
                onValueChange = { if (it.length <= 100) accountName = it },
                label = "Default Payout Holder Name",
                placeholder = "JazzCash / EasyPaisa / Bank title",
                leadingIcon = Icons.Rounded.Badge,
                modifier = Modifier.testTag("profile_account_name_input")
            )
            Spacer(Modifier.height(12.dp))
            RubyTextField(
                value = accountNumber,
                onValueChange = { if (it.length <= 100) accountNumber = it },
                label = "Default Payout Wallet / Account Number",
                placeholder = "e.g. 03XXXXXXXXX",
                leadingIcon = Icons.Rounded.PhoneAndroid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                useMonospace = true,
                modifier = Modifier.testTag("profile_account_number_input")
            )
            Spacer(Modifier.height(14.dp))
            RubyGradientButton(
                text = "Save Profile & Payout Info",
                loading = isSaving,
                icon = Icons.Rounded.Save,
                onClick = { onSaveProfile(fullName, phone, accountName, accountNumber) },
                modifier = Modifier.testTag("profile_save_button")
            )
        }

        // In-app Help & Rules (FAQ)
        RubyCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Help & Rules (FAQ)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(8.dp))
            faqItems.forEachIndexed { index, (question, answer) ->
                val expanded = expandedFaqIndex == index
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedFaqIndex = if (expanded) null else index
                        }
                        .padding(vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = question,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (expanded) ChampagneGold else TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                            tint = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                if (index < faqItems.lastIndex) {
                    HorizontalDivider(color = HairlineBorder)
                }
            }
        }

        // Admin panel entry — strictly visible only for afmir@gmail.com
        if (isAdminAllowed) {
            RubyCard(borderColor = HairlineGold.copy(alpha = 0.7f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Control Panel",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Authorized admin can review pending deposits, withdrawals, and VIP requests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                RubySecondaryButton(
                    text = "Open Admin Panel",
                    icon = Icons.Rounded.AdminPanelSettings,
                    onClick = onOpenAdmin,
                    modifier = Modifier.testTag("open_admin_button")
                )
            }
        }

        // Logout button
        RubyCard(
            borderColor = DangerCoral.copy(alpha = 0.35f),
            backgroundColor = DangerBg.copy(alpha = 0.5f)
        ) {
            RubySecondaryButton(
                text = "Log Out",
                icon = Icons.AutoMirrored.Rounded.Logout,
                onClick = { showLogoutDialog = true },
                modifier = Modifier.testTag("logout_button")
            )
        }

        Text(
            text = "Ruby Rest 2 · Version 1.0",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Log Out?",
            message = "You will be signed out of Ruby Rest 2 on this device.",
            confirmLabel = "Log Out",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}
