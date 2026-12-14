package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.OwnerWorkflowItem
import com.example.data.model.OwnerWorkflowKind
import com.example.data.model.OwnerWorkflowState
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.ui.components.AiMatchStatusChip
import com.example.ui.components.QuotationStatusBadge
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusPossibleAmber
import com.example.ui.theme.StatusPossibleContainer
import com.example.ui.theme.StatusVerifiedContainer
import com.example.ui.theme.StatusVerifiedGreen
import com.example.viewmodel.OwnerDashboardUiState

/**
 * Private Role-Gated Owner Dashboard for Energia Cooling.
 * Strictly hidden from public customer navigation and protected by verified owner role + Firestore rules.
 */
@Composable
fun OwnerDashboardScreen(
    uiState: OwnerDashboardUiState,
    onBack: () -> Unit,
    onUpdateEnquiry: (QuotationRequest, QuotationStatus, Boolean, Double?, String) -> Unit,
    onCreateWorkflowItem: (OwnerWorkflowKind, String, String, String) -> Unit,
    onResolveWorkflowItem: (OwnerWorkflowItem, OwnerWorkflowState) -> Unit,
    onDismissBanner: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRequest by remember { mutableStateOf<QuotationRequest?>(null) }
    var showNewWorkflowDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_dashboard_screen")
    ) {
        // Secure Owner Top Bar
        Surface(color = EnergiaNavy, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("owner_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Owner Dashboard", tint = EnergiaWhite)
                }
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = EnergiaOrange, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Owner Dashboard", style = MaterialTheme.typography.titleMedium, color = EnergiaWhite, fontWeight = FontWeight.Bold)
                    Text("Role-Verified Operations • Energia Cooling", style = MaterialTheme.typography.labelSmall, color = EnergiaBabyBlueContainer)
                }
            }
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EnergiaOrange)
            }
            return
        }

        if (!uiState.isAuthorizedOwner) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusErrorContainer),
                    border = BorderStroke(1.dp, StatusErrorRed)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = StatusErrorRed, modifier = Modifier.size(40.dp))
                        Text("Restricted Owner Portal", style = MaterialTheme.typography.titleLarge, color = EnergiaNavy)
                        Text(
                            text = uiState.errorMessage ?: "Verified owner credentials are required to access this section.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EnergiaNavy
                        )
                        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy)) {
                            Text("Return to App")
                        }
                    }
                }
            }
            return
        }

        // Action / Error feedback banner
        if (!uiState.actionBanner.isNullOrBlank() || !uiState.errorMessage.isNullOrBlank()) {
            val isErr = !uiState.errorMessage.isNullOrBlank()
            Surface(
                color = if (isErr) StatusErrorContainer else StatusVerifiedContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = uiState.errorMessage ?: uiState.actionBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) StatusErrorRed else EnergiaNavy,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissBanner) { Text("OK") }
                }
            }
        }

        // 4-Tab Owner Command Bar
        TabRow(selectedTabIndex = selectedTab, containerColor = EnergiaWhite) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Analytics", maxLines = 1) },
                modifier = Modifier.testTag("owner_tab_analytics")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Enquiries (${uiState.enquiries.size})", maxLines = 1) },
                modifier = Modifier.testTag("owner_tab_enquiries")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Workflows (${uiState.analytics.openWorkflowAlerts})", maxLines = 1) },
                modifier = Modifier.testTag("owner_tab_workflows")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Audit Log", maxLines = 1) },
                modifier = Modifier.testTag("owner_tab_audit")
            )
        }

        when (selectedTab) {
            0 -> OwnerAnalyticsTab(uiState = uiState, onSelectEnquiry = { editingRequest = it })
            1 -> OwnerEnquiriesTab(uiState = uiState, onSelectEnquiry = { editingRequest = it })
            2 -> OwnerWorkflowsTab(
                workflows = uiState.workflows,
                onAddWorkflow = { showNewWorkflowDialog = true },
                onResolve = onResolveWorkflowItem
            )
            3 -> OwnerAuditLogTab(logs = uiState.auditLogs)
        }
    }

    // Review Enquiry, Approve AI Part Match, Prepare Quote Draft & Update 9-Stage Status Sheet
    val targetReq = editingRequest
    if (targetReq != null) {
        OwnerEnquiryReviewSheet(
            request = targetReq,
            isSaving = uiState.isSaving,
            onSave = { status, approveAi, priceAed, notes ->
                onUpdateEnquiry(targetReq, status, approveAi, priceAed, notes)
                editingRequest = null
            },
            onDismiss = { editingRequest = null }
        )
    }

    if (showNewWorkflowDialog) {
        CreateOwnerWorkflowDialog(
            onCreate = { kind, title, detail, partNum ->
                onCreateWorkflowItem(kind, title, detail, partNum)
                showNewWorkflowDialog = false
            },
            onDismiss = { showNewWorkflowDialog = false }
        )
    }
}

@Composable
private fun OwnerAnalyticsTab(
    uiState: OwnerDashboardUiState,
    onSelectEnquiry: (QuotationRequest) -> Unit
) {
    val stats = uiState.analytics
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Analytics, contentDescription = null, tint = EnergiaBabyBlue)
                Spacer(Modifier.width(8.dp))
                Text("Sales & Enquiry Analytics", style = MaterialTheme.typography.titleMedium, color = EnergiaNavy, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Total Enquiries",
                    value = "${stats.totalEnquiries}",
                    accentColor = EnergiaNavy,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Pending AI Matches",
                    value = "${stats.pendingAiMatches}",
                    accentColor = EnergiaOrange,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Quoted Pipeline",
                    value = "AED ${"%.0f".format(stats.quotedPipelineAed)}",
                    accentColor = StatusVerifiedGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Ordered / Done",
                    value = "${stats.orderedOrCompletedCount}",
                    accentColor = EnergiaBabyBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Equipment Category Demand Breakdown
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enquiries by Equipment Category", style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
                    if (stats.enquiriesByCategory.isEmpty()) {
                        Text("No enquiry metrics recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val maxCount = stats.enquiriesByCategory.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                        stats.enquiriesByCategory.entries.sortedByDescending { it.value }.forEach { (cat, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                                    Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / maxCount.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = EnergiaBabyBlue,
                                    trackColor = EnergiaBabyBlueContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pending AI Match Approvals quick queue
        if (uiState.pendingAiMatchEnquiries.isNotEmpty()) {
            item {
                Text("Pending AI Part Matches Requiring Approval", style = MaterialTheme.typography.titleSmall, color = EnergiaOrange)
            }
            items(uiState.pendingAiMatchEnquiries.take(4), key = { "ai_${it.id}" }) { req ->
                OwnerEnquiryRowCard(request = req, onClick = { onSelectEnquiry(req) })
            }
        }

        // Shopify Orders Overview
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Shopify Orders Snapshot", style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
                    uiState.orders.forEach { order ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${order.orderNumber} (${order.dateLabel})", style = MaterialTheme.typography.bodySmall)
                            Text("AED ${"%.2f".format(order.totalAed)}", style = MaterialTheme.typography.labelLarge, color = EnergiaNavy)
                        }
                        Text(order.fulfillmentStatus, style = MaterialTheme.typography.labelSmall, color = StatusVerifiedGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accentColor)
        }
    }
}

@Composable
private fun OwnerEnquiriesTab(
    uiState: OwnerDashboardUiState,
    onSelectEnquiry: (QuotationRequest) -> Unit
) {
    var onlyPendingAi by remember { mutableStateOf(false) }
    val displayed = if (onlyPendingAi) uiState.pendingAiMatchEnquiries else uiState.enquiries

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyPendingAi,
                    onClick = { onlyPendingAi = false },
                    label = { Text("All Enquiries (${uiState.enquiries.size})") }
                )
                FilterChip(
                    selected = onlyPendingAi,
                    onClick = { onlyPendingAi = true },
                    label = { Text("Pending AI Matches (${uiState.pendingAiMatchEnquiries.size})") }
                )
            }
        }
        if (displayed.isEmpty()) {
            item {
                Text(
                    text = if (onlyPendingAi) "All AI part matches have been reviewed." else "No customer enquiries submitted yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(displayed, key = { it.id.ifBlank { it.referenceNumber } }) { req ->
                OwnerEnquiryRowCard(request = req, onClick = { onSelectEnquiry(req) })
            }
        }
    }
}

@Composable
private fun OwnerEnquiryRowCard(request: QuotationRequest, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("owner_enquiry_${request.referenceNumber}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, if (!request.aiMatchApproved) EnergiaOrange.copy(alpha = 0.6f) else EnergiaBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(request.referenceNumber, style = PartNumberTextStyle, color = EnergiaNavy)
                QuotationStatusBadge(status = request.parsedStatus, isArabic = false)
            }
            Text(
                text = "${request.customerName} (${request.company.ifBlank { request.email }})",
                style = MaterialTheme.typography.titleSmall,
                color = EnergiaNavy
            )
            Text(
                text = "Part: ${request.partNumber.ifBlank { "Needs ID" }} • ${request.equipmentType} • Qty ${request.quantity}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AiMatchStatusChip(status = request.parsedAiMatchStatus, isArabic = false)
                if (request.attachmentLabels.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Photo, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${request.attachmentLabels.size} photo(s)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OwnerEnquiryReviewSheet(
    request: QuotationRequest,
    isSaving: Boolean,
    onSave: (QuotationStatus, Boolean, Double?, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStatus by remember(request) { mutableStateOf(request.parsedStatus) }
    var approveAi by remember(request) { mutableStateOf(request.aiMatchApproved) }
    var priceText by remember(request) { mutableStateOf(request.quotedPriceAed?.toString().orEmpty()) }
    var draftNotes by remember(request) { mutableStateOf(request.quoteDraftNotes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EnergiaWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Review ${request.referenceNumber}", style = MaterialTheme.typography.titleLarge, color = EnergiaNavy)
            Text("${request.customerName} • ${request.phoneNumber} • ${request.deliveryLocation}", style = MaterialTheme.typography.bodySmall)
            Text("Equipment: ${request.equipmentType} | ${request.manufacturer} ${request.modelNumber} | SN: ${request.serialNumber}", style = MaterialTheme.typography.bodySmall)
            if (request.attachmentLabels.isNotEmpty()) {
                Surface(color = EnergiaBabyBlueContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Uploaded Photos: ${request.attachmentLabels.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            if (request.aiExtractedSummary.isNotBlank()) {
                Text("AI Summary / OCR: ${request.aiExtractedSummary}", style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = EnergiaOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve AI Part Match (Verified)", style = MaterialTheme.typography.titleSmall)
                }
                Switch(checked = approveAi, onCheckedChange = { approveAi = it })
            }

            Text("Update Request Status (9 Stages)", style = MaterialTheme.typography.labelLarge, color = EnergiaNavy)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(QuotationStatus.entries, key = { it.name }) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(status.labelEn) }
                    )
                }
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = { txt -> priceText = txt.filter { it.isDigit() || it == '.' } },
                label = { Text("Quotation Draft Unit Price (AED)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draftNotes,
                onValueChange = { draftNotes = it },
                label = { Text("Quotation Notes / Lead Time / Warehouse") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(selectedStatus, approveAi, priceText.toDoubleOrNull(), draftNotes)
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("owner_save_review_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Decision, Notify Customer & Log Audit")
            }
        }
    }
}

@Composable
private fun OwnerWorkflowsTab(
    workflows: List<OwnerWorkflowItem>,
    onAddWorkflow: () -> Unit,
    onResolve: (OwnerWorkflowItem, OwnerWorkflowState) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAddWorkflow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("owner_add_workflow_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Log Missing Product Info / Promo Approval / Alert")
            }
        }
        if (workflows.isEmpty()) {
            item {
                Text(
                    text = "No open failed workflows, missing product specs, or pending marketing approvals.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(workflows, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                    border = BorderStroke(1.dp, EnergiaBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.parsedKind.labelEn, style = MaterialTheme.typography.labelMedium, color = EnergiaOrange, fontWeight = FontWeight.Bold)
                            Text(item.parsedState.name, style = MaterialTheme.typography.labelSmall, color = EnergiaBabyBlue)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.relatedPartNumber.isNotBlank()) {
                            Text("Part #: ${item.relatedPartNumber}", style = PartNumberTextStyle, color = EnergiaBabyBlue)
                        }
                        if (item.parsedState == OwnerWorkflowState.OPEN) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val next = if (item.parsedKind == OwnerWorkflowKind.NOTIFICATION_APPROVAL) {
                                            OwnerWorkflowState.APPROVED
                                        } else OwnerWorkflowState.RESOLVED
                                        onResolve(item, next)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusVerifiedGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (item.parsedKind == OwnerWorkflowKind.NOTIFICATION_APPROVAL) "Approve" else "Resolve")
                                }
                                OutlinedButton(
                                    onClick = { onResolve(item, OwnerWorkflowState.DISMISSED) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerAuditLogTab(logs: List<AdminAuditLog>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = EnergiaBabyBlue)
                Spacer(Modifier.width(8.dp))
                Text("Immutable Admin Audit Trail", style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
            }
        }
        if (logs.isEmpty()) {
            item {
                Text("All owner approvals, quote drafts, and status changes are recorded here permanently.", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            items(logs, key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EnergiaWhite,
                    border = BorderStroke(1.dp, EnergiaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(log.action, style = PartNumberTextStyle, color = EnergiaOrange)
                        Text(log.summary, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                        Text("Actor: ${log.actorEmail} • Target: ${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateOwnerWorkflowDialog(
    onCreate: (OwnerWorkflowKind, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember { mutableStateOf(OwnerWorkflowKind.NOTIFICATION_APPROVAL) }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var partNum by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Owner Queue Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OwnerWorkflowKind.entries) { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.labelEn) }
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Details *") }, minLines = 2)
                OutlinedTextField(value = partNum, onValueChange = { partNum = it }, label = { Text("Related Part # (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(kind, title, detail, partNum) },
                enabled = title.isNotBlank() && detail.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
