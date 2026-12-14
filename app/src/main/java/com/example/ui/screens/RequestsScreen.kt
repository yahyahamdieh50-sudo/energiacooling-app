package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EquipmentCategory
import com.example.data.model.QuotationDraft
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.data.security.ExternalIntents
import com.example.ui.components.AiMatchStatusChip
import com.example.ui.components.GoogleSignInCard
import com.example.ui.components.QuotationStatusBadge
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusVerifiedContainer
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.EnergiaMainUiState
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(
    uiState: EnergiaMainUiState,
    initialShowForm: Boolean,
    onSignedIn: (FirebaseUser) -> Unit,
    onSubmitQuotation: (QuotationDraft, String, String, String, String, String) -> Unit,
    onApproveQuotation: (String) -> Unit
) {
    val context = LocalContext.current
    val isArabic = uiState.isArabic
    var activeTab by remember(initialShowForm) {
        mutableIntStateOf(if (initialShowForm || uiState.quotationDraft.partNumber.isNotBlank()) 1 else 0)
    }

    // Auto-prefill customer details from Firestore profile or encrypted local cache (never ask twice)
    var customerName by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(
            uiState.userProfile?.fullName?.ifBlank { null }
                ?: uiState.currentUser?.displayName
                ?: uiState.localPrefs.cachedName
        )
    }
    var phone by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.phone?.ifBlank { null } ?: uiState.localPrefs.cachedPhone)
    }
    var email by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(
            uiState.userProfile?.email?.ifBlank { null }
                ?: uiState.currentUser?.email
                ?: uiState.localPrefs.cachedEmail
        )
    }
    var company by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.company?.ifBlank { null } ?: uiState.localPrefs.cachedCompany)
    }
    var deliveryLocation by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(
            uiState.userProfile?.deliveryLocation?.ifBlank { null } ?: uiState.localPrefs.cachedDeliveryLocation
        )
    }

    var draft by remember(uiState.quotationDraft) { mutableStateOf(uiState.quotationDraft) }
    var quantityText by remember(uiState.quotationDraft) { mutableStateOf(uiState.quotationDraft.quantity.toString()) }

    LaunchedEffect(uiState.lastSubmittedQuote) {
        if (uiState.lastSubmittedQuote != null) {
            activeTab = 0
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("requests_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("requests_tab_track")
                ) {
                    Text(if (isArabic) "تتبع الطلبات (${uiState.quotations.size})" else "Track (${uiState.quotations.size})")
                }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("requests_tab_new")
                ) {
                    Text(if (isArabic) "طلب عرض سعر جديد" else "Request Quotation")
                }
            }
        }

        if (uiState.currentUser == null) {
            item {
                GoogleSignInCard(
                    title = if (isArabic) "سجّل الدخول لإرسال وتتبع عروض الأسعار" else "Sign in to Submit & Track Quotations",
                    subtitle = if (isArabic) "احفظ تفاصيل شركتك وتابع حالة طلباتك الـ 9 مباشرة." else "Save company contact details once and track all 9 quotation stages in real time.",
                    onSignedIn = onSignedIn
                )
            }
        }

        if (activeTab == 0) {
            // Confirmation banner for newly submitted request
            uiState.lastSubmittedQuote?.let { submitted ->
                item {
                    Surface(
                        color = StatusVerifiedContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusVerifiedGreen.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quote_confirmation_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusVerifiedGreen)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Reference ${submitted.referenceNumber} Confirmed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EnergiaNavy
                                )
                                Text(
                                    text = "Status: ${submitted.parsedStatus.label(isArabic)}. You will be notified as Energia Cooling progresses your request.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EnergiaNavy
                                )
                            }
                        }
                    }
                }
            }

            if (!uiState.quotationsError.isNullOrBlank()) {
                item {
                    Text(uiState.quotationsError, color = StatusErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (uiState.quotations.isEmpty() && uiState.currentUser != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                        border = BorderStroke(1.dp, EnergiaBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(38.dp))
                            Text(
                                text = if (isArabic) "لا توجد طلبات عروض أسعار حالياً" else "No quotation requests yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = EnergiaNavy
                            )
                            Text(
                                text = if (isArabic) "أرسل طلب عرض سعر لقطعة غيار وسنرد عليك بسرعة." else "Submit a part number or nameplate photo and track all 9 stages here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { activeTab = 1 },
                                colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange)
                            ) {
                                Text(if (isArabic) "إنشاء طلب عرض سعر" else "Create Quotation Request")
                            }
                        }
                    }
                }
            } else {
                items(uiState.quotations, key = { it.id.ifBlank { it.referenceNumber } }) { req ->
                    QuotationTrackingCard(
                        request = req,
                        isArabic = isArabic,
                        onApprove = { onApproveQuotation(req.id) },
                        onWhatsApp = {
                            ExternalIntents.openWhatsApp(
                                context = context,
                                productName = req.partName.ifBlank { req.equipmentType },
                                partNumber = req.partNumber,
                                enquiryReference = req.referenceNumber
                            )
                        }
                    )
                }
            }

            // Shopify Orders & Delivery Tracking summary
            if (uiState.orders.isNotEmpty()) {
                item {
                    Text(
                        text = if (isArabic) "طلبات Shopify وتتبع التوصيل" else "Shopify Orders & Delivery Tracking",
                        style = MaterialTheme.typography.titleMedium,
                        color = EnergiaNavy
                    )
                }
                items(uiState.orders, key = { it.orderNumber }) { order ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                        border = BorderStroke(1.dp, EnergiaBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(order.orderNumber, style = PartNumberTextStyle, color = EnergiaNavy)
                                Text("AED ${"%.2f".format(order.totalAed)}", style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
                            }
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${order.fulfillmentStatus} • ${order.trackingNumber ?: ""}", style = MaterialTheme.typography.labelSmall, color = StatusVerifiedGreen)
                            }
                        }
                    }
                }
            }
        } else {
            // NEW QUOTATION REQUEST FORM (Auto-Prefilled)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                    border = BorderStroke(1.dp, EnergiaBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "تفاصيل العميل والتوصيل (تُحفظ تلقائياً)" else "Customer & Delivery Details (Auto-Saved)",
                            style = MaterialTheme.typography.titleSmall,
                            color = EnergiaNavy
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text(if (isArabic) "الاسم الكامل" else "Customer Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quote_customer_name")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(if (isArabic) "رقم الهاتف / واتساب" else "Phone / WhatsApp *") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text(if (isArabic) "البريد الإلكتروني" else "Email *") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = company,
                                onValueChange = { company = it },
                                label = { Text(if (isArabic) "الشركة" else "Company") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = deliveryLocation,
                                onValueChange = { deliveryLocation = it },
                                label = { Text(if (isArabic) "موقع التوصيل" else "Delivery Location") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) "تفاصيل المعدة والقطعة" else "Equipment & Spare Part Details",
                            style = MaterialTheme.typography.titleSmall,
                            color = EnergiaNavy
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(EquipmentCategory.entries, key = { it.id }) { cat ->
                                FilterChip(
                                    selected = draft.equipmentType == cat.titleEn,
                                    onClick = { draft = draft.copy(equipmentType = cat.titleEn) },
                                    label = { Text(cat.shortLabel(isArabic)) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.manufacturer,
                                onValueChange = { draft = draft.copy(manufacturer = it) },
                                label = { Text(if (isArabic) "الشركة المصنعة" else "Manufacturer") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.modelNumber,
                                onValueChange = { draft = draft.copy(modelNumber = it) },
                                label = { Text(if (isArabic) "رقم الموديل" else "Model #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.serialNumber,
                                onValueChange = { draft = draft.copy(serialNumber = it) },
                                label = { Text(if (isArabic) "الرقم التسلسلي" else "Serial #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.errorCode,
                                onValueChange = { draft = draft.copy(errorCode = it) },
                                label = { Text(if (isArabic) "رمز العطل" else "Error Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.partNumber,
                                onValueChange = { draft = draft.copy(partNumber = it) },
                                label = { Text(if (isArabic) "رقم القطعة" else "Part Number") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("quote_part_number_input")
                            )
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { txt ->
                                    val digits = txt.filter { it.isDigit() }
                                    quantityText = digits
                                    draft = draft.copy(quantity = (digits.toIntOrNull() ?: 1).coerceAtLeast(1))
                                },
                                label = { Text(if (isArabic) "الكمية" else "Qty") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (draft.attachmentLabels.isNotEmpty()) {
                            Surface(
                                color = EnergiaBabyBlueContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Attached photos: ${draft.attachmentLabels.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EnergiaNavy,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = draft.customerNotes,
                            onValueChange = { draft = draft.copy(customerNotes = it) },
                            label = { Text(if (isArabic) "ملاحظات إضافية" else "Customer Notes") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onSubmitQuotation(draft, customerName, phone, email, company, deliveryLocation)
                            },
                            enabled = !uiState.isSubmittingQuote && uiState.currentUser != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("submit_quotation_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isSubmittingQuote) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = EnergiaWhite, strokeWidth = 2.dp)
                            } else {
                                Text(if (isArabic) "إرسال طلب عرض السعر" else "Submit Quotation Request")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotationTrackingCard(
    request: QuotationRequest,
    isArabic: Boolean,
    onApprove: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val currentStatus = request.parsedStatus
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quotation_card_${request.referenceNumber}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(request.referenceNumber, style = PartNumberTextStyle, color = EnergiaNavy)
                QuotationStatusBadge(status = currentStatus, isArabic = isArabic)
            }
            Text(
                text = listOfNotNull(
                    request.partNumber.takeIf { it.isNotBlank() },
                    request.partName.takeIf { it.isNotBlank() } ?: request.equipmentType
                ).joinToString(" • "),
                style = MaterialTheme.typography.titleSmall,
                color = EnergiaNavy
            )
            Text(
                text = "Qty ${request.quantity} • ${request.manufacturer.ifBlank { request.equipmentType }} ${request.modelNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AiMatchStatusChip(status = request.parsedAiMatchStatus, isArabic = isArabic)

            // 9-Stage Status Progress Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(QuotationStatus.entries, key = { it.name }) { stage ->
                    val reached = stage.stepIndex <= currentStatus.stepIndex
                    val isCurrent = stage == currentStatus
                    Surface(
                        color = when {
                            isCurrent -> EnergiaOrange
                            reached -> EnergiaBabyBlueContainer
                            else -> EnergiaBorder.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) EnergiaWhite else if (reached) EnergiaBabyBlue else EnergiaNavy.copy(alpha = 0.3f))
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stage.label(isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) EnergiaWhite else EnergiaNavy
                            )
                        }
                    }
                }
            }

            if (request.quotedPriceAed != null) {
                Surface(
                    color = StatusVerifiedContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Quoted Price: AED ${"%.2f".format(request.quotedPriceAed)} (unit)",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusVerifiedGreen,
                            fontWeight = FontWeight.Bold
                        )
                        if (request.quoteDraftNotes.isNotBlank()) {
                            Text(request.quoteDraftNotes, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentStatus == QuotationStatus.AWAITING_CUSTOMER_APPROVAL) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusVerifiedGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isArabic) "اعتماد العرض" else "Approve Quote")
                    }
                }
                OutlinedButton(
                    onClick = onWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = WhatsAppGreen)
                }
            }
        }
    }
}
