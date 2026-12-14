package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AiPartsFinderResult
import com.example.data.model.QuotationDraft
import com.example.data.model.SparePart
import com.example.ui.components.AiMatchStatusChip
import com.example.ui.components.PartThumbnail
import com.example.ui.theme.DiagramSheetBg
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueBright
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaCoolingIce
import com.example.ui.theme.EnergiaMutedSlate
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaSlate
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusErrorRed
import com.example.viewmodel.AiFinderUiState
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.EnergiaMainUiState

private data class QuickTryExample(
    val label: String,
    val query: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiPartsFinderScreen(
    uiState: EnergiaMainUiState,
    onAddPhotoUri: (android.net.Uri) -> Unit,
    onAddCameraBitmap: (android.graphics.Bitmap) -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onRunAiFinder: (partNumber: String, manufacturer: String, model: String, serial: String, errorCode: String, issue: String) -> Unit,
    onRequestFromAiResult: (AiPartsFinderResult) -> Unit,
    onRequestFromFaultComponent: (QuotationDraft) -> Unit,
    onOpenPartDetail: (SparePart) -> Unit,
    findPartByNumber: (String) -> SparePart?
) {
    val context = LocalContext.current
    val isArabic = uiState.isArabic
    // 0 = AI Parts Finder, 1 = Fault-to-Part Workbench (6 interactive equipment diagrams)
    var activeMode by remember { mutableIntStateOf(0) }

    // AI Parts Finder form inputs matching IMG_4046 & IMG_4047
    var searchQuery by remember { mutableStateOf("") }
    var modelSerial by remember { mutableStateOf("") }
    var errorCode by remember { mutableStateOf("") }
    var submittedCatalogQuery by remember { mutableStateOf("") }

    val tryExamples = remember {
        listOf(
            QuickTryExample("M847A1080 (Honeywell actuator)", "M847A1080"),
            QuickTryExample("002475J (Daikin thermistor)", "002475J"),
            QuickTryExample("ZR21K5E (Copeland compressor)", "ZR21K5E"),
            QuickTryExample("Daikin fan motor", "Daikin")
        )
    }

    val allParts = (uiState.catalogState as? CatalogUiState.Ready)?.allParts.orEmpty()
    val instantCatalogueMatches = remember(allParts, submittedCatalogQuery) {
        val q = submittedCatalogQuery.trim()
        if (q.isBlank()) emptyList()
        else allParts.filter { part ->
            part.partNumber.contains(q, ignoreCase = true) ||
                part.name.contains(q, ignoreCase = true) ||
                part.manufacturer.contains(q, ignoreCase = true) ||
                part.productType.contains(q, ignoreCase = true)
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddPhotoUri(uri)
    }

    // Live camera preview capture (requires CAMERA runtime permission)
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) onAddCameraBitmap(bitmap)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraPreviewLauncher.launch(null)
    }

    // Voice dictation via system RecognizerIntent
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                searchQuery = if (searchQuery.isBlank()) spoken else "$searchQuery $spoken"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EnergiaCoolingIce)
            .testTag("ai_parts_finder_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Switcher: AI Parts Finder | Fault-to-Part Workbench
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeMode == 0,
                    onClick = { activeMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = EnergiaNavy,
                        activeContentColor = EnergiaWhite,
                        inactiveContainerColor = EnergiaWhite,
                        inactiveContentColor = EnergiaNavy
                    ),
                    modifier = Modifier.testTag("mode_ai_finder")
                ) {
                    Text(if (isArabic) "الباحث الذكي AI" else "AI Parts Finder")
                }
                SegmentedButton(
                    selected = activeMode == 1,
                    onClick = { activeMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = EnergiaNavy,
                        activeContentColor = EnergiaWhite,
                        inactiveContainerColor = EnergiaWhite,
                        inactiveContentColor = EnergiaNavy
                    ),
                    modifier = Modifier.testTag("mode_fault_assistant")
                ) {
                    Text(if (isArabic) "مخطط الأعطال" else "Fault-to-Part Diagrams")
                }
            }
        }

        if (activeMode == 0) {
            // Website Editorial Header matching IMG_4046 & IMG_4047
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EnergiaBabyBlueBright)
                        )
                        Text(
                            text = if (isArabic) "باحث قطع الغيار الذكي" else "AI PARTS FINDER",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (isArabic) {
                            "ابحث في الكتالوج أولاً، ثم دع المساعد الذكي يوفرها."
                        } else {
                            "Search our catalogue first, then let the agent source it."
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 30.sp
                        ),
                        color = EnergiaNavy
                    )
                    Text(
                        text = if (isArabic) {
                            "ابحث في أكثر من 13,000 رقم قطعة برقم القطعة أو الموديل أو الماركة أو ارفع صورة لوحة البيانات. نتحقق من موردي الإمارات أولاً ثم الخليج وأمريكا والصين."
                        } else {
                            "Search 13,000+ part numbers and our online store by part number, model, brand or description. Not listed? The parts-finder agent checks UAE suppliers first, then GCC, USA and China, and our team confirms the match before you are quoted."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = EnergiaSlate
                    )
                }
            }

            // Main White AI Search & OCR Card (matching IMG_4046 & IMG_4047)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                    border = BorderStroke(1.dp, EnergiaBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Primary Part Number / Description Input + Voice Mic
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(if (isArabic) "رقم القطعة أو الماركة أو الوصف (مثل M847A1080)" else "Part number, brand or description (e.g. M847A1080)")
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar-AE" else "en-US")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak part number or HVAC issue")
                                        }
                                        runCatching { voiceLauncher.launch(intent) }
                                    },
                                    modifier = Modifier.testTag("ai_voice_button")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = EnergiaOrange)
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DiagramSheetBg,
                                unfocusedContainerColor = DiagramSheetBg,
                                focusedBorderColor = EnergiaBabyBlue,
                                unfocusedBorderColor = EnergiaBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_part_number_input")
                        )

                        // Unit model / serial (optional)
                        OutlinedTextField(
                            value = modelSerial,
                            onValueChange = { modelSerial = it },
                            placeholder = {
                                Text(if (isArabic) "موديل المعدة / الرقم التسلسلي (اختياري)" else "Unit model / serial (optional)")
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

                        // Optional Error Code + Nameplate/Part Photo OCR Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) cameraPreviewLauncher.launch(null)
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("ai_camera_button"),
                                border = BorderStroke(1.dp, EnergiaBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "تصوير لوحة" else "Scan Nameplate", color = EnergiaNavy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("ai_gallery_button"),
                                border = BorderStroke(1.dp, EnergiaBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "رفع صورة" else "Upload Photo", color = EnergiaNavy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }

                        if (uiState.attachedPhotos.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(uiState.attachedPhotos) { idx, upload ->
                                    Box(modifier = Modifier.size(72.dp)) {
                                        Image(
                                            bitmap = upload.bitmap.asImageBitmap(),
                                            contentDescription = upload.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        IconButton(
                                            onClick = { onRemovePhoto(idx) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                                .background(EnergiaNavy.copy(alpha = 0.78f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = EnergiaWhite, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Terracotta Pill "Search parts" Button (matching IMG_4046 & IMG_4047)
                        Button(
                            onClick = {
                                submittedCatalogQuery = searchQuery
                                onRunAiFinder(searchQuery, "", modelSerial, "", errorCode, searchQuery)
                            },
                            enabled = uiState.aiFinderState !is AiFinderUiState.Analyzing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("ai_analyze_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                            shape = RoundedCornerShape(50)
                        ) {
                            if (uiState.aiFinderState is AiFinderUiState.Analyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = EnergiaWhite, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isArabic) "جاري البحث وتحليل الذكاء الاصطناعي..." else "Searching Catalogue & AI Agent...")
                            } else {
                                Text(
                                    text = if (isArabic) "ابحث عن القطع" else "Search parts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Exact Website "Try:" Monospace Quick Chips (matching IMG_4046 & IMG_4047)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "جرّب:" else "Try:",
                                style = MaterialTheme.typography.bodySmall,
                                color = EnergiaMutedSlate,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            tryExamples.forEach { example ->
                                Surface(
                                    onClick = {
                                        searchQuery = example.query
                                        submittedCatalogQuery = example.query
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = EnergiaWhite,
                                    border = BorderStroke(1.dp, EnergiaBorder)
                                ) {
                                    Text(
                                        text = example.label,
                                        style = PartNumberTextStyle.copy(fontSize = 12.sp),
                                        color = EnergiaNavy,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // =========================================================
                        // INSTANT WEBSITE-STYLE RESULTS:
                        // "ON OUR ONLINE STORE" + "IN OUR PARTS CATALOGUE (N MATCHES)"
                        // =========================================================
                        if (instantCatalogueMatches.isNotEmpty()) {
                            val onlineOrderable = instantCatalogueMatches.filter { it.priceAed != null }
                            if (onlineOrderable.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isArabic) "في متجرنا الإلكتروني" else "ON OUR ONLINE STORE",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.1.sp,
                                    color = EnergiaMutedSlate,
                                    fontWeight = FontWeight.SemiBold
                                )
                                onlineOrderable.take(3).forEach { part ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1.4f)) {
                                            Text(
                                                text = part.localizedName(isArabic),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EnergiaNavy,
                                                textDecoration = TextDecoration.Underline,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable { onOpenPartDetail(part) }
                                            )
                                            Text(
                                                text = part.manufacturer,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EnergiaMutedSlate
                                            )
                                        }
                                        Column(modifier = Modifier.weight(0.75f)) {
                                            Text(
                                                text = "AED ${"%.0f".format(part.priceAed)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EnergiaNavy
                                            )
                                            Text(
                                                text = if (isArabic) "اطلب أونلاين" else "order online",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EnergiaSlate
                                            )
                                        }
                                        Button(
                                            onClick = { onOpenPartDetail(part) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 38.dp)
                                        ) {
                                            Text(if (isArabic) "عرض" else "View", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = EnergiaBorder)

                            Text(
                                text = if (isArabic) {
                                    "في كتالوج قطع الغيار (${instantCatalogueMatches.size} مطابقة)"
                                } else {
                                    "IN OUR PARTS CATALOGUE (${instantCatalogueMatches.size} MATCHES)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.1.sp,
                                color = EnergiaMutedSlate,
                                fontWeight = FontWeight.SemiBold
                            )

                            // Crisp 4-column table header matching IMG_4046
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("PART NO.", style = MaterialTheme.typography.labelSmall, color = EnergiaMutedSlate, modifier = Modifier.weight(0.95f))
                                Text("BRAND", style = MaterialTheme.typography.labelSmall, color = EnergiaMutedSlate, modifier = Modifier.weight(0.75f))
                                Text("DESCRIPTION", style = MaterialTheme.typography.labelSmall, color = EnergiaMutedSlate, modifier = Modifier.weight(1.35f))
                                Text("PRICE", style = MaterialTheme.typography.labelSmall, color = EnergiaMutedSlate, modifier = Modifier.weight(0.85f))
                            }
                            HorizontalDivider(color = EnergiaBorder)

                            instantCatalogueMatches.take(5).forEach { part ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenPartDetail(part) }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = part.partNumber,
                                        style = PartNumberTextStyle.copy(fontSize = 12.sp),
                                        color = EnergiaNavy,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                    Text(
                                        text = part.manufacturer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EnergiaSlate,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Text(
                                        text = part.localizedName(isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EnergiaNavy,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.35f)
                                    )
                                    Column(modifier = Modifier.weight(0.85f)) {
                                        Text(
                                            text = part.priceAed?.let { "AED ${"%.0f".format(it)}" } ?: "Quote",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (part.priceAed != null) EnergiaNavy else EnergiaOrange
                                        )
                                        if (part.priceAed != null) {
                                            Text(
                                                text = "indicative,\nexcl. VAT",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                                                color = EnergiaMutedSlate
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = EnergiaBorder.copy(alpha = 0.6f))
                            }

                            Text(
                                text = if (isArabic) {
                                    "سجلات الكتالوج ليست تأكيداً للمخزون. يتم تأكيد السعر والتوفر والتوافق في عرض السعر."
                                } else {
                                    "Catalogue records, not stock confirmation. Price, availability and fit are confirmed on quotation."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = EnergiaMutedSlate
                            )
                        }
                    }
                }
            }

            // Gemini AI Parts Finder / OCR Result Card
            item {
                when (val state = uiState.aiFinderState) {
                    is AiFinderUiState.Idle -> Unit
                    is AiFinderUiState.Analyzing -> Unit
                    is AiFinderUiState.Error -> {
                        Surface(
                            color = StatusErrorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                color = StatusErrorRed,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is AiFinderUiState.Success -> {
                        AiPartsResultCard(
                            result = state.result,
                            isArabic = isArabic,
                            onOpenPartDetail = onOpenPartDetail,
                            onRequestThisPart = { onRequestFromAiResult(state.result) }
                        )
                    }
                }
            }
        } else {
            // Official 6-Diagram Fault-to-Part AI Workbench
            item {
                FaultToPartWorkbenchSection(
                    isArabic = isArabic,
                    findPartByNumber = findPartByNumber,
                    onRequestComponent = onRequestFromFaultComponent
                )
            }
        }
    }
}

@Composable
private fun AiPartsResultCard(
    result: AiPartsFinderResult,
    isArabic: Boolean,
    onOpenPartDetail: (SparePart) -> Unit,
    onRequestThisPart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_result_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBabyBlue)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(18.dp))
                AiMatchStatusChip(status = result.matchStatus, isArabic = isArabic)
            }

            Text(
                text = result.engineeringSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = EnergiaNavy
            )

            if (result.extractedOcrText.isNotBlank()) {
                Surface(
                    color = EnergiaBabyBlueContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isArabic) "النص المستخرج (OCR)" else "Extracted Nameplate / Label OCR",
                            style = MaterialTheme.typography.labelMedium,
                            color = EnergiaNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = result.extractedOcrText,
                            style = PartNumberTextStyle,
                            color = EnergiaNavy
                        )
                    }
                }
            }

            val matched = result.matchedPart
            if (matched != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EnergiaBorder),
                    color = DiagramSheetBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPartDetail(matched) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartThumbnail(
                            part = matched,
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(matched.partNumber, style = PartNumberTextStyle, color = EnergiaBabyBlue)
                            Text(matched.localizedName(isArabic), style = MaterialTheme.typography.titleSmall, color = EnergiaNavy)
                            Text(matched.manufacturer, style = MaterialTheme.typography.bodySmall, color = EnergiaSlate)
                            if (matched.compatibleEquipment.isNotEmpty()) {
                                Text(
                                    text = "Verified: ${matched.compatibleEquipment.first()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EnergiaMutedSlate
                                )
                            }
                            Text(
                                text = matched.priceAed?.let { "AED ${"%.2f".format(it)}" } ?: "Request Quotation",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (matched.priceAed != null) EnergiaNavy else EnergiaOrange
                            )
                        }
                    }
                }
            }

            if (result.informationStillRequired.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isArabic) "المعلومات المطلوبة للتأكيد:" else "Information Still Required:",
                        style = MaterialTheme.typography.labelLarge,
                        color = EnergiaNavy
                    )
                    result.informationStillRequired.forEach { item ->
                        Text("• $item", style = MaterialTheme.typography.bodySmall, color = EnergiaSlate)
                    }
                }
            }

            Button(
                onClick = onRequestThisPart,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_request_this_part_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                shape = RoundedCornerShape(50)
            ) {
                Text(if (isArabic) "طلب هذه القطعة / عرض سعر" else "Request This Part")
            }
        }
    }
}
