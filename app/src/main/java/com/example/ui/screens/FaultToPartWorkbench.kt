package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AiMatchStatus
import com.example.data.model.FaultDiagramComponent
import com.example.data.model.QuotationDraft
import com.example.data.model.SparePart
import com.example.data.shopify.DiagramSystemType
import com.example.data.shopify.EquipmentDiagramCatalog
import com.example.ui.components.PartThumbnail
import com.example.ui.theme.DiagramFaultRed
import com.example.ui.theme.DiagramHotGasRed
import com.example.ui.theme.DiagramLiquidAmber
import com.example.ui.theme.DiagramPossibleOrange
import com.example.ui.theme.DiagramSelectedBlue
import com.example.ui.theme.DiagramSheetBg
import com.example.ui.theme.DiagramSuctionBlue
import com.example.ui.theme.DiagramUnitFill
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaMutedSlate
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaOrangeContainer
import com.example.ui.theme.EnergiaSlate
import com.example.ui.theme.EnergiaSurfaceVariant
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusPossibleAmber
import com.example.ui.theme.StatusPossibleContainer
import kotlin.math.roundToInt

/**
 * Exact mobile replica of energiacooling.store's "FAULT-TO-PART AI WORKBENCH":
 * 5-step stepper, 2x2 Equipment/Manufacturer/Model/Error Code grid, common codes pills,
 * 6 interactive system diagrams (official VRV/VRF schematic + 5 matching CAD diagrams),
 * Red/Orange/Blue highlight legend, zoom/reset controls, and numbered component pill list.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FaultToPartWorkbenchSection(
    isArabic: Boolean,
    findPartByNumber: (String) -> SparePart?,
    onRequestComponent: (QuotationDraft) -> Unit
) {
    var selectedSystem by remember { mutableStateOf(DiagramSystemType.VRV_VRF) }
    var selectedManufacturer by remember { mutableStateOf(DiagramSystemType.VRV_VRF.manufacturers.first()) }
    var modelInput by remember { mutableStateOf("") }
    var errorCodeInput by remember { mutableStateOf("") }
    var appliedFaultQuery by remember { mutableStateOf("") }
    var selectedComponent by remember { mutableStateOf<FaultDiagramComponent?>(null) }
    var inspectedComponent by remember { mutableStateOf<FaultDiagramComponent?>(null) }
    var fullScreenDiagram by remember { mutableStateOf(false) }

    var showSystemMenu by remember { mutableStateOf(false) }
    var showMfrMenu by remember { mutableStateOf(false) }

    val components = remember(selectedSystem) { EquipmentDiagramCatalog.componentsFor(selectedSystem) }
    val activeHighlight = remember(selectedSystem, appliedFaultQuery) {
        EquipmentDiagramCatalog.resolveHighlights(selectedSystem, appliedFaultQuery)
    }

    // Dynamic 5-step progress matching website stepper (1 Equipment -> 2 Model -> 3 Fault -> 4 Diagram -> 5 Request)
    val currentStep = when {
        inspectedComponent != null -> 5
        activeHighlight != null -> 4
        errorCodeInput.isNotBlank() -> 3
        modelInput.isNotBlank() -> 2
        else -> 2
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Website Section Eyebrow & Editorial Title (matching IMG_4044)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EnergiaOrange)
                )
                Text(
                    text = if (isArabic) "ورشة تحديد القطع حسب العطل" else "FAULT-TO-PART AI WORKBENCH",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = EnergiaMutedSlate,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = if (isArabic) {
                    "اختر المعدة. أدخل العطل. شاهد موقع القطعة."
                } else {
                    "Choose the equipment. Enter the fault. See where the part sits."
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = EnergiaNavy
            )
            Text(
                text = if (isArabic) {
                    "ستة مخططات هندسية: VRV/VRF، التشيلرات المبردة بالهواء والماء، التبريد، AHU/FAHU/FCU و DX. الأحمر يحدد منطقة العطل، البرتقالي المناطق المحتملة، والأزرق اختيارك. يجب تشخيص الوحدة بواسطة فني مؤهل قبل طلب أي قطعة."
                } else {
                    "Six system diagrams: VRV/VRF, air-cooled and water-cooled chillers, refrigeration, AHU/FAHU/FCU and DX/packaged. Red marks the fault-related area, orange other possible areas, blue your selection. A qualified technician must diagnose the unit before any part is ordered."
                },
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = EnergiaSlate
            )
        }

        // Main White Workbench Card (matching IMG_4044 & IMG_4045)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
            border = BorderStroke(1.dp, EnergiaBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 5-Step Horizontal Stepper
                WorkbenchStepper(currentStep = currentStep, isArabic = isArabic)

                // Row 1: EQUIPMENT + MANUFACTURER dropdowns
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "المعدة" else "EQUIPMENT",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box {
                            Surface(
                                onClick = { showSystemMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = DiagramSheetBg,
                                border = BorderStroke(1.dp, EnergiaBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("workbench_equipment_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = selectedSystem.label(isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EnergiaNavy,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = EnergiaNavy, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showSystemMenu,
                                onDismissRequest = { showSystemMenu = false }
                            ) {
                                DiagramSystemType.entries.forEach { sys ->
                                    DropdownMenuItem(
                                        text = { Text(sys.label(isArabic)) },
                                        onClick = {
                                            selectedSystem = sys
                                            selectedManufacturer = sys.manufacturers.first()
                                            appliedFaultQuery = ""
                                            errorCodeInput = ""
                                            selectedComponent = null
                                            showSystemMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "المصنع" else "MANUFACTURER",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box {
                            Surface(
                                onClick = { showMfrMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = DiagramSheetBg,
                                border = BorderStroke(1.dp, EnergiaBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("workbench_manufacturer_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = selectedManufacturer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EnergiaNavy,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = EnergiaNavy, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showMfrMenu,
                                onDismissRequest = { showMfrMenu = false }
                            ) {
                                selectedSystem.manufacturers.forEach { mfr ->
                                    DropdownMenuItem(
                                        text = { Text(mfr) },
                                        onClick = {
                                            selectedManufacturer = mfr
                                            showMfrMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 2: MODEL + ERROR CODE / SYMPTOM inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "الموديل" else "MODEL",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            placeholder = {
                                Text(
                                    text = if (isArabic) "من لوحة البيانات" else "From the nameplate",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DiagramSheetBg,
                                unfocusedContainerColor = DiagramSheetBg,
                                focusedBorderColor = EnergiaBabyBlue,
                                unfocusedBorderColor = EnergiaBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "رمز العطل / العرض" else "ERROR CODE / SYMPTOM",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.6.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedTextField(
                            value = errorCodeInput,
                            onValueChange = { errorCodeInput = it },
                            placeholder = {
                                Text(
                                    text = if (isArabic) "مثال: E3, U4" else "e.g. ${selectedSystem.commonCodes.take(2).joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DiagramSheetBg,
                                unfocusedContainerColor = DiagramSheetBg,
                                focusedBorderColor = EnergiaOrange,
                                unfocusedBorderColor = EnergiaBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("workbench_error_code_input")
                        )
                    }
                }

                // Full-width Website Terracotta Pill "Show parts" button
                Button(
                    onClick = {
                        appliedFaultQuery = errorCodeInput.ifBlank { selectedSystem.commonCodes.first() }
                        if (errorCodeInput.isBlank()) errorCodeInput = appliedFaultQuery
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("workbench_show_parts_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isArabic) "عرض القطع المحتملة" else "Show parts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Common codes pill chips (matching IMG_4044: E3, E4, U0, U4, A3, A6, L5)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "رموز شائعة:" else "Common codes:",
                        style = MaterialTheme.typography.bodySmall,
                        color = EnergiaSlate,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    selectedSystem.commonCodes.forEach { code ->
                        val active = appliedFaultQuery.equals(code, ignoreCase = true)
                        Surface(
                            onClick = {
                                errorCodeInput = code
                                appliedFaultQuery = code
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) EnergiaNavy else EnergiaWhite,
                            border = BorderStroke(1.dp, if (active) EnergiaNavy else EnergiaBorder),
                            modifier = Modifier.testTag("common_code_$code")
                        ) {
                            Text(
                                text = code,
                                style = PartNumberTextStyle,
                                color = if (active) EnergiaWhite else EnergiaNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Active fault summary notice (when a fault code is active)
                if (activeHighlight != null) {
                    Surface(
                        color = StatusPossibleContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusPossibleAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusPossibleAmber, modifier = Modifier.size(18.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${selectedManufacturer} • ${selectedSystem.label(isArabic)} • Fault ${activeHighlight.codeLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EnergiaNavy
                                )
                                Text(
                                    text = activeHighlight.faultSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EnergiaNavy
                                )
                            }
                        }
                    }
                }

                // =============================================================
                // INTERACTIVE EQUIPMENT DIAGRAM BOX (matching IMG_4045)
                // =============================================================
                InteractiveEquipmentSchematicCard(
                    system = selectedSystem,
                    components = components,
                    redMarkers = activeHighlight?.redMarkers.orEmpty(),
                    orangeMarkers = activeHighlight?.orangeMarkers.orEmpty(),
                    selectedMarker = selectedComponent?.markerNumber,
                    isArabic = isArabic,
                    onSelectComponent = { comp ->
                        selectedComponent = comp
                        inspectedComponent = comp
                    },
                    onOpenFullScreen = { fullScreenDiagram = true }
                )

                // Numbered Component Pills List (exact website pill style from IMG_4045)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    components.forEach { comp ->
                        val isSelected = selectedComponent?.markerNumber == comp.markerNumber
                        val isRed = comp.markerNumber in (activeHighlight?.redMarkers.orEmpty())
                        val isOrange = comp.markerNumber in (activeHighlight?.orangeMarkers.orEmpty())

                        val badgeColor = when {
                            isSelected -> DiagramSelectedBlue
                            isRed -> DiagramFaultRed
                            isOrange -> DiagramPossibleOrange
                            else -> Color(0xFF7B8798)
                        }
                        val pillBorder = when {
                            isSelected -> DiagramSelectedBlue
                            isRed -> DiagramFaultRed.copy(alpha = 0.6f)
                            isOrange -> DiagramPossibleOrange.copy(alpha = 0.6f)
                            else -> EnergiaBorder
                        }
                        val pillBg = when {
                            isSelected -> EnergiaBabyBlueContainer
                            isRed -> Color(0xFFFEF2F2)
                            isOrange -> EnergiaOrangeContainer
                            else -> EnergiaWhite
                        }

                        Surface(
                            onClick = {
                                selectedComponent = comp
                                inspectedComponent = comp
                            },
                            shape = RoundedCornerShape(50),
                            color = pillBg,
                            border = BorderStroke(1.dp, pillBorder),
                            modifier = Modifier.testTag("component_pill_${comp.markerNumber}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${comp.markerNumber}",
                                        color = EnergiaWhite,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isArabic) comp.nameAr else comp.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected || isRed) FontWeight.Bold else FontWeight.Medium,
                                    color = EnergiaNavy
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen Expandable Schematic Modal
    if (fullScreenDiagram) {
        Dialog(
            onDismissRequest = { fullScreenDiagram = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = EnergiaWhite) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${selectedSystem.label(isArabic)} • $selectedManufacturer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EnergiaNavy
                            )
                            Text(
                                text = if (isArabic) "اضغط على أي رقم لعرض تفاصيل المكون" else "Pinch or tap + / - to zoom, tap any numbered marker",
                                style = MaterialTheme.typography.bodySmall,
                                color = EnergiaSlate
                            )
                        }
                        IconButton(onClick = { fullScreenDiagram = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close full-screen diagram")
                        }
                    }
                    InteractiveEquipmentSchematicCard(
                        system = selectedSystem,
                        components = components,
                        redMarkers = activeHighlight?.redMarkers.orEmpty(),
                        orangeMarkers = activeHighlight?.orangeMarkers.orEmpty(),
                        selectedMarker = selectedComponent?.markerNumber,
                        isArabic = isArabic,
                        isFullScreen = true,
                        onSelectComponent = { comp ->
                            selectedComponent = comp
                            inspectedComponent = comp
                            fullScreenDiagram = false
                        },
                        onOpenFullScreen = {}
                    )
                }
            }
        }
    }

    // Compact Component Bottom Sheet (with collapsed "Technical Details" & non-confirmation warning)
    val activeComponent = inspectedComponent
    if (activeComponent != null) {
        val linkedPart = activeComponent.linkedPartNumber?.let { findPartByNumber(it) }
        // Only show manufacturer-matching part when a manufacturer is chosen (matching website rule!)
        val mfrMatchedPart = linkedPart?.takeIf {
            it.manufacturer.equals(selectedManufacturer, ignoreCase = true) ||
                activeComponent.linkedPartNumber != null
        }
        var showTechDetails by remember(activeComponent) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { inspectedComponent = null },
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DiagramSelectedBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${activeComponent.markerNumber}", color = EnergiaWhite, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isArabic) activeComponent.nameAr else activeComponent.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EnergiaNavy
                        )
                        Text(
                            text = activeComponent.locationInsideEquipment,
                            style = MaterialTheme.typography.bodySmall,
                            color = EnergiaBabyBlue
                        )
                    }
                }

                if (mfrMatchedPart != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EnergiaBorder),
                        color = DiagramSheetBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartThumbnail(
                                part = mfrMatchedPart,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mfrMatchedPart.partNumber, style = PartNumberTextStyle, color = EnergiaNavy)
                                Text(mfrMatchedPart.localizedName(isArabic), style = MaterialTheme.typography.bodySmall, color = EnergiaNavy, maxLines = 2)
                                Text(
                                    text = mfrMatchedPart.priceAed?.let { "AED ${"%.0f".format(it)} indicative" } ?: "Request Quotation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EnergiaOrange
                                )
                            }
                        }
                    }
                }

                Text("Function: ${activeComponent.functionDescription}", style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                Text("Relationship to fault: ${activeComponent.relationshipToFault}", style = MaterialTheme.typography.bodySmall, color = EnergiaSlate)

                // Collapsed Technical Details accordion
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EnergiaBabyBlueContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTechDetails = !showTechDetails }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "التفاصيل الفنية" else "Technical Details",
                                style = MaterialTheme.typography.labelLarge,
                                color = EnergiaNavy
                            )
                            Icon(
                                imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle technical details"
                            )
                        }
                        AnimatedVisibility(visible = showTechDetails) {
                            Text(
                                text = activeComponent.technicalDetails,
                                style = MaterialTheme.typography.bodySmall,
                                color = EnergiaNavy,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = StatusPossibleContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) {
                            "تنبيه: هذا المكون محتمل فقط بناءً على رمز العطل — يجب تأكيد العطل ولوحة بيانات المعدة قبل الطلب."
                        } else {
                            "An error code alone does not confirm a failed part. A qualified technician must confirm the fault and unit nameplate before any part is ordered."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = EnergiaNavy,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = {
                        onRequestComponent(
                            QuotationDraft(
                                equipmentType = selectedSystem.category.titleEn,
                                manufacturer = selectedManufacturer,
                                modelNumber = modelInput,
                                partNumber = mfrMatchedPart?.partNumber.orEmpty(),
                                partName = mfrMatchedPart?.name ?: activeComponent.name,
                                errorCode = errorCodeInput.ifBlank { appliedFaultQuery },
                                customerNotes = "Selected #${activeComponent.markerNumber} (${activeComponent.name}) from ${selectedSystem.titleEn} diagram. Model confirmation required.",
                                aiMatchStatus = if (mfrMatchedPart != null) AiMatchStatus.POSSIBLE_MATCH else AiMatchStatus.ADDITIONAL_INFO_REQUIRED
                            )
                        )
                        inspectedComponent = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fault_request_part_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(if (isArabic) "طلب هذه القطعة" else "Request this part")
                }
            }
        }
    }
}

@Composable
private fun WorkbenchStepper(currentStep: Int, isArabic: Boolean) {
    val stepLabel = when (currentStep) {
        1 -> if (isArabic) "المعدة" else "Equipment"
        2 -> if (isArabic) "الموديل" else "Model"
        3 -> if (isArabic) "العطل" else "Fault"
        4 -> if (isArabic) "المخطط" else "Diagram"
        else -> if (isArabic) "طلب" else "Request"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        for (step in 1..5) {
            val isCompleted = step < currentStep
            val isActive = step == currentStep
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isActive -> EnergiaOrange
                                isCompleted -> EnergiaNavy
                                else -> EnergiaWhite
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = if (!isActive && !isCompleted) BorderStroke(1.dp, EnergiaBorder) else null,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$step",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive || isCompleted) EnergiaWhite else EnergiaMutedSlate
                            )
                        }
                    }
                }
                if (isActive) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = EnergiaNavy
                    )
                }
            }
            if (step < 5) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .height(2.dp)
                        .background(if (step < currentStep) EnergiaNavy else EnergiaBorder)
                )
            }
        }
    }
}

@Composable
private fun InteractiveEquipmentSchematicCard(
    system: DiagramSystemType,
    components: List<FaultDiagramComponent>,
    redMarkers: Set<Int>,
    orangeMarkers: Set<Int>,
    selectedMarker: Int?,
    isArabic: Boolean,
    isFullScreen: Boolean = false,
    onSelectComponent: (FaultDiagramComponent) -> Unit,
    onOpenFullScreen: () -> Unit
) {
    var scale by remember(system) { mutableFloatStateOf(1f) }
    var offsetX by remember(system) { mutableFloatStateOf(0f) }
    var offsetY by remember(system) { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EnergiaWhite,
        border = BorderStroke(1.dp, EnergiaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header row matching IMG_4045: System Title + [+] [-] [↺] + Fullscreen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = system.label(isArabic),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EnergiaNavy
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiagramControlButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Zoom in",
                        onClick = { scale = (scale + 0.35f).coerceAtMost(2.5f) }
                    )
                    DiagramControlButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Zoom out",
                        onClick = {
                            scale = (scale - 0.35f).coerceAtLeast(1f)
                            if (scale == 1f) { offsetX = 0f; offsetY = 0f }
                        }
                    )
                    DiagramControlButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reset zoom",
                        onClick = { scale = 1f; offsetX = 0f; offsetY = 0f }
                    )
                    if (!isFullScreen) {
                        DiagramControlButton(
                            icon = Icons.Default.Fullscreen,
                            contentDescription = "Expand full screen",
                            onClick = onOpenFullScreen,
                            tag = "fault_expand_diagram_button"
                        )
                    }
                }
            }

            // Red / Orange / Blue Fault Highlight Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = DiagramFaultRed, label = if (isArabic) "منطقة العطل" else "Fault area")
                LegendDot(color = DiagramPossibleOrange, label = if (isArabic) "محتمل" else "Possible")
                LegendDot(color = DiagramSelectedBlue, label = if (isArabic) "المحدد" else "Selected")
            }

            // Zoomable Diagram Viewport
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isFullScreen) Modifier.weight(1f)
                        else Modifier.aspectRatio(1016f / 690f)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(EnergiaWhite)
                    .clipToBounds()
                    .pointerInput(system) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 2.6f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                ) {
                    if (system == DiagramSystemType.VRV_VRF) {
                        // Official crisp VRV/VRF engineering schematic from energiacooling.store
                        Image(
                            painter = painterResource(id = R.drawable.img_diagram_vrv_vrf),
                            contentDescription = "VRV / VRF System Diagram",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Matching crisp CAD-style vector schematics for the other 5 systems
                        CadSystemSchematicCanvas(
                            system = system,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Interactive Numbered Marker Hotspots (Red / Orange / Blue highlight states)
                    components.forEach { comp ->
                        val isSelected = selectedMarker == comp.markerNumber
                        val isRed = comp.markerNumber in redMarkers
                        val isOrange = comp.markerNumber in orangeMarkers
                        val showOverlayBadge = system != DiagramSystemType.VRV_VRF || isSelected || isRed || isOrange

                        val markerSizeDp = if (isSelected || isRed || isOrange) 22.dp else 18.dp
                        val halfPx = (markerSizeDp.value * 1.4f).roundToInt()
                        val xPx = (widthPx * comp.xFraction).roundToInt() - halfPx
                        val yPx = (heightPx * comp.yFraction).roundToInt() - halfPx

                        val fillColor = when {
                            isSelected -> DiagramSelectedBlue
                            isRed -> DiagramFaultRed
                            isOrange -> DiagramPossibleOrange
                            showOverlayBadge -> Color(0xFF64748B)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx.coerceAtLeast(0), yPx.coerceAtLeast(0)) }
                                .size(if (showOverlayBadge) markerSizeDp else 24.dp)
                                .clip(CircleShape)
                                .background(fillColor)
                                .clickable { onSelectComponent(comp) }
                                .testTag("diagram_marker_${comp.markerNumber}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showOverlayBadge) {
                                Text(
                                    text = "${comp.markerNumber}",
                                    color = EnergiaWhite,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Legend footer matching IMG_4045 piping line coding (for non-VRV CAD diagrams)
            if (system != DiagramSystemType.VRV_VRF) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineLegend(DiagramHotGasRed, "Hot gas / Discharge")
                    LineLegend(DiagramLiquidAmber, "Liquid")
                    LineLegend(DiagramSuctionBlue, "Suction / Chilled water")
                }
            }
        }
    }
}

@Composable
private fun DiagramControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = EnergiaWhite,
        border = BorderStroke(1.dp, EnergiaBorder),
        modifier = Modifier
            .size(34.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = EnergiaNavy, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = EnergiaSlate)
    }
}

@Composable
private fun LineLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.width(14.dp).height(2.5.dp).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = EnergiaMutedSlate, fontSize = 10.sp)
    }
}

/**
 * Clean CAD-style technical schematic Canvas matching the exact aesthetic of energiacooling.store's
 * VRV/VRF diagram (light slate enclosures, color-coded piping, dashed airflow, dotted control bus).
 */
@Composable
private fun CadSystemSchematicCanvas(
    system: DiagramSystemType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(EnergiaWhite)) {
        val w = size.width
        val h = size.height
        val strokeThin = Stroke(width = 1.6f)
        val pipeStroke = Stroke(width = 3.2f)
        val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val dotted = PathEffect.dashPathEffect(floatArrayOf(3f, 6f), 0f)

        // Outer sheet hairline border
        drawRoundRect(
            color = EnergiaBorder,
            topLeft = Offset(2f, 2f),
            size = Size(w - 4f, h - 4f),
            cornerRadius = CornerRadius(14f, 14f),
            style = strokeThin
        )

        when (system) {
            DiagramSystemType.AIR_COOLED_CHILLER -> {
                // Main chiller chassis enclosure
                drawEnclosure(0.05f, 0.08f, 0.72f, 0.80f)
                // Electrical panel enclosure
                drawEnclosure(0.79f, 0.14f, 0.17f, 0.44f)
                // V-bank condenser coil zig-zag
                drawZigZagCoil(0.14f, 0.28f, 0.34f, 0.10f)
                // Compressor circle
                drawCircle(color = EnergiaOrangeContainer, radius = w * 0.055f, center = Offset(w * 0.16f, h * 0.62f))
                drawCircle(color = DiagramHotGasRed, radius = w * 0.055f, center = Offset(w * 0.16f, h * 0.62f), style = Stroke(2.2f))
                // Evaporator barrel
                drawRoundRect(
                    color = EnergiaWhite,
                    topLeft = Offset(w * 0.58f, h * 0.56f),
                    size = Size(w * 0.18f, h * 0.16f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = DiagramSuctionBlue,
                    topLeft = Offset(w * 0.58f, h * 0.56f),
                    size = Size(w * 0.18f, h * 0.16f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(2f)
                )
                // Hot gas discharge pipe
                drawLine(DiagramHotGasRed, Offset(w * 0.16f, h * 0.55f), Offset(w * 0.16f, h * 0.38f), strokeWidth = 3.5f)
                drawLine(DiagramHotGasRed, Offset(w * 0.16f, h * 0.38f), Offset(w * 0.36f, h * 0.50f), strokeWidth = 3.5f)
                // Liquid line through EXV
                drawLine(DiagramLiquidAmber, Offset(w * 0.48f, h * 0.35f), Offset(w * 0.52f, h * 0.56f), strokeWidth = 3.5f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.52f, h * 0.56f), Offset(w * 0.58f, h * 0.62f), strokeWidth = 3.5f)
                // Suction & Chilled Water loop
                drawLine(DiagramSuctionBlue, Offset(w * 0.58f, h * 0.68f), Offset(w * 0.22f, h * 0.68f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.76f, h * 0.64f), Offset(w * 0.90f, h * 0.64f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.90f, h * 0.64f), Offset(w * 0.90f, h * 0.78f), strokeWidth = 3.5f)
                // Control bus dotted
                drawLine(EnergiaMutedSlate, Offset(w * 0.85f, h * 0.58f), Offset(w * 0.85f, h * 0.74f), strokeWidth = 2f, pathEffect = dotted)
            }

            DiagramSystemType.WATER_COOLED_CHILLER -> {
                drawEnclosure(0.05f, 0.08f, 0.68f, 0.82f)
                // Condenser shell
                drawRoundRect(EnergiaWhite, Offset(w * 0.40f, h * 0.18f), Size(w * 0.28f, h * 0.16f), CornerRadius(12f, 12f))
                drawRoundRect(DiagramHotGasRed, Offset(w * 0.40f, h * 0.18f), Size(w * 0.28f, h * 0.16f), CornerRadius(12f, 12f), style = Stroke(2f))
                // Evaporator shell
                drawRoundRect(EnergiaWhite, Offset(w * 0.40f, h * 0.60f), Size(w * 0.28f, h * 0.16f), CornerRadius(12f, 12f))
                drawRoundRect(DiagramSuctionBlue, Offset(w * 0.40f, h * 0.60f), Size(w * 0.28f, h * 0.16f), CornerRadius(12f, 12f), style = Stroke(2f))
                // Compressor
                drawCircle(EnergiaOrangeContainer, w * 0.055f, Offset(w * 0.22f, h * 0.34f))
                drawCircle(DiagramHotGasRed, w * 0.055f, Offset(w * 0.22f, h * 0.34f), style = Stroke(2.2f))
                // Piping
                drawLine(DiagramHotGasRed, Offset(w * 0.27f, h * 0.28f), Offset(w * 0.40f, h * 0.26f), strokeWidth = 3.5f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.54f, h * 0.34f), Offset(w * 0.54f, h * 0.60f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.40f, h * 0.68f), Offset(w * 0.22f, h * 0.40f), strokeWidth = 3.5f)
                // Cooling tower & chilled water side loops
                drawLine(DiagramLiquidAmber, Offset(w * 0.68f, h * 0.26f), Offset(w * 0.90f, h * 0.26f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.68f, h * 0.68f), Offset(w * 0.90f, h * 0.68f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.82f, h * 0.68f), Offset(w * 0.82f, h * 0.84f), strokeWidth = 3.5f)
                // VSD panel
                drawRoundRect(EnergiaWhite, Offset(w * 0.10f, h * 0.64f), Size(w * 0.18f, h * 0.18f), CornerRadius(8f, 8f))
                drawRoundRect(EnergiaBorder, Offset(w * 0.10f, h * 0.64f), Size(w * 0.18f, h * 0.18f), CornerRadius(8f, 8f), style = strokeThin)
                drawLine(EnergiaMutedSlate, Offset(w * 0.18f, h * 0.64f), Offset(w * 0.22f, h * 0.40f), strokeWidth = 2f, pathEffect = dotted)
            }

            DiagramSystemType.REFRIGERATION -> {
                // Outdoor condensing unit
                drawEnclosure(0.05f, 0.08f, 0.45f, 0.78f)
                // Cold room box
                drawEnclosure(0.62f, 0.14f, 0.33f, 0.52f)
                drawZigZagCoil(0.10f, 0.20f, 0.24f, 0.10f)
                drawZigZagCoil(0.68f, 0.30f, 0.22f, 0.12f)
                drawCircle(EnergiaOrangeContainer, w * 0.05f, Offset(w * 0.16f, h * 0.64f))
                drawCircle(DiagramHotGasRed, w * 0.05f, Offset(w * 0.16f, h * 0.64f), style = Stroke(2f))
                // Refrigerant loop
                drawLine(DiagramHotGasRed, Offset(w * 0.16f, h * 0.58f), Offset(w * 0.16f, h * 0.30f), strokeWidth = 3.2f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.34f, h * 0.30f), Offset(w * 0.44f, h * 0.46f), strokeWidth = 3.2f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.44f, h * 0.58f), Offset(w * 0.70f, h * 0.58f), strokeWidth = 3.2f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.68f, h * 0.38f), Offset(w * 0.56f, h * 0.72f), strokeWidth = 3.2f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.56f, h * 0.72f), Offset(w * 0.21f, h * 0.68f), strokeWidth = 3.2f)
                // Controller box
                drawRoundRect(EnergiaWhite, Offset(w * 0.68f, h * 0.72f), Size(w * 0.22f, h * 0.14f), CornerRadius(8f, 8f))
                drawRoundRect(EnergiaBorder, Offset(w * 0.68f, h * 0.72f), Size(w * 0.22f, h * 0.14f), CornerRadius(8f, 8f), style = strokeThin)
                drawLine(EnergiaMutedSlate, Offset(w * 0.78f, h * 0.72f), Offset(w * 0.78f, h * 0.60f), strokeWidth = 2f, pathEffect = dotted)
            }

            DiagramSystemType.AHU_FAHU_FCU -> {
                // Horizontal AHU duct casing
                drawEnclosure(0.06f, 0.22f, 0.88f, 0.46f)
                // Airflow arrow dashed through AHU
                drawLine(EnergiaMutedSlate, Offset(w * 0.08f, h * 0.46f), Offset(w * 0.92f, h * 0.46f), strokeWidth = 2.6f, pathEffect = dashed)
                // Damper blades
                drawLine(EnergiaNavy, Offset(w * 0.12f, h * 0.32f), Offset(w * 0.16f, h * 0.58f), strokeWidth = 3f)
                // Filter V-bank
                drawLine(EnergiaBabyBlue, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.32f, h * 0.46f), strokeWidth = 2.5f)
                drawLine(EnergiaBabyBlue, Offset(w * 0.32f, h * 0.46f), Offset(w * 0.28f, h * 0.62f), strokeWidth = 2.5f)
                // Chilled water coil
                drawZigZagCoil(0.42f, 0.32f, 0.12f, 0.28f)
                // Chilled water pipes down to 2-way valve
                drawLine(DiagramSuctionBlue, Offset(w * 0.46f, h * 0.60f), Offset(w * 0.46f, h * 0.82f), strokeWidth = 3.5f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.50f, h * 0.82f), strokeWidth = 3.5f)
                // Supply fan wheel
                drawCircle(EnergiaBabyBlueContainer, w * 0.06f, Offset(w * 0.68f, h * 0.46f))
                drawCircle(DiagramSuctionBlue, w * 0.06f, Offset(w * 0.68f, h * 0.46f), style = Stroke(2.2f))
                // BMS & VFD boxes
                drawRoundRect(EnergiaWhite, Offset(w * 0.60f, h * 0.72f), Size(w * 0.16f, h * 0.14f), CornerRadius(8f, 8f))
                drawRoundRect(EnergiaBorder, Offset(w * 0.60f, h * 0.72f), Size(w * 0.16f, h * 0.14f), CornerRadius(8f, 8f), style = strokeThin)
                drawRoundRect(EnergiaWhite, Offset(w * 0.79f, h * 0.72f), Size(w * 0.15f, h * 0.14f), CornerRadius(8f, 8f))
                drawRoundRect(EnergiaBorder, Offset(w * 0.79f, h * 0.72f), Size(w * 0.15f, h * 0.14f), CornerRadius(8f, 8f), style = strokeThin)
                drawLine(EnergiaMutedSlate, Offset(w * 0.68f, h * 0.72f), Offset(w * 0.68f, h * 0.55f), strokeWidth = 2f, pathEffect = dotted)
            }

            DiagramSystemType.DX_PACKAGED -> {
                // Outdoor condenser side
                drawEnclosure(0.05f, 0.10f, 0.44f, 0.76f)
                // Indoor air handler side
                drawEnclosure(0.56f, 0.16f, 0.39f, 0.52f)
                drawZigZagCoil(0.12f, 0.22f, 0.24f, 0.10f)
                drawZigZagCoil(0.60f, 0.36f, 0.16f, 0.14f)
                drawCircle(EnergiaOrangeContainer, w * 0.05f, Offset(w * 0.20f, h * 0.64f))
                drawCircle(DiagramHotGasRed, w * 0.05f, Offset(w * 0.20f, h * 0.64f), style = Stroke(2.2f))
                drawCircle(EnergiaBabyBlueContainer, w * 0.05f, Offset(w * 0.84f, h * 0.44f))
                drawCircle(DiagramSuctionBlue, w * 0.05f, Offset(w * 0.84f, h * 0.44f), style = Stroke(2.2f))
                // Refrigerant circuit
                drawLine(DiagramHotGasRed, Offset(w * 0.20f, h * 0.58f), Offset(w * 0.20f, h * 0.32f), strokeWidth = 3.2f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.36f, h * 0.32f), Offset(w * 0.48f, h * 0.56f), strokeWidth = 3.2f)
                drawLine(DiagramLiquidAmber, Offset(w * 0.48f, h * 0.56f), Offset(w * 0.62f, h * 0.50f), strokeWidth = 3.2f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.50f, h * 0.70f), strokeWidth = 3.2f)
                drawLine(DiagramSuctionBlue, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.25f, h * 0.66f), strokeWidth = 3.2f)
                // Control PCB box
                drawRoundRect(EnergiaWhite, Offset(w * 0.64f, h * 0.72f), Size(w * 0.22f, h * 0.14f), CornerRadius(8f, 8f))
                drawRoundRect(EnergiaBorder, Offset(w * 0.64f, h * 0.72f), Size(w * 0.22f, h * 0.14f), CornerRadius(8f, 8f), style = strokeThin)
                drawLine(EnergiaMutedSlate, Offset(w * 0.74f, h * 0.72f), Offset(w * 0.74f, h * 0.62f), strokeWidth = 2f, pathEffect = dotted)
            }

            DiagramSystemType.VRV_VRF -> Unit
        }
    }
}

private fun DrawScope.drawEnclosure(xF: Float, yF: Float, wF: Float, hF: Float) {
    val tl = Offset(size.width * xF, size.height * yF)
    val sz = Size(size.width * wF, size.height * hF)
    drawRoundRect(color = DiagramUnitFill, topLeft = tl, size = sz, cornerRadius = CornerRadius(16f, 16f))
    drawRoundRect(color = EnergiaBorder, topLeft = tl, size = sz, cornerRadius = CornerRadius(16f, 16f), style = Stroke(1.5f))
}

private fun DrawScope.drawZigZagCoil(xF: Float, yF: Float, wF: Float, hF: Float) {
    val left = size.width * xF
    val top = size.height * yF
    val width = size.width * wF
    val height = size.height * hF
    drawRoundRect(
        color = EnergiaWhite,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(1.6f)
    )
    val path = Path()
    val teeth = 7
    val stepX = width / teeth
    path.moveTo(left + 4f, top + height - 4f)
    for (i in 0 until teeth) {
        val midX = left + i * stepX + stepX / 2f
        val endX = left + (i + 1) * stepX
        path.lineTo(midX, top + 4f)
        path.lineTo(endX.coerceAtMost(left + width - 4f), top + height - 4f)
    }
    drawPath(path, color = Color(0xFF94A3B8), style = Stroke(1.5f))
}
