package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SupabaseConfig
import com.example.data.formatPkrCompact
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGoldButton
import com.example.ui.components.RubyGradientButton
import com.example.ui.components.RubySecondaryButton
import com.example.ui.components.RubyTextField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyPink
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfaceField
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun DepositScreen(
    prefilledAmount: String?,
    onConsumePrefilledAmount: () -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onSubmit: (amount: String, method: String, tid: String, proofUri: Uri?, onReset: () -> Unit) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var amountText by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(SupabaseConfig.PAYMENT_METHODS_DEPOSIT.first()) }
    var tidText by remember { mutableStateOf("") }
    var proofUri by remember { mutableStateOf<Uri?>(null) }
    var proofLabel by remember { mutableStateOf("") }
    var proofError by remember { mutableStateOf<String?>(null) }
    var inCheckoutStep by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }

    LaunchedEffect(prefilledAmount) {
        if (!prefilledAmount.isNullOrBlank()) {
            amountText = prefilledAmount
            onConsumePrefilledAmount()
        }
    }

    LaunchedEffect(inCheckoutStep) {
        if (inCheckoutStep) {
            remainingSeconds = 15 * 60
            while (remainingSeconds > 0 && inCheckoutStep) {
                delay(1000L)
                remainingSeconds--
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase().orEmpty()
        if (mime !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) {
            proofError = "Only JPG, PNG, or WebP receipt images are allowed."
            proofUri = null
            proofLabel = ""
            return@rememberLauncherForActivityResult
        }
        var fileName = "Payment receipt"
        var fileSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c ->
                if (c.moveToFirst()) {
                    fileName = c.getString(0) ?: fileName
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) fileSize = c.getLong(idx)
                }
            }
        if (fileSize > SupabaseConfig.MAX_PROOF_BYTES) {
            proofError = "Image must be smaller than 5 MB."
            proofUri = null
            proofLabel = ""
            return@rememberLauncherForActivityResult
        }
        proofError = null
        proofUri = uri
        proofLabel = if (fileSize > 0) {
            "$fileName (${String.format("%.2f", fileSize / (1024f * 1024f))} MB)"
        } else {
            fileName
        }
    }

    val parsedAmount = amountText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timerLabel = String.format("%02d:%02d", minutes, seconds)

    AnimatedContent(
        targetState = inCheckoutStep,
        label = "deposit_checkout_step",
        modifier = modifier.fillMaxSize()
    ) { checkoutActive ->
        if (!checkoutActive) {
            // STEP 1: Teen Patti–style amount & wallet selector
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(title = "Online Deposit")

                if (!successMessage.isNullOrBlank()) {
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

                // Wallet picker grid
                RubyCard {
                    Text(
                        text = "1. Select Wallet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    val methodRows = SupabaseConfig.PAYMENT_METHODS_DEPOSIT.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        methodRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { method ->
                                    val selected = selectedMethod == method
                                    val accent = when (method) {
                                        "JazzCash" -> RubyPink
                                        "EasyPaisa" -> EmeraldSuccess
                                        else -> ChampagneGold
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedMethod = method },
                                        color = if (selected) accent.copy(alpha = 0.18f) else SurfaceField,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) accent else HairlineBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (method == "Bank Transfer") Icons.Rounded.AccountBalance else Icons.Rounded.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = if (selected) accent else TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = method,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) TextPrimary else TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Amount chip grid (all VIP plan prices!)
                RubyCard {
                    Text(
                        text = "2. Select Amount (PKR)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    val amountChunks = SupabaseConfig.QUICK_DEPOSIT_AMOUNTS.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        amountChunks.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { preset ->
                                    val selected = amountText == preset.toString()
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { amountText = preset.toString() },
                                        color = if (selected) RubyDeep else SurfaceField,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) ChampagneGold else HairlineBorder
                                        )
                                    ) {
                                        Text(
                                            text = "Rs ${formatPkrCompact(preset.toDouble()).removePrefix("Rs ")}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (selected) ChampagneGold else TextPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 13.dp)
                                        )
                                    }
                                }
                                repeat(2 - row.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    RubyTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' }) amountText = input
                        },
                        label = "Or Enter Custom Amount (PKR)",
                        placeholder = "e.g. 204",
                        leadingIcon = Icons.Rounded.Payments,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        useMonospace = true,
                        modifier = Modifier.testTag("deposit_amount_input")
                    )

                    Spacer(Modifier.height(16.dp))
                    RubyGoldButton(
                        text = if (parsedAmount > 0.0) "Pay ${formatPkrCompact(parsedAmount)} via $selectedMethod" else "Select Amount to Pay",
                        enabled = parsedAmount > 0.0,
                        icon = Icons.Rounded.Payments,
                        onClick = { inCheckoutStep = true },
                        modifier = Modifier.testTag("deposit_continue_checkout_button")
                    )
                }

                NoticeBanner(
                    text = "Select an amount and wallet above to open your guided checkout. Transfer the exact amount, submit your TID & receipt, and your balance updates after admin verification.",
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = ChampagneGold
                )
                Spacer(Modifier.height(8.dp))
            }
        } else {
            // STEP 2: Guided Online Wallet Checkout Sheet
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { inCheckoutStep = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Change deposit amount",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = "$selectedMethod Checkout",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(SurfaceCardElevated)
                            .border(1.dp, HairlineGold, RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = timerLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = ChampagneGold
                        )
                    }
                }

                // Locked Order Summary + Recipient Card
                RubyCard(
                    borderColor = HairlineGold,
                    backgroundColor = SurfaceCardElevated
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "AMOUNT TO PAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = formatPkrCompact(parsedAmount),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 30.sp
                                ),
                                color = TextPrimary
                            )
                        }
                        IconButton(onClick = {
                            val amtClean = parsedAmount.toLong().toString()
                            clipboard.setText(AnnotatedString(amtClean))
                            onShowToast("Amount copied: $amtClean")
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy exact amount",
                                tint = ChampagneGold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceField)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Send to JazzCash Number",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = SupabaseConfig.JAZZCASH_NUMBER,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = "Account Holder: ${SupabaseConfig.ACCOUNT_HOLDER_NAME}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(SupabaseConfig.JAZZCASH_NUMBER))
                                onShowToast("Number copied: ${SupabaseConfig.JAZZCASH_NUMBER}")
                            },
                            modifier = Modifier.testTag("copy_payment_number_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy JazzCash number",
                                tint = ChampagneGold
                            )
                        }
                    }

                    if (selectedMethod == "JazzCash" || selectedMethod == "EasyPaisa") {
                        Spacer(Modifier.height(10.dp))
                        val pkg = if (selectedMethod == "JazzCash") SupabaseConfig.JAZZCASH_PACKAGE else SupabaseConfig.EASYPAISA_PACKAGE
                        RubySecondaryButton(
                            text = "Open $selectedMethod App",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                clipboard.setText(AnnotatedString(SupabaseConfig.JAZZCASH_NUMBER))
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                                if (launchIntent != null) {
                                    context.startActivity(launchIntent)
                                    onShowToast("Number copied! Send ${formatPkrCompact(parsedAmount)} in $selectedMethod.")
                                } else {
                                    onShowToast("Number copied! Open $selectedMethod on your phone to send ${formatPkrCompact(parsedAmount)}.")
                                }
                            },
                            modifier = Modifier.testTag("open_wallet_app_button")
                        )
                    }
                }

                // Proof submission card
                RubyCard {
                    Text(
                        text = "Confirm Payment & Upload Proof",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "After sending ${formatPkrCompact(parsedAmount)} and approving your wallet PIN, enter the TID and attach the screenshot below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    RubyTextField(
                        value = tidText,
                        onValueChange = { if (it.length <= 120) tidText = it },
                        label = "Transaction ID / TID",
                        placeholder = "Enter exact TID from SMS / receipt",
                        leadingIcon = Icons.Rounded.Receipt,
                        useMonospace = true,
                        modifier = Modifier.testTag("deposit_tid_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Payment Receipt (JPG, PNG, or WebP · Max 5 MB)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    if (proofUri == null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("deposit_pick_receipt_button"),
                            color = SurfaceField,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(RubyPink.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = "Attach payment receipt screenshot",
                                        tint = RubyPink,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = "Tap to attach payment screenshot",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceField,
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = proofUri,
                                    contentDescription = "Selected receipt thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SurfaceCardElevated)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Receipt attached",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldSuccess
                                        )
                                    }
                                    Text(
                                        text = proofLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    proofUri = null
                                    proofLabel = ""
                                    proofError = null
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove selected receipt",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (!proofError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        NoticeBanner(text = proofError!!, isError = true)
                    }
                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        NoticeBanner(text = errorMessage, isError = true)
                    }

                    Spacer(Modifier.height(16.dp))
                    RubyGradientButton(
                        text = "Submit Payment Proof (${formatPkrCompact(parsedAmount)})",
                        loading = isSubmitting,
                        icon = Icons.Rounded.VerifiedUser,
                        onClick = {
                            onSubmit(amountText, selectedMethod, tidText, proofUri) {
                                amountText = ""
                                tidText = ""
                                proofUri = null
                                proofLabel = ""
                                proofError = null
                                inCheckoutStep = false
                            }
                        },
                        modifier = Modifier.testTag("deposit_submit_button")
                    )
                }

                NoticeBanner(
                    text = "Note: Instant push-PIN auto-deduction requires official JazzCash/EasyPaisa Merchant API keys + a server webhook. Submitted proofs are sent directly to the admin queue for balance credit.",
                    accentColor = TextMuted
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
