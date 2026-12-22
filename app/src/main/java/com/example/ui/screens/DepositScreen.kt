package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SupabaseConfig
import com.example.ui.components.NoticeBanner
import com.example.ui.components.RubyCard
import com.example.ui.components.RubyGradientButton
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

@Composable
fun DepositScreen(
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = "Online Deposit Request")

        // Highlighted Payment Recipient Card
        RubyCard(
            borderColor = HairlineGold,
            backgroundColor = SurfaceCardElevated
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Step 1 · Send Payment Here",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold
                )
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
                        text = "JazzCash Number",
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
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Account Holder: ${SupabaseConfig.ACCOUNT_HOLDER_NAME}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(SupabaseConfig.JAZZCASH_NUMBER))
                        onShowToast("JazzCash number copied: ${SupabaseConfig.JAZZCASH_NUMBER}")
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
        }

        // Deposit Form Card
        RubyCard {
            Text(
                text = "Step 2 · Submit Payment Proof",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Spacer(Modifier.height(12.dp))

            RubyTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) amountText = input
                },
                label = "Amount (PKR)",
                placeholder = "e.g. 204",
                leadingIcon = Icons.Rounded.Payments,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                useMonospace = true,
                modifier = Modifier.testTag("deposit_amount_input")
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupabaseConfig.QUICK_DEPOSIT_AMOUNTS.forEach { preset ->
                    val selected = amountText == preset.toString()
                    FilterChip(
                        selected = selected,
                        onClick = { amountText = preset.toString() },
                        label = { Text("Rs $preset", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RubyDeep,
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
                SupabaseConfig.PAYMENT_METHODS_DEPOSIT.forEach { method ->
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
                            .padding(vertical = 24.dp, horizontal = 16.dp),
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
                            text = "Tap to select payment screenshot",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Uses Android Photo Picker (no storage permission needed)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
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
                                .size(68.dp)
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
            RubyGradientButton(
                text = "Submit Deposit Request",
                loading = isSubmitting,
                icon = Icons.Rounded.VerifiedUser,
                onClick = {
                    onSubmit(amountText, selectedMethod, tidText, proofUri) {
                        amountText = ""
                        tidText = ""
                        proofUri = null
                        proofLabel = ""
                        proofError = null
                    }
                },
                modifier = Modifier.testTag("deposit_submit_button")
            )
        }

        NoticeBanner(
            text = "An administrator will verify your Transaction ID and receipt image before crediting your balance. File type and size (max 5 MB) are validated automatically before upload.",
            icon = Icons.Rounded.VerifiedUser,
            accentColor = ChampagneGold
        )
        Spacer(Modifier.height(8.dp))
    }
}
