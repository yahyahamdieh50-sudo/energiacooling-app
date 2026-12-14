package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.EnergiaAuthHelper
import com.example.data.model.SparePart
import com.example.data.security.ExternalIntents
import com.example.ui.components.GoogleSignInCard
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaBorder
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaOrange
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.PartNumberTextStyle
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.EnergiaMainUiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun AccountScreen(
    uiState: EnergiaMainUiState,
    onSignedIn: (FirebaseUser) -> Unit,
    onSignedOut: () -> Unit,
    onLanguageSelected: (String) -> Unit,
    onSaveProfile: (String, String, String, String, String) -> Unit,
    onUpdateNotificationPrefs: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onAttachDocument: (android.net.Uri) -> Unit,
    onOpenPartDetail: (SparePart) -> Unit,
    onSearchRecent: (String) -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isArabic = uiState.isArabic

    var fullName by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.fullName ?: uiState.currentUser?.displayName ?: uiState.localPrefs.cachedName)
    }
    var phone by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.phone ?: uiState.localPrefs.cachedPhone)
    }
    var email by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.email ?: uiState.currentUser?.email ?: uiState.localPrefs.cachedEmail)
    }
    var company by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.company ?: uiState.localPrefs.cachedCompany)
    }
    var deliveryLocation by remember(uiState.userProfile, uiState.localPrefs) {
        mutableStateOf(uiState.userProfile?.deliveryLocation ?: uiState.localPrefs.cachedDeliveryLocation)
    }

    var showDeleteDialog by remember { mutableStateOf(false) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachDocument(uri)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val allParts = (uiState.catalogState as? CatalogUiState.Ready)?.allParts.orEmpty()
    val favIds = uiState.userProfile?.favouritePartIds ?: uiState.localPrefs.localFavouriteIds
    val favParts = remember(allParts, favIds) { allParts.filter { it.id in favIds } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("account_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Authentication Card or Signed-In Account Header
        item {
            if (uiState.currentUser == null) {
                GoogleSignInCard(
                    title = if (isArabic) "حساب عملاء إنيرجيا كولينج" else "Energia Cooling Account",
                    subtitle = if (isArabic) "سجّل الدخول بحساب Google لمزامنة عروض الأسعار والمفضلة." else "Sign in with Google to sync company details, quotations, favourites, and deliveries.",
                    onSignedIn = onSignedIn
                )
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EnergiaNavy)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.userProfile?.fullName?.ifBlank { null }
                                    ?: uiState.currentUser.displayName
                                    ?: "Energia Customer",
                                style = MaterialTheme.typography.titleLarge,
                                color = EnergiaWhite
                            )
                            Text(
                                text = uiState.currentUser.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = EnergiaBabyBlueContainer
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                EnergiaAuthHelper.signOut(credentialManager, scope) {
                                    onSignedOut()
                                }
                            },
                            border = BorderStroke(1.dp, EnergiaWhite.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = EnergiaWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "خروج" else "Sign Out", color = EnergiaWhite)
                        }
                    }
                }
            }
        }

        // PRIVATE OWNER DASHBOARD ENTRY — Strictly visible ONLY for verified Energia Cooling owners
        if (uiState.isVerifiedOwner) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenOwnerDashboard)
                        .testTag("owner_dashboard_entry_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                    border = BorderStroke(2.dp, EnergiaOrange)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EnergiaOrange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = EnergiaOrange)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private Owner Dashboard",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EnergiaNavy
                            )
                            Text(
                                text = "Role-verified access • Enquiries, AI match approvals, quotes, analytics & audit log",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenOwnerDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = EnergiaOrange),
                            modifier = Modifier.testTag("open_owner_dashboard_button")
                        ) {
                            Text("Open")
                        }
                    }
                }
            }
        }

        // Language & Full RTL Switcher
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = EnergiaBabyBlue)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isArabic) "اللغة (اتجاه RTL كامل)" else "Language (Full Arabic RTL)",
                                style = MaterialTheme.typography.titleSmall,
                                color = EnergiaNavy
                            )
                            Text(
                                text = if (isArabic) "العربية" else "English",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onLanguageSelected("en") },
                            border = BorderStroke(1.dp, if (!isArabic) EnergiaBabyBlue else EnergiaBorder),
                            modifier = Modifier.testTag("lang_en_button")
                        ) {
                            Text("EN", fontWeight = if (!isArabic) FontWeight.Bold else FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = { onLanguageSelected("ar") },
                            border = BorderStroke(1.dp, if (isArabic) EnergiaOrange else EnergiaBorder),
                            modifier = Modifier.testTag("lang_ar_button")
                        ) {
                            Text("عربي", fontWeight = if (isArabic) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // Saved Contact & Company Details
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "بيانات الاتصال والشركة المحفوظة" else "Saved Contact & Company Details",
                        style = MaterialTheme.typography.titleSmall,
                        color = EnergiaNavy
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(if (isArabic) "الاسم الكامل" else "Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (isArabic) "الهاتف / واتساب" else "Phone / WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text(if (isArabic) "اسم الشركة" else "Company") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = deliveryLocation,
                        onValueChange = { deliveryLocation = it },
                        label = { Text(if (isArabic) "موقع التوصيل الافتراضي" else "Default UAE Delivery Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveProfile(fullName, phone, email, company, deliveryLocation) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_profile_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isArabic) "حفظ البيانات بشكل مشفر" else "Save Details")
                    }
                }
            }
        }

        // Notifications Feed & Preferences
        item {
            val prof = uiState.userProfile
            var nQuotes by remember(prof) { mutableStateOf(prof?.notifyQuotations ?: true) }
            var nOrders by remember(prof) { mutableStateOf(prof?.notifyOrders ?: true) }
            var nShip by remember(prof) { mutableStateOf(prof?.notifyShipping ?: true) }
            var nReplies by remember(prof) { mutableStateOf(prof?.notifyReplies ?: true) }
            var nPromos by remember(prof, uiState.localPrefs) {
                mutableStateOf(prof?.notifyPromotions ?: uiState.localPrefs.notifyPromotions)
            }

            Card(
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = EnergiaBabyBlue)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "تفضيلات الإشعارات" else "Notification Preferences",
                                style = MaterialTheme.typography.titleSmall,
                                color = EnergiaNavy
                            )
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            TextButton(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Enable Push")
                            }
                        }
                    }

                    PrefToggleRow("Quotation & part-found updates", nQuotes) {
                        nQuotes = it
                        onUpdateNotificationPrefs(nQuotes, nOrders, nShip, nReplies, nPromos)
                    }
                    PrefToggleRow("Order & payment confirmations", nOrders) {
                        nOrders = it
                        onUpdateNotificationPrefs(nQuotes, nOrders, nShip, nReplies, nPromos)
                    }
                    PrefToggleRow("Shipping & delivery updates", nShip) {
                        nShip = it
                        onUpdateNotificationPrefs(nQuotes, nOrders, nShip, nReplies, nPromos)
                    }
                    PrefToggleRow("Replies from Energia Cooling", nReplies) {
                        nReplies = it
                        onUpdateNotificationPrefs(nQuotes, nOrders, nShip, nReplies, nPromos)
                    }
                    PrefToggleRow("Approved promotions (consent)", nPromos) {
                        nPromos = it
                        onUpdateNotificationPrefs(nQuotes, nOrders, nShip, nReplies, nPromos)
                    }

                    if (uiState.notifications.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) "أحدث التنبيهات" else "Recent Notifications",
                            style = MaterialTheme.typography.labelLarge,
                            color = EnergiaNavy
                        )
                        uiState.notifications.take(4).forEach { notif ->
                            Surface(
                                color = if (notif.read) EnergiaWhite else EnergiaBabyBlueContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, EnergiaBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMarkNotificationRead(notif.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.labelLarge, color = EnergiaNavy)
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favourites & Recent Searches & Supporting Documents
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EnergiaWhite),
                border = BorderStroke(1.dp, EnergiaBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = EnergiaOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "القطع المفضلة (${favParts.size})" else "Saved Favourites (${favParts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = EnergiaNavy
                        )
                    }
                    if (favParts.isEmpty()) {
                        Text("Tap the heart icon on any part to bookmark it here.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        favParts.forEach { part ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPartDetail(part) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(part.partNumber, style = PartNumberTextStyle, color = EnergiaBabyBlue)
                                Text(part.localizedName(isArabic), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1)
                            }
                        }
                    }

                    if (uiState.localPrefs.recentSearches.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, tint = EnergiaBabyBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "عمليات البحث الأخيرة" else "Recently Searched Parts", style = MaterialTheme.typography.titleSmall)
                        }
                        uiState.localPrefs.recentSearches.take(5).forEach { term ->
                            TextButton(onClick = { onSearchRecent(term) }) {
                                Text(term, style = PartNumberTextStyle, color = EnergiaNavy)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { docPickerLauncher.launch(arrayOf("application/pdf", "image/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("upload_document_button"),
                        border = BorderStroke(1.dp, EnergiaBabyBlue)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = EnergiaBabyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "رفع مستندات إضافية (PDF / صور)" else "Upload Additional Documents (PDF / Image)")
                    }
                    val docs = uiState.userProfile?.documentNotes.orEmpty()
                    if (docs.isNotEmpty()) {
                        Text("Uploaded: ${docs.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = EnergiaNavy)
                    }
                }
            }
        }

        // Customer Support & Account Deletion Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenSupportChat,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergiaNavy)
                ) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "دعم AI" else "AI Support")
                }
                OutlinedButton(
                    onClick = { ExternalIntents.openWhatsApp(context) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = WhatsAppGreen)
                }
            }
        }

        if (uiState.currentUser != null) {
            item {
                Surface(
                    color = StatusErrorContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "حذف الحساب والخصوصية" else "Privacy & Account Deletion",
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusErrorRed
                            )
                            Text(
                                text = if (isArabic) "إزالة بيانات حسابك وطلباتك نهائياً." else "Permanently remove your profile, quotations, and encrypted local data.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EnergiaNavy
                            )
                        }
                        TextButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("delete_account_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusErrorRed)
                            Text(if (isArabic) "حذف" else "Delete", color = StatusErrorRed)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(if (isArabic) "تأكيد حذف الحساب" else "Delete Energia Cooling Account?") },
            text = {
                Text(
                    if (isArabic) "سيؤدي هذا إلى حذف ملفك الشخصي وطلبات عروض الأسعار والإشعارات والبيانات المحلية نهائياً."
                    else "This permanently deletes your Firestore profile, quotation requests, notifications, encrypted local preferences, and Firebase Auth account."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorRed)
                ) {
                    Text(if (isArabic) "حذف نهائي" else "Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = EnergiaNavy, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
