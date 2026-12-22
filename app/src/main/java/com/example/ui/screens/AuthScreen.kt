package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyBrandMark
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.RubyTextField
import com.example.ui.theme.HairlineRuby
import com.example.ui.theme.RubyGlow
import com.example.ui.theme.RubyPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuthMode

@Composable
fun AuthScreen(
    authMode: AuthMode,
    isBusy: Boolean,
    errorMessage: String?,
    onSetMode: (AuthMode) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var refCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            RubyBrandMark()

            // Hero Card with generated crystal artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, HairlineRuby, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ruby_hero_1797937310169),
                    contentDescription = "Ruby Rest 2 decorative crystal artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xD90A0E1B),
                                    Color(0x99261630),
                                    Color(0x55121828)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "WELCOME TO RUBY REST 2",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = RubyGlow
                    )
                    Text(
                        text = "Your Member Dashboard",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "Manage VIP plans, online payments, daily claims, and referrals securely.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Auth Card
            RubyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (authMode == AuthMode.LOGIN) {
                        RubyGradientButton(
                            text = "Login",
                            onClick = { onSetMode(AuthMode.LOGIN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_tab_button")
                        )
                        RubySecondaryButton(
                            text = "Register",
                            onClick = { onSetMode(AuthMode.SIGNUP) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("signup_tab_button")
                        )
                    } else {
                        RubySecondaryButton(
                            text = "Login",
                            onClick = { onSetMode(AuthMode.LOGIN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_tab_button")
                        )
                        RubyGradientButton(
                            text = "Register",
                            onClick = { onSetMode(AuthMode.SIGNUP) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("signup_tab_button")
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    RubyTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        placeholder = "you@example.com",
                        leadingIcon = Icons.Rounded.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.testTag("auth_email_input")
                    )

                    RubyTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        placeholder = "At least 6 characters",
                        leadingIcon = Icons.Rounded.Lock,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = TextSecondary
                                )
                            }
                        },
                        modifier = Modifier.testTag("auth_password_input")
                    )

                    AnimatedVisibility(visible = authMode == AuthMode.SIGNUP) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            RubyTextField(
                                value = fullName,
                                onValueChange = { if (it.length <= 80) fullName = it },
                                label = "Full Name",
                                placeholder = "Your name",
                                leadingIcon = Icons.Rounded.Person,
                                modifier = Modifier.testTag("auth_name_input")
                            )
                            RubyTextField(
                                value = refCode,
                                onValueChange = { if (it.length <= 40) refCode = it },
                                label = "Referral Code (optional)",
                                placeholder = "e.g. RUBY-ABC1234",
                                leadingIcon = Icons.Rounded.CardGiftcard,
                                useMonospace = true,
                                modifier = Modifier.testTag("auth_ref_input")
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        NoticeBanner(text = errorMessage, isError = true)
                    }

                    Spacer(Modifier.height(2.dp))

                    RubyGradientButton(
                        text = if (authMode == AuthMode.LOGIN) "Log In" else "Create Account",
                        loading = isBusy,
                        onClick = {
                            if (authMode == AuthMode.LOGIN) {
                                onLogin(email, password)
                            } else {
                                onRegister(email, password, fullName, refCode)
                            }
                        },
                        modifier = Modifier.testTag("auth_submit_button")
                    )

                    if (authMode == AuthMode.SIGNUP) {
                        Text(
                            text = "If email confirmation is enabled, check your inbox for the verification link after registering.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent
            ) {
                NoticeBanner(
                    text = "Keep your account secure. Never share your password with anyone.",
                    icon = Icons.Rounded.Shield,
                    accentColor = RubyPink
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
