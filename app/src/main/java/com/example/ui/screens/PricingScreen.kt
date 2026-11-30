package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.openExternalWebsite
import kotlinx.coroutines.launch

private data class PricingTier(
    val id: String,
    val badge: String,
    val title: String,
    val price: String,
    val description: String,
    val ctaLabel: String,
    val prefillValue: String,
    val isHighlighted: Boolean
)

private val VaelorisPricingTiers = listOf(
    PricingTier(
        id = "free_sample",
        badge = "WELCOME OFFER",
        title = "First Sample Report (FREE — ₹0)",
        price = "₹0",
        description = "Try Vaeloris risk-free! Send us 1 sample dataset, receipt list, or sales summary and receive a free AI-powered preview report within 24 hours.",
        ctaLabel = "Claim Free Sample",
        prefillValue = "Free First Sample",
        isHighlighted = true
    ),
    PricingTier(
        id = "quick_extract",
        badge = "LAUNCH OFFER",
        title = "Quick Extract & Summary",
        price = "₹149 / task",
        description = "Clean entity, invoice, or ledger extraction plus an executive-ready summary delivered with zero manual cleanup.",
        ctaLabel = "Select ₹149 Plan",
        prefillValue = "Quick Extract & Summary (₹149 / task)",
        isHighlighted = false
    ),
    PricingTier(
        id = "business_analysis",
        badge = "LAUNCH OFFER",
        title = "Business Data Analysis",
        price = "₹399 / report",
        description = "Full ₹ profit-margin breakdown, expense percentages, bottleneck & waste audit, and prioritized recommendations.",
        ctaLabel = "Select ₹399 Plan",
        prefillValue = "Business Data Analysis (₹399 / report)",
        isHighlighted = false
    ),
    PricingTier(
        id = "monthly_partner",
        badge = "LAUNCH OFFER",
        title = "Monthly Growth Partner",
        price = "₹999 / month",
        description = "Ongoing financial forecasting, staffing & inventory modeling, and recurring executive data consulting.",
        ctaLabel = "Select ₹999 Plan",
        prefillValue = "Monthly Growth Partner (₹999 / month)",
        isHighlighted = false
    )
)

@Composable
fun PricingScreen(
    onNavigateBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var selectedPlan by rememberSaveable { mutableStateOf("Free First Sample") }
    var contactName by rememberSaveable { mutableStateOf("") }
    var contactInfo by rememberSaveable { mutableStateOf("") }
    var datasetNotes by rememberSaveable { mutableStateOf("") }
    var submittedSummary by rememberSaveable { mutableStateOf<String?>(null) }

    val onSelectTier: (PricingTier) -> Unit = { tier ->
        selectedPlan = tier.prefillValue
        submittedSummary = null
        scope.launch {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
        onShowMessage("Contact form pre-filled with \"${tier.prefillValue}\"")
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val width = maxWidth
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "LAUNCH PRICING & WELCOME OFFER",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondary
                )
                Text(
                    text = "Start Risk-Free with Vaeloris",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
                Text(
                    text = "Test our AI intelligence on your own data first, or choose a launch consulting plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            // Pricing Cards Grid (4-across on wide, 2x2 on tablet, vertical on phone)
            when {
                width >= 900.dp -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VaelorisPricingTiers.forEach { tier ->
                            PricingTierCard(
                                tier = tier,
                                isSelected = selectedPlan == tier.prefillValue,
                                onSelect = { onSelectTier(tier) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                width >= 600.dp -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PricingTierCard(
                                tier = VaelorisPricingTiers[0],
                                isSelected = selectedPlan == VaelorisPricingTiers[0].prefillValue,
                                onSelect = { onSelectTier(VaelorisPricingTiers[0]) },
                                modifier = Modifier.weight(1f)
                            )
                            PricingTierCard(
                                tier = VaelorisPricingTiers[1],
                                isSelected = selectedPlan == VaelorisPricingTiers[1].prefillValue,
                                onSelect = { onSelectTier(VaelorisPricingTiers[1]) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PricingTierCard(
                                tier = VaelorisPricingTiers[2],
                                isSelected = selectedPlan == VaelorisPricingTiers[2].prefillValue,
                                onSelect = { onSelectTier(VaelorisPricingTiers[2]) },
                                modifier = Modifier.weight(1f)
                            )
                            PricingTierCard(
                                tier = VaelorisPricingTiers[3],
                                isSelected = selectedPlan == VaelorisPricingTiers[3].prefillValue,
                                onSelect = { onSelectTier(VaelorisPricingTiers[3]) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        VaelorisPricingTiers.forEach { tier ->
                            PricingTierCard(
                                tier = tier,
                                isSelected = selectedPlan == tier.prefillValue,
                                onSelect = { onSelectTier(tier) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Risk-Free UPI Trust Badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pricing_trust_badge")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "100% Risk-Free UPI Guarantee",
                        tint = colors.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "100% Risk-Free: Start with your free sample. For paid projects, pay easily via UPI (GPay / PhonePe / Paytm) only after reviewing your preview!",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.onSecondaryContainer
                    )
                }
            }

            // Contact / Sample Request Form
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Request Your Report / Contact Vaeloris",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Tap \"Claim Free Sample\" or any plan above to pre-fill your request.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = selectedPlan,
                        onValueChange = { selectedPlan = it },
                        label = { Text("Selected Offer / Plan") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedBorderColor = colors.secondary,
                            unfocusedBorderColor = colors.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_plan_input")
                    )

                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Your Name / Business") },
                        placeholder = { Text("e.g., Rohan / Vaeloris Client", color = InkMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_name_input")
                    )

                    OutlinedTextField(
                        value = contactInfo,
                        onValueChange = { contactInfo = it },
                        label = { Text("Email or WhatsApp Number") },
                        placeholder = { Text("you@company.com or +91...", color = InkMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_info_input")
                    )

                    OutlinedTextField(
                        value = datasetNotes,
                        onValueChange = { datasetNotes = it },
                        label = { Text("Sample Dataset, Receipts, or Sales Summary") },
                        placeholder = {
                            Text(
                                "Paste sample numbers or describe the report you want within 24 hours…",
                                color = InkMuted
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_notes_input")
                    )

                    Button(
                        onClick = {
                            if (contactName.isBlank() || contactInfo.isBlank()) {
                                onShowMessage("Please enter your name and email/WhatsApp to send the request.")
                                return@Button
                            }
                            val summary = buildString {
                                appendLine("Vaeloris Request — $selectedPlan")
                                appendLine("Name: ${contactName.trim()}")
                                appendLine("Contact: ${contactInfo.trim()}")
                                if (datasetNotes.isNotBlank()) {
                                    appendLine("Details: ${datasetNotes.trim()}")
                                }
                            }.trim()
                            submittedSummary = summary
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Vaeloris Request: $selectedPlan")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Send Vaeloris Request")
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("submit_inquiry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Send Request",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val opened = openExternalWebsite(context)
                            if (!opened) {
                                onShowMessage(context.getString(R.string.msg_browser_unavailable))
                            }
                        },
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.secondaryContainer.copy(alpha = 0.45f),
                            contentColor = colors.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("contact_open_website_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_open_website),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    AnimatedVisibility(visible = submittedSummary != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Request prepared",
                                    tint = colors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Request prepared for $selectedPlan. Choose your preferred messaging or email app to deliver your sample.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PricingTierCard(
    tier: PricingTier,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        tier.isHighlighted -> colors.secondary
        isSelected -> colors.primary
        else -> colors.outline
    }
    val containerColor = if (tier.isHighlighted) {
        colors.secondaryContainer.copy(alpha = 0.32f)
    } else {
        colors.surface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (tier.isHighlighted || isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (tier.isHighlighted) colors.secondary else colors.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (tier.isHighlighted) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = tier.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tier.isHighlighted) colors.onSecondary else colors.onPrimaryContainer
                        )
                    }
                }
            }

            Text(
                text = tier.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )

            if (!tier.isHighlighted) {
                Text(
                    text = tier.price,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = colors.primary
                )
            }

            HorizontalDivider(color = colors.outlineVariant)

            Text(
                text = tier.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            if (tier.isHighlighted) {
                Button(
                    onClick = onSelect,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.secondary,
                        contentColor = colors.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("claim_free_sample_button")
                ) {
                    Text(
                        text = tier.ctaLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onSelect,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colors.primary else colors.outline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSelected) colors.primaryContainer else colors.surfaceVariant,
                        contentColor = colors.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("select_plan_${tier.id}_button")
                ) {
                    Text(
                        text = tier.ctaLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
