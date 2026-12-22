package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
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

@Composable
fun ProfileScreen(
    email: String,
    userId: String,
    profile: Profile?,
    isSaving: Boolean,
    onSaveName: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    var fullName by remember { mutableStateOf(profile?.fullName.orEmpty()) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.fullName) {
        if (profile != null && fullName.isBlank()) {
            fullName = profile.fullName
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

        // Edit profile card
        RubyCard {
            RubyTextField(
                value = fullName,
                onValueChange = { if (it.length <= 80) fullName = it },
                label = "Full Name",
                placeholder = "Your display name",
                leadingIcon = Icons.Rounded.Person,
                modifier = Modifier.testTag("profile_name_input")
            )
            Spacer(Modifier.height(14.dp))
            RubyGradientButton(
                text = "Save Profile",
                loading = isSaving,
                icon = Icons.Rounded.Save,
                onClick = { onSaveName(fullName) },
                modifier = Modifier.testTag("profile_save_button")
            )
        }

        // Admin panel entry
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
                        text = "Authorized admins can review pending deposits, withdrawals, and VIP requests.",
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

        Spacer(Modifier.height(12.dp))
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
