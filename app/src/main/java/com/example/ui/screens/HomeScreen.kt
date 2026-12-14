package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Roofing
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EquipmentCategory
import com.example.data.model.SparePart
import com.example.data.security.ExternalIntents
import com.example.ui.components.PartThumbnail
import com.example.ui.components.SparePartCard
import com.example.ui.components.TestDataModeBanner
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
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.EnergiaMainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: EnergiaMainUiState,
    onSearchSubmitted: (String) -> Unit,
    onCategorySelected: (EquipmentCategory) -> Unit,
    onOpenAiFinder: () -> Unit,
    onOpenRequestQuote: () -> Unit,
    onOpenPartDetail: (SparePart) -> Unit,
    onAddToCart: (SparePart) -> Unit,
    onQuotePart: (SparePart) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onBrowseAllParts: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = uiState.isArabic
    var searchText by remember { mutableStateOf(uiState.filter.query) }
    val readyCatalog = uiState.catalogState as? CatalogUiState.Ready
    val allParts = readyCatalog?.allParts.orEmpty()
    val popularParts = remember(allParts) { allParts.filter { it.popular }.ifEmpty { allParts.take(4) } }
    val recentlyAdded = remember(allParts) { allParts.filter { it.recentlyAdded }.ifEmpty { allParts.takeLast(4) } }
    val favIds = uiState.userProfile?.favouritePartIds ?: uiState.localPrefs.localFavouriteIds
    val recentlyViewed = remember(allParts, uiState.localPrefs.recentlyViewedIds) {
        uiState.localPrefs.recentlyViewedIds.mapNotNull { id -> allParts.firstOrNull { it.id == id } }
    }
    val sourcedBrands = remember {
        listOf(
            "Daikin", "Carrier", "York", "Trane",
            "Honeywell", "Johnson Controls", "Mitsubishi Electric",
            "Samsung", "Lennox", "Copeland"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EnergiaCoolingIce)
            .testTag("home_screen"),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Test data notice when live Shopify credentials are not yet set
        if (readyCatalog != null && !readyCatalog.isLiveShopify && !readyCatalog.syncNotice.isNullOrBlank()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TestDataModeBanner(notice = readyCatalog.syncNotice, isArabic = isArabic)
                }
            }
        }

        // Exact energiacooling.store Website Editorial Hero Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Eyebrow with baby blue dot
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
                        text = if (isArabic) {
                            "حلول التكييف والتبريد · الإمارات العربية المتحدة"
                        } else {
                            "AIR CONDITIONING SOLUTIONS · UNITED ARAB EMIRATES"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.1.sp,
                        color = EnergiaMutedSlate,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Split-color Website Display Headline
                val heroHeadline = buildAnnotatedString {
                    if (isArabic) {
                        withStyle(SpanStyle(color = EnergiaNavy)) { append("قطع غيار التكييف، ") }
                        withStyle(SpanStyle(color = EnergiaBabyBlue)) { append("توريد ") }
                        withStyle(SpanStyle(color = EnergiaNavy)) { append("و") }
                        withStyle(SpanStyle(color = EnergiaOrange)) { append("توصيل ") }
                        withStyle(SpanStyle(color = EnergiaNavy)) { append("في الإمارات والخليج") }
                    } else {
                        withStyle(SpanStyle(color = EnergiaNavy)) { append("HVAC spare parts,\n") }
                        withStyle(SpanStyle(color = EnergiaBabyBlue)) { append("sourced") }
                        withStyle(SpanStyle(color = EnergiaNavy)) { append(" & ") }
                        withStyle(SpanStyle(color = EnergiaOrange)) { append("delivered\n") }
                        withStyle(SpanStyle(color = EnergiaNavy)) { append("across the Emirates and GCC") }
                    }
                }
                Text(
                    text = heroHeadline,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        lineHeight = 35.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )

                Text(
                    text = if (isArabic) {
                        "ضواغط، صمامات، أنظمة تحكم، لوحات إلكترونية ومستلزمات للتشيلرات و VRV/VRF و AHU/FAHU والسبليت. نتحقق من موردي الإمارات أولاً ثم الخليج وأمريكا والصين بعرض سعر واحد واضح."
                    } else {
                        "Compressors, valves, controls, boards and consumables for chillers, VRV/VRF, AHU/FAHU and split systems. We check UAE suppliers first, then GCC, USA and China, and confirm price, fit and lead time on one clear quotation."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = EnergiaSlate
                )

                // Exact Website Side-by-Side Pill Buttons ("Browse the catalogue" + "Request a quote")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onBrowseAllParts,
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("home_browse_catalogue_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (isArabic) "تصفح الكتالوج" else "Browse the catalogue",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenRequestQuote,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_request_quote_button"),
                        border = BorderStroke(1.dp, EnergiaBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = EnergiaWhite,
                            contentColor = EnergiaNavy
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (isArabic) "اطلب عرض سعر" else "Request a quote",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = EnergiaBorder)

                // Exact Website 3-Column Metrics Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WebsiteMetricItem(
                        value = "13,000+",
                        label = if (isArabic) "رقم قطعة قابل للبحث" else "Part numbers searchable",
                        modifier = Modifier.weight(1f)
                    )
                    WebsiteMetricItem(
                        value = "260+",
                        label = if (isArabic) "قطعة للطلب المباشر" else "Parts you can order online",
                        modifier = Modifier.weight(1f)
                    )
                    WebsiteMetricItem(
                        value = "4",
                        label = if (isArabic) "مناطق توريد: الإمارات · الخليج · أمريكا · الصين" else "Sourcing regions: UAE · GCC · USA · China",
                        modifier = Modifier.weight(1.15f)
                    )
                }

                // Official Energia Cooling Trading Brand Emblem Showcase (matching IMG_4043)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.energia_official_logo),
                        contentDescription = "Energia Cooling Trading — Air Conditioning Solution",
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .height(104.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

        // Exact Website White Band: "BRANDS WE SOURCE" (tappable brand search!)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = EnergiaWhite
            ) {
                Column {
                    HorizontalDivider(color = EnergiaBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "العلامات التجارية التي نوفرها" else "BRANDS WE SOURCE",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = EnergiaMutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sourcedBrands.forEach { brand ->
                                Text(
                                    text = brand,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EnergiaSlate,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSearchSubmitted(brand) }
                                        .padding(vertical = 2.dp)
                                )
                            }
                            Text(
                                text = if (isArabic) "وغيرها..." else "etc.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EnergiaMutedSlate,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = EnergiaBorder)
                }
            }
        }

        // Fast Search Bar (Part #, Model, or Description — preserves leading zeros) + AI / WhatsApp Tools
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = {
                        Text(
                            text = if (isArabic) "ابحث برقم القطعة أو الموديل (مثل M847A1080 أو 032F1206)" else "Search part #, model, or description (e.g. M847A1080)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EnergiaBabyBlue) },
                    trailingIcon = {
                        if (searchText.isNotBlank()) {
                            TextButton(onClick = { onSearchSubmitted(searchText) }) {
                                Text(if (isArabic) "بحث" else "Search", color = EnergiaOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = EnergiaWhite,
                        unfocusedContainerColor = EnergiaWhite,
                        focusedBorderColor = EnergiaBabyBlue,
                        unfocusedBorderColor = EnergiaBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                // Quick Launch Cards for AI Parts Finder, Fault-to-Part Workbench & WhatsApp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenAiFinder,
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("home_ai_finder_cta"),
                        colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "الباحث الذكي والمخططات" else "AI Finder & Diagrams",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = { ExternalIntents.openWhatsApp(context) },
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 48.dp)
                            .testTag("home_whatsapp_button"),
                        border = BorderStroke(1.dp, WhatsAppGreen),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = EnergiaWhite),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "واتساب" else "WhatsApp",
                            color = WhatsAppGreen,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // All 9 Equipment Categories Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    title = if (isArabic) "فئات المعدات" else "Equipment Categories",
                    actionLabel = if (isArabic) "الكل" else "View All",
                    onAction = onBrowseAllParts
                )
                Spacer(Modifier.height(8.dp))
                val categories = EquipmentCategory.entries
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.chunked(3).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCats.forEach { cat ->
                                CategoryCompactCard(
                                    category = cat,
                                    isArabic = isArabic,
                                    onClick = { onCategorySelected(cat) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fault-to-Part AI Workbench Teaser Card (matching website visual cue)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenAiFinder),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EnergiaBabyBlueContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Engineering, contentDescription = null, tint = EnergiaBabyBlue)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(EnergiaOrange))
                            Text(
                                text = if (isArabic) "مساعد الأعطال التفاعلي" else "FAULT-TO-PART AI WORKBENCH",
                                style = MaterialTheme.typography.labelSmall,
                                color = EnergiaMutedSlate,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = if (isArabic) "اختر المعدة، أدخل رمز العطل، وشاهد موقع القطعة" else "Choose the equipment. Enter the fault. See where the part sits.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EnergiaNavy
                        )
                        Text(
                            text = if (isArabic) "6 مخططات هندسية تفاعلية لأنظمة VRV والتشيلر و AHU" else "6 interactive system diagrams (VRV/VRF, Chillers, AHU, DX & Refrigeration)",
                            style = MaterialTheme.typography.bodySmall,
                            color = EnergiaSlate
                        )
                    }
                }
            }
        }

        // Current Promotions
        if (uiState.promotions.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = if (isArabic) "العروض الحالية" else "Current Promotions",
                        actionLabel = null,
                        onAction = null
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.promotions, key = { it.id }) { promo ->
                            Card(
                                modifier = Modifier
                                    .width(270.dp)
                                    .clickable {
                                        if (promo.categoryFilter != null) onCategorySelected(promo.categoryFilter)
                                        else onOpenAiFinder()
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                                border = BorderStroke(1.dp, EnergiaBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (isArabic) promo.titleAr else promo.titleEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EnergiaNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (isArabic) promo.subtitleAr else promo.subtitleEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EnergiaSlate,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popular Parts
        if (popularParts.isNotEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = if (isArabic) "القطع الأكثر طلباً" else "Popular Parts",
                        actionLabel = if (isArabic) "عرض الكل" else "See All",
                        onAction = onBrowseAllParts
                    )
                }
            }
            items(popularParts.take(3), key = { "pop_${it.id}" }) { part ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SparePartCard(
                        part = part,
                        isArabic = isArabic,
                        isFavourite = part.id in favIds,
                        onOpenDetail = { onOpenPartDetail(part) },
                        onAddToCart = { onAddToCart(part) },
                        onRequestQuote = { onQuotePart(part) },
                        onToggleFavourite = { onToggleFavourite(part.id) }
                    )
                }
            }
        }

        // Recently Added Products
        if (recentlyAdded.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = if (isArabic) "المضاف حديثاً" else "Recently Added",
                        actionLabel = null,
                        onAction = null
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentlyAdded, key = { "new_${it.id}" }) { part ->
                            CompactPartTile(
                                part = part,
                                isArabic = isArabic,
                                onClick = { onOpenPartDetail(part) }
                            )
                        }
                    }
                }
            }
        }

        // Recently Viewed Products
        if (recentlyViewed.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = if (isArabic) "شوهدت مؤخراً" else "Recently Viewed",
                        actionLabel = null,
                        onAction = null
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentlyViewed, key = { "view_${it.id}" }) { part ->
                            CompactPartTile(
                                part = part,
                                isArabic = isArabic,
                                onClick = { onOpenPartDetail(part) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebsiteMetricItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = EnergiaNavy
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
            color = EnergiaSlate
        )
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String?, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EnergiaNavy
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = EnergiaBabyBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CategoryCompactCard(
    category: EquipmentCategory,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (category) {
        EquipmentCategory.AIR_COOLED_CHILLERS -> Icons.Default.AcUnit
        EquipmentCategory.WATER_COOLED_CHILLERS -> Icons.Default.WaterDrop
        EquipmentCategory.VRV_VRF -> Icons.Default.Air
        EquipmentCategory.DX_SPLIT -> Icons.Default.AcUnit
        EquipmentCategory.REFRIGERATION -> Icons.Default.Kitchen
        EquipmentCategory.AHU_FAHU_FCU -> Icons.Default.Air
        EquipmentCategory.PACKAGED_ROOFTOP -> Icons.Default.Roofing
        EquipmentCategory.PUMPS -> Icons.Default.Build
        EquipmentCategory.CONTROLS_BMS -> Icons.Default.Memory
    }
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick)
            .testTag("category_${category.id}"),
        shape = RoundedCornerShape(14.dp),
        color = EnergiaWhite,
        border = BorderStroke(1.dp, EnergiaBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = category.label(isArabic),
                tint = EnergiaBabyBlue,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = category.shortLabel(isArabic),
                style = MaterialTheme.typography.labelSmall,
                color = EnergiaNavy,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactPartTile(
    part: SparePart,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
        border = BorderStroke(1.dp, EnergiaBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            PartThumbnail(
                part = part,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = part.partNumber,
                style = PartNumberTextStyle,
                color = EnergiaBabyBlue,
                maxLines = 1
            )
            Text(
                text = part.localizedName(isArabic),
                style = MaterialTheme.typography.labelMedium,
                color = EnergiaNavy,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = part.priceAed?.let { "AED ${"%.0f".format(it)}" }
                    ?: if (isArabic) "اطلب عرض سعر" else "Request Quote",
                style = MaterialTheme.typography.labelLarge,
                color = if (part.priceAed != null) EnergiaNavy else EnergiaOrange
            )
        }
    }
}
