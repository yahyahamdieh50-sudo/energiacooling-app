package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.EnergiaAuthHelper
import com.example.data.model.AiMatchStatus
import com.example.data.model.QuotationStatus
import com.example.data.model.SparePart
import com.example.data.model.SupportChatMessage
import com.example.data.security.ExternalIntents
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusInfoBlue
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPossibleAmber
import com.example.ui.theme.StatusPossibleContainer
import com.example.ui.theme.StatusVerifiedContainer
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.WhatsAppGreen
import com.google.firebase.auth.FirebaseUser

@Composable
fun EnergiaTopHeaderBar(
    isArabic: Boolean,
    cartCount: Int,
    unreadNotifications: Int,
    onOpenCart: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Slim midnight navy contact strip matching energiacooling.store
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = EnergiaNavy
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "info@energiacooling.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = EnergiaWhite.copy(alpha = 0.88f)
                )
            }
        }
        // Main crisp white header bar with official Energia Cooling Trading logo & pill Cart button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = EnergiaWhite,
            shadowElevation = 0.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.energia_official_logo),
                        contentDescription = if (isArabic) "شعار إنيرجيا كولينج" else "Energia Cooling Trading Logo",
                        modifier = Modifier
                            .height(40.dp)
                            .width(126.dp),
                        contentScale = ContentScale.Fit
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onOpenSupport,
                            shape = CircleShape,
                            color = EnergiaWhite,
                            border = BorderStroke(1.dp, EnergiaBorder),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("top_support_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifications > 0) {
                                            Badge(containerColor = EnergiaOrange) {
                                                Text(unreadNotifications.coerceAtMost(9).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SupportAgent,
                                        contentDescription = "Customer Support",
                                        tint = EnergiaNavy,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        // Website signature terracotta pill "Cart [0]" button
                        Surface(
                            onClick = onOpenCart,
                            shape = RoundedCornerShape(50),
                            color = EnergiaOrange,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("top_cart_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "السلة" else "Cart",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EnergiaWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(EnergiaWhite),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cartCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EnergiaNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(EnergiaBorder)
                )
            }
        }
    }
}

@Composable
fun TestDataModeBanner(
    notice: String,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StatusPossibleContainer,
        border = BorderStroke(1.dp, StatusPossibleAmber.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Test Data Notice",
                tint = StatusPossibleAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isArabic) {
                    "بيانات تجريبية (TEST DATA): أضف مفاتيح Shopify Storefront في لوحة Secrets للاتصال المباشر."
                } else {
                    notice
                },
                style = MaterialTheme.typography.labelSmall,
                color = EnergiaNavy
            )
        }
    }
}

@Composable
fun SparePartCard(
    part: SparePart,
    isArabic: Boolean,
    isFavourite: Boolean,
    onOpenDetail: () -> Unit,
    onAddToCart: () -> Unit,
    onRequestQuote: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("part_card_${part.partNumber}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                PartThumbnail(
                    part = part,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = EnergiaBabyBlueContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = part.partNumber,
                                style = PartNumberTextStyle,
                                color = EnergiaNavy,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleFavourite,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Toggle Favourite",
                                tint = if (isFavourite) EnergiaOrange else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = part.localizedName(isArabic),
                        style = MaterialTheme.typography.titleSmall,
                        color = EnergiaNavy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${part.manufacturer} • ${part.equipmentCategory.shortLabel(isArabic)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (part.testData) {
                            Surface(
                                color = StatusPossibleContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "TEST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusPossibleAmber,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (part.priceAed != null) {
                            Text(
                                text = "AED ${"%.2f".format(part.priceAed)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EnergiaNavy
                            )
                        } else {
                            Text(
                                text = if (isArabic) "اطلب عرض سعر" else "Request Quotation",
                                style = MaterialTheme.typography.labelLarge,
                                color = EnergiaOrange
                            )
                        }
                        if (!part.confirmedStockStatus.isNullOrBlank()) {
                            Text(
                                text = if (isArabic) "متوفر مؤكد" else "Confirmed Stock",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusVerifiedGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (part.priceAed != null) {
                    Button(
                        onClick = onAddToCart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_cart_${part.partNumber}"),
                        colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "أضف للسلة" else "Add to Cart",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestQuote,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quote_${part.partNumber}"),
                        border = BorderStroke(1.dp, EnergiaBabyBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "عرض سعر" else "Quote",
                            color = EnergiaNavy,
                            maxLines = 1
                        )
                    }
                } else {
                    Button(
                        onClick = onRequestQuote,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quote_${part.partNumber}"),
                        colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = if (isArabic) "طلب عرض سعر" else "Request Quotation")
                    }
                }
            }
        }
    }
}

@Composable
fun PartThumbnail(part: SparePart, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(EnergiaWhite)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            !part.imageUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = part.imageUrl,
                    contentDescription = part.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.matchParentSize()
                )
            }
            part.localImageRes != null -> {
                Image(
                    painter = painterResource(id = part.localImageRes),
                    contentDescription = part.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_part_valve_controller_1797232304314),
                    contentDescription = part.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

@Composable
fun AiMatchStatusChip(status: AiMatchStatus, isArabic: Boolean) {
    val (bg, fg, icon) = when (status) {
        AiMatchStatus.VERIFIED_MATCH -> Triple(StatusVerifiedContainer, StatusVerifiedGreen, Icons.Default.CheckCircle)
        AiMatchStatus.POSSIBLE_MATCH -> Triple(StatusPossibleContainer, StatusPossibleAmber, Icons.Default.Warning)
        AiMatchStatus.ADDITIONAL_INFO_REQUIRED -> Triple(StatusErrorContainer, StatusErrorRed, Icons.Default.Info)
        AiMatchStatus.MANUAL_REQUEST -> Triple(StatusInfoContainer, StatusInfoBlue, Icons.Default.Info)
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = status.label(isArabic),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun QuotationStatusBadge(status: QuotationStatus, isArabic: Boolean) {
    val (bg, fg) = when (status) {
        QuotationStatus.COMPLETED, QuotationStatus.ORDERED -> StatusVerifiedContainer to StatusVerifiedGreen
        QuotationStatus.QUOTATION_PREPARED, QuotationStatus.AWAITING_CUSTOMER_APPROVAL -> StatusPossibleContainer to StatusPossibleAmber
        QuotationStatus.PART_IDENTIFICATION_REQUIRED -> StatusErrorContainer to StatusErrorRed
        else -> StatusInfoContainer to StatusInfoBlue
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status.label(isArabic),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun GoogleSignInCard(
    title: String,
    subtitle: String,
    onSignedIn: (FirebaseUser) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EnergiaBabyBlueContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = EnergiaBabyBlue
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = EnergiaNavy)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusErrorRed
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    EnergiaAuthHelper.signInWithGoogle(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = { user ->
                            isLoading = false
                            onSignedIn(user)
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("google_sign_in_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = EnergiaWhite,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign in with Google")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCustomerSupportSheet(
    messages: List<SupportChatMessage>,
    isTyping: Boolean,
    isArabic: Boolean,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EnergiaWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isArabic) "خدمة عملاء إنيرجيا الذكية" else "Energia Cooling AI Support",
                        style = MaterialTheme.typography.titleLarge,
                        color = EnergiaNavy
                    )
                    Text(
                        text = if (isArabic) "استفسارات عامة وحالة عروض الأسعار • تحويل فوري لمهندس" else "General & quote enquiries • Live specialist transfer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val align = if (msg.fromUser) Alignment.End else Alignment.Start
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = align
                    ) {
                        Surface(
                            color = if (msg.fromUser) EnergiaNavy else EnergiaBabyBlueContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.fromUser) EnergiaWhite else EnergiaNavy,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        if (msg.requiresHumanTransfer) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = StatusPossibleContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StatusPossibleAmber.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = msg.transferReason ?: "Human specialist confirmation recommended.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EnergiaNavy
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            ExternalIntents.openWhatsApp(
                                                context = context,
                                                customNote = msg.transferReason ?: msg.text
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Text(if (isArabic) "تحويل إلى مهندس عبر واتساب" else "Transfer to Specialist on WhatsApp")
                                    }
                                }
                            }
                        }
                    }
                }
                if (isTyping) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Energia Cooling AI is checking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(if (isArabic) "اسأل عن قطعة أو حالة طلب..." else "Ask about a part, quote status, or delivery...")
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(input)
                            input = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EnergiaOrange)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Support Message",
                        tint = EnergiaWhite
                    )
                }
            }
        }
    }
}
