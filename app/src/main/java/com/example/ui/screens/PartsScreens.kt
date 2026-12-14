package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCartCheckout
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.CartState
import com.example.data.model.EquipmentCategory
import com.example.data.model.SparePart
import com.example.data.security.ExternalIntents
import com.example.data.shopify.CatalogFilter
import com.example.ui.components.PartThumbnail
import com.example.ui.components.SparePartCard
import com.example.ui.components.TestDataModeBanner
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.EnergiaMainUiState

@Composable
fun PartsCatalogScreen(
    uiState: EnergiaMainUiState,
    onUpdateFilter: ((CatalogFilter) -> CatalogFilter) -> Unit,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPartDetail: (SparePart) -> Unit,
    onAddToCart: (SparePart) -> Unit,
    onQuotePart: (SparePart) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onOpenAiFinder: () -> Unit
) {
    val isArabic = uiState.isArabic
    var showFilterSheet by remember { mutableStateOf(false) }
    val favIds = uiState.userProfile?.favouritePartIds ?: uiState.localPrefs.localFavouriteIds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("parts_catalog_screen")
    ) {
        // Search + Filter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.filter.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                placeholder = {
                    Text(if (isArabic) "رقم القطعة (يحفظ الأصفار) أو الموديل..." else "Part # (preserves 0s), model, brand...")
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EnergiaBabyBlue) },
                trailingIcon = {
                    if (uiState.filter.query.isNotBlank()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = EnergiaWhite,
                    unfocusedContainerColor = EnergiaWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("parts_search_input")
            )
            OutlinedButton(
                onClick = { showFilterSheet = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (uiState.filter.activeFilterCount > 0) EnergiaOrange else EnergiaBorder
                ),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("parts_filter_button")
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "Filters", tint = EnergiaNavy)
                if (uiState.filter.activeFilterCount > 0) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${uiState.filter.activeFilterCount}",
                        color = EnergiaOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Active filter chips strip
        if (uiState.filter.activeFilterCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildString {
                        uiState.filter.equipmentCategory?.let { append(it.shortLabel(isArabic)) }
                        uiState.filter.manufacturer?.let {
                            if (isNotEmpty()) append(" • ")
                            append(it)
                        }
                        if (uiState.filter.onlyConfirmedInStock) {
                            if (isNotEmpty()) append(" • ")
                            append("In stock")
                        }
                    }.ifBlank { "${uiState.filter.activeFilterCount} filter(s) active" },
                    style = MaterialTheme.typography.labelMedium,
                    color = EnergiaBabyBlue
                )
                TextButton(onClick = onClearFilters) {
                    Text(if (isArabic) "مسح الفلاتر" else "Clear All", color = EnergiaOrange)
                }
            }
        }

        when (val catalog = uiState.catalogState) {
            is CatalogUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = EnergiaBabyBlue)
                        Spacer(Modifier.height(10.dp))
                        Text(if (isArabic) "جاري مزامنة كتالوج Shopify..." else "Syncing Energia Cooling catalogue...")
                    }
                }
            }

            is CatalogUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(catalog.message, color = StatusErrorRed, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onRefresh) { Text("Retry") }
                    }
                }
            }

            is CatalogUiState.Ready -> {
                if (catalog.filteredParts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = EnergiaBabyBlue,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (isArabic) "لم يتم العثور على قطع مطابقة" else "No matching parts in current catalogue",
                                style = MaterialTheme.typography.titleMedium,
                                color = EnergiaNavy
                            )
                            Text(
                                text = if (isArabic) "يمكننا توريد القطعة عبر باحث الذكاء الاصطناعي أو طلب عرض سعر." else "Use AI Parts Finder with a nameplate photo or request sourcing from our Dubai team.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onClearFilters) {
                                    Text(if (isArabic) "إعادة الضبط" else "Reset Filters")
                                }
                                Button(
                                    onClick = onOpenAiFinder,
                                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange)
                                ) {
                                    Text(if (isArabic) "باحث AI" else "Ask AI Parts Finder")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!catalog.isLiveShopify && !catalog.syncNotice.isNullOrBlank()) {
                            item {
                                TestDataModeBanner(notice = catalog.syncNotice, isArabic = isArabic)
                            }
                        }
                        item {
                            Text(
                                text = if (isArabic) "${catalog.filteredParts.size} قطعة متاحة" else "${catalog.filteredParts.size} parts found",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(catalog.filteredParts, key = { it.id }) { part ->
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
            }
        }
    }

    if (showFilterSheet) {
        val allParts = (uiState.catalogState as? CatalogUiState.Ready)?.allParts.orEmpty()
        PartsFilterBottomSheet(
            current = uiState.filter,
            allParts = allParts,
            isArabic = isArabic,
            onApply = { updated ->
                onUpdateFilter { updated }
                showFilterSheet = false
            },
            onReset = {
                onClearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PartsFilterBottomSheet(
    current: CatalogFilter,
    allParts: List<SparePart>,
    isArabic: Boolean,
    onApply: (CatalogFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(current) }
    var maxPriceText by remember { mutableStateOf(current.maxPriceAed?.toInt()?.toString().orEmpty()) }
    val manufacturers = remember(allParts) { allParts.map { it.manufacturer }.distinct().sorted() }
    val productTypes = remember(allParts) { allParts.map { it.productType }.distinct().sorted() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EnergiaWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "تصفية قطع الغيار" else "Filter Spare Parts",
                    style = MaterialTheme.typography.titleLarge,
                    color = EnergiaNavy
                )
                TextButton(onClick = onReset) { Text(if (isArabic) "مسح" else "Reset", color = EnergiaOrange) }
            }

            // Exact / Partial Part Number preserving leading zeros
            OutlinedTextField(
                value = draft.partNumberFilter,
                onValueChange = { draft = draft.copy(partNumberFilter = it) },
                label = { Text(if (isArabic) "رقم القطعة (يحفظ الأصفار البادئة)" else "Part Number (preserves leading zeros)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Equipment Category
            Text(if (isArabic) "فئة المعدات" else "Equipment Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EquipmentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = draft.equipmentCategory == cat,
                        onClick = {
                            draft = draft.copy(equipmentCategory = if (draft.equipmentCategory == cat) null else cat)
                        },
                        label = { Text(cat.shortLabel(isArabic)) }
                    )
                }
            }

            // Manufacturer
            Text(if (isArabic) "الشركة المصنعة" else "Manufacturer", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                manufacturers.forEach { mfr ->
                    FilterChip(
                        selected = draft.manufacturer == mfr,
                        onClick = {
                            draft = draft.copy(manufacturer = if (draft.manufacturer == mfr) null else mfr)
                        },
                        label = { Text(mfr) }
                    )
                }
            }

            // Product Type
            Text(if (isArabic) "نوع المنتج" else "Product Type", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                productTypes.forEach { pt ->
                    FilterChip(
                        selected = draft.productType == pt,
                        onClick = {
                            draft = draft.copy(productType = if (draft.productType == pt) null else pt)
                        },
                        label = { Text(pt) }
                    )
                }
            }

            // Max Price AED
            OutlinedTextField(
                value = maxPriceText,
                onValueChange = { txt ->
                    val digits = txt.filter { it.isDigit() }
                    maxPriceText = digits
                    draft = draft.copy(maxPriceAed = digits.toDoubleOrNull())
                },
                label = { Text(if (isArabic) "أقصى سعر (درهم إماراتي)" else "Maximum Price (AED)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Confirmed Availability Only
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "المتوفر المؤكد فقط" else "Confirmed in-stock only",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(
                    checked = draft.onlyConfirmedInStock,
                    onCheckedChange = { draft = draft.copy(onlyConfirmedInStock = it) }
                )
            }

            Button(
                onClick = { onApply(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isArabic) "تطبيق الفلاتر" else "Apply Filters")
            }
        }
    }
}

@Composable
fun PartDetailScreen(
    part: SparePart,
    isArabic: Boolean,
    onBack: () -> Unit,
    onAddToCart: () -> Unit,
    onRequestQuotation: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("part_detail_screen")
    ) {
        // Compact Top Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EnergiaWhite)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = EnergiaNavy)
                }
                Text(
                    text = part.partNumber,
                    style = PartNumberTextStyle,
                    color = EnergiaNavy
                )
            }
            IconButton(
                onClick = { ExternalIntents.sharePart(context, part) },
                modifier = Modifier.testTag("detail_share_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share part", tint = EnergiaNavy)
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Genuine Product Photography
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                PartThumbnail(
                    part = part,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .padding(12.dp)
                )
            }

            // Part Identity & Pricing
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = EnergiaBabyBlueContainer, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "P/N: ${part.partNumber}",
                        style = PartNumberTextStyle,
                        color = EnergiaNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${part.manufacturer} • ${part.productType}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = part.localizedName(isArabic),
                style = MaterialTheme.typography.headlineSmall,
                color = EnergiaNavy,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = part.equipmentCategory.label(isArabic),
                style = MaterialTheme.typography.labelLarge,
                color = EnergiaBabyBlue
            )

            // Price or Request Quotation
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EnergiaWhite,
                border = BorderStroke(1.dp, EnergiaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (part.priceAed != null) {
                        Text(
                            text = "AED ${"%.2f".format(part.priceAed)}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = EnergiaNavy,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (isArabic) "السعر حسب الطلب — اطلب عرض سعر" else "Request Quotation",
                            style = MaterialTheme.typography.titleLarge,
                            color = EnergiaOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    // Confirmed Stock ONLY when confirmed
                    if (!part.confirmedStockStatus.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusVerifiedGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(part.confirmedStockStatus, style = MaterialTheme.typography.bodySmall, color = StatusVerifiedGreen)
                        }
                    }
                    // Confirmed Delivery ONLY when confirmed
                    if (!part.confirmedDeliveryInfo.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(part.confirmedDeliveryInfo, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                        }
                    }
                }
            }

            // Primary Actions: Add to Cart + Request Quotation + WhatsApp
            if (part.priceAed != null) {
                Button(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("detail_add_to_cart_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isArabic) "أضف إلى السلة (الدفع عبر Shopify)" else "Add to Cart (Shopify Checkout)")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRequestQuotation,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_request_quote_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isArabic) "طلب عرض سعر" else "Request Quotation")
                }
                OutlinedButton(
                    onClick = {
                        ExternalIntents.openWhatsApp(
                            context = context,
                            productName = part.name,
                            partNumber = part.partNumber
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_whatsapp_button"),
                    border = BorderStroke(1.dp, WhatsAppGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = WhatsAppGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            // Technical Description
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EnergiaWhite,
                border = BorderStroke(1.dp, EnergiaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isArabic) "الوصف الفني" else "Technical Description",
                        style = MaterialTheme.typography.titleSmall,
                        color = EnergiaNavy
                    )
                    Text(
                        text = part.localizedDescription(isArabic),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Verified Compatible Equipment ONLY when verified
            if (part.compatibleEquipment.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EnergiaWhite,
                    border = BorderStroke(1.dp, EnergiaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "المعدات المتوافقة (معتمدة)" else "Verified Compatible Equipment",
                            style = MaterialTheme.typography.titleSmall,
                            color = EnergiaNavy
                        )
                        part.compatibleEquipment.forEach { eq ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(eq, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartBottomSheet(
    cart: CartState,
    isArabic: Boolean,
    onUpdateQty: (String, Int) -> Unit,
    onApplyDiscount: (String) -> Unit,
    onCheckout: () -> Unit,
    onDismiss: () -> Unit
) {
    var promoInput by remember { mutableStateOf(cart.discountCode) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isArabic) "سلة التسوق (${cart.itemCount})" else "Your Cart (${cart.itemCount})",
                style = MaterialTheme.typography.titleLarge,
                color = EnergiaNavy
            )
            if (cart.items.isEmpty()) {
                Text(
                    text = if (isArabic) "السلة فارغة. أضف قطع غيار متوفرة أو اطلب عرض سعر." else "Your cart is empty. Add available parts to proceed to Shopify Checkout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cart.items, key = { it.part.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EnergiaBorder),
                            color = EnergiaWhite
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.part.partNumber, style = PartNumberTextStyle, color = EnergiaBabyBlue)
                                    Text(item.part.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    Text(
                                        text = "AED ${"%.2f".format(item.lineTotalAed)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EnergiaNavy
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateQty(item.part.id, -1) }) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                                    }
                                    Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = { onUpdateQty(item.part.id, 1) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                                    }
                                }
                            }
                        }
                    }
                }

                // Discount code
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it },
                        label = { Text(if (isArabic) "رمز الخصم (مثل COOL5)" else "Discount Code (e.g. COOL5)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onApplyDiscount(promoInput) },
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Text(if (isArabic) "تطبيق" else "Apply")
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isArabic) "الإجمالي التقديري" else "Estimated Total", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "AED ${"%.2f".format(cart.totalAed)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = EnergiaNavy
                    )
                }

                if (!cart.checkoutError.isNullOrBlank()) {
                    Text(cart.checkoutError, color = StatusErrorRed, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = onCheckout,
                    enabled = !cart.isCheckingOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shopify_checkout_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (cart.isCheckingOut) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = EnergiaWhite, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "إتمام الدفع عبر Shopify" else "Proceed to Shopify Checkout")
                    }
                }
            }
        }
    }
}
