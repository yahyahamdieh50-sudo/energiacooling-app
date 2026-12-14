package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.EnergiaAuthHelper
import com.example.data.model.SparePart
import com.example.data.security.ExternalIntents
import com.example.data.security.configureAppCheck
import com.example.ui.components.AiCustomerSupportSheet
import com.example.ui.components.EnergiaTopHeaderBar
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AiPartsFinderScreen
import com.example.ui.screens.CartBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PartDetailScreen
import com.example.ui.screens.PartsCatalogScreen
import com.example.ui.screens.RequestsScreen
import com.example.ui.theme.EnergiaBabyBlue
import com.example.ui.theme.EnergiaBabyBlueContainer
import com.example.ui.theme.EnergiaNavy
import com.example.ui.theme.EnergiaWhite
import com.example.ui.theme.EnergiaCoolingTheme
import com.example.viewmodel.EnergiaAppViewModel
import com.example.viewmodel.OwnerDashboardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class BottomNavTab(
    val route: String,
    val labelEn: String,
    val labelAr: String,
    val icon: ImageVector
) {
    HOME("home", "Home", "الرئيسية", Icons.Default.Home),
    PARTS("parts", "Parts", "القطع", Icons.Default.Build),
    AI_FINDER("ai_finder", "AI Finder", "الباحث AI", Icons.Default.AutoAwesome),
    REQUESTS("requests", "Requests", "الطلبات", Icons.Default.Description),
    ACCOUNT("account", "Account", "حسابي", Icons.Default.Person);

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure Firebase App Check with launch intent before any UI or Firebase call
        configureAppCheck(this, intent)
        ExternalIntents.ensureNotificationChannel(this)
        enableEdgeToEdge()

        val initialDeepLinkPart = extractDeepLinkPartHint(intent)

        setContent {
            EnergiaCoolingAppRoot(initialDeepLinkPart = initialDeepLinkPart)
        }
    }

    private fun extractDeepLinkPartHint(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val path = data.lastPathSegment?.takeIf { it.isNotBlank() }
        return data.getQueryParameter("part") ?: path
    }
}

@Composable
fun EnergiaCoolingAppRoot(initialDeepLinkPart: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appViewModel: EnergiaAppViewModel = viewModel(
        factory = remember(context) { EnergiaAppViewModel.Factory(context) }
    )
    val uiState by appViewModel.uiState.collectAsStateWithLifecycle()

    // Listen to FirebaseAuth changes & run silent startup auto-sign-in
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            appViewModel.onUserAuthChanged(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        EnergiaAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user -> appViewModel.onUserAuthChanged(user) },
            onUnauthenticated = { /* Customers can browse freely */ }
        )
    }

    var currentTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var selectedPartDetail by remember { mutableStateOf<SparePart?>(null) }
    var openRequestsOnForm by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var showOwnerDashboard by remember { mutableStateOf(false) }

    // Resolve deep links to a specific part number / handle
    LaunchedEffect(initialDeepLinkPart, uiState.catalogState) {
        if (!initialDeepLinkPart.isNullOrBlank()) {
            appViewModel.findPartByNumber(initialDeepLinkPart)?.let { matched ->
                selectedPartDetail = matched
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            appViewModel.clearSnackbar()
        }
    }

    // Enforce BackHandler for sub-screens / overlays
    BackHandler(enabled = showOwnerDashboard) { showOwnerDashboard = false }
    BackHandler(enabled = selectedPartDetail != null && !showOwnerDashboard) { selectedPartDetail = null }

    EnergiaCoolingTheme(isArabic = uiState.isArabic) {
        if (showOwnerDashboard && uiState.isVerifiedOwner && uiState.currentUser != null) {
            val ownerUid = uiState.currentUser!!.uid
            key(ownerUid) {
                val ownerVm: OwnerDashboardViewModel = viewModel(
                    key = "owner_$ownerUid",
                    factory = remember(context) { OwnerDashboardViewModel.Factory(context) }
                )
                val ownerState by ownerVm.uiState.collectAsStateWithLifecycle()
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        OwnerDashboardScreen(
                            uiState = ownerState,
                            onBack = { showOwnerDashboard = false },
                            onUpdateEnquiry = { req, status, approveAi, price, notes ->
                                ownerVm.updateEnquiry(req, status, approveAi, price, notes)
                            },
                            onCreateWorkflowItem = { kind, title, detail, pn ->
                                ownerVm.logOwnerWorkflow(kind, title, detail, pn)
                            },
                            onResolveWorkflowItem = { item, newState ->
                                ownerVm.updateWorkflowState(item, newState)
                            },
                            onDismissBanner = ownerVm::dismissBanner
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val unreadNotifs = uiState.notifications.count { !it.read }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (selectedPartDetail == null) {
                            EnergiaTopHeaderBar(
                                isArabic = uiState.isArabic,
                                cartCount = uiState.cart.itemCount,
                                unreadNotifications = unreadNotifs,
                                onOpenCart = { showCartSheet = true },
                                onOpenSupport = { showSupportSheet = true }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen && selectedPartDetail == null) {
                            NavigationBar(
                                containerColor = EnergiaWhite,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                BottomNavTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = {
                                            openRequestsOnForm = false
                                            currentTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label(uiState.isArabic)) },
                                        label = { Text(tab.label(uiState.isArabic), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EnergiaNavy,
                                            selectedTextColor = EnergiaNavy,
                                            indicatorColor = EnergiaBabyBlueContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen && selectedPartDetail == null) {
                            NavigationRail(containerColor = EnergiaWhite) {
                                BottomNavTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = {
                                            openRequestsOnForm = false
                                            currentTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label(uiState.isArabic)) },
                                        label = { Text(tab.label(uiState.isArabic)) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 900.dp)
                            ) {
                                val activeDetail = selectedPartDetail
                                if (activeDetail != null) {
                                    PartDetailScreen(
                                        part = activeDetail,
                                        isArabic = uiState.isArabic,
                                        onBack = { selectedPartDetail = null },
                                        onAddToCart = {
                                            appViewModel.addToCart(activeDetail)
                                            showCartSheet = true
                                        },
                                        onRequestQuotation = {
                                            appViewModel.prepareQuotationFromPart(activeDetail)
                                            selectedPartDetail = null
                                            openRequestsOnForm = true
                                            currentTab = BottomNavTab.REQUESTS
                                        }
                                    )
                                } else {
                                    when (currentTab) {
                                        BottomNavTab.HOME -> HomeScreen(
                                            uiState = uiState,
                                            onSearchSubmitted = { query ->
                                                appViewModel.updateFilter { it.copy(query = query) }
                                                currentTab = BottomNavTab.PARTS
                                            },
                                            onCategorySelected = { category ->
                                                appViewModel.updateFilter { it.copy(equipmentCategory = category, query = "") }
                                                currentTab = BottomNavTab.PARTS
                                            },
                                            onOpenAiFinder = { currentTab = BottomNavTab.AI_FINDER },
                                            onOpenRequestQuote = {
                                                openRequestsOnForm = true
                                                currentTab = BottomNavTab.REQUESTS
                                            },
                                            onOpenPartDetail = { part ->
                                                appViewModel.recordPartViewed(part.id)
                                                selectedPartDetail = part
                                            },
                                            onAddToCart = { appViewModel.addToCart(it) },
                                            onQuotePart = { part ->
                                                appViewModel.prepareQuotationFromPart(part)
                                                openRequestsOnForm = true
                                                currentTab = BottomNavTab.REQUESTS
                                            },
                                            onToggleFavourite = appViewModel::toggleFavourite,
                                            onBrowseAllParts = { currentTab = BottomNavTab.PARTS }
                                        )

                                        BottomNavTab.PARTS -> PartsCatalogScreen(
                                            uiState = uiState,
                                            onUpdateFilter = appViewModel::updateFilter,
                                            onClearFilters = appViewModel::clearFilters,
                                            onRefresh = appViewModel::refreshCatalog,
                                            onOpenPartDetail = { part ->
                                                appViewModel.recordPartViewed(part.id)
                                                selectedPartDetail = part
                                            },
                                            onAddToCart = { appViewModel.addToCart(it) },
                                            onQuotePart = { part ->
                                                appViewModel.prepareQuotationFromPart(part)
                                                openRequestsOnForm = true
                                                currentTab = BottomNavTab.REQUESTS
                                            },
                                            onToggleFavourite = appViewModel::toggleFavourite,
                                            onOpenAiFinder = { currentTab = BottomNavTab.AI_FINDER }
                                        )

                                        BottomNavTab.AI_FINDER -> AiPartsFinderScreen(
                                            uiState = uiState,
                                            onAddPhotoUri = { uri -> appViewModel.addPhotoAttachment(context, uri) },
                                            onAddCameraBitmap = { bmp -> appViewModel.addCapturedBitmap(bmp) },
                                            onRemovePhoto = appViewModel::removePhotoAttachment,
                                            onRunAiFinder = appViewModel::runAiPartsFinder,
                                            onRequestFromAiResult = { result ->
                                                appViewModel.prepareQuotationFromAiResult(result)
                                                openRequestsOnForm = true
                                                currentTab = BottomNavTab.REQUESTS
                                            },
                                            onRequestFromFaultComponent = { draft ->
                                                appViewModel.prepareQuotationDraft(draft)
                                                openRequestsOnForm = true
                                                currentTab = BottomNavTab.REQUESTS
                                            },
                                            onOpenPartDetail = { part ->
                                                appViewModel.recordPartViewed(part.id)
                                                selectedPartDetail = part
                                            },
                                            findPartByNumber = appViewModel::findPartByNumber
                                        )

                                        BottomNavTab.REQUESTS -> RequestsScreen(
                                            uiState = uiState,
                                            initialShowForm = openRequestsOnForm,
                                            onSignedIn = { user -> appViewModel.onUserAuthChanged(user) },
                                            onSubmitQuotation = appViewModel::submitQuotation,
                                            onApproveQuotation = appViewModel::approveQuotation
                                        )

                                        BottomNavTab.ACCOUNT -> AccountScreen(
                                            uiState = uiState,
                                            onSignedIn = { user -> appViewModel.onUserAuthChanged(user) },
                                            onSignedOut = {
                                                showOwnerDashboard = false
                                                appViewModel.onUserAuthChanged(null)
                                            },
                                            onLanguageSelected = appViewModel::setLanguage,
                                            onSaveProfile = appViewModel::saveCustomerProfileDetails,
                                            onUpdateNotificationPrefs = appViewModel::updateNotificationPrefs,
                                            onMarkNotificationRead = appViewModel::markNotificationRead,
                                            onAttachDocument = { uri -> appViewModel.attachSupportingDocument(context, uri) },
                                            onOpenPartDetail = { part ->
                                                appViewModel.recordPartViewed(part.id)
                                                selectedPartDetail = part
                                            },
                                            onSearchRecent = { term ->
                                                appViewModel.updateFilter { it.copy(query = term) }
                                                currentTab = BottomNavTab.PARTS
                                            },
                                            onOpenSupportChat = { showSupportSheet = true },
                                            onOpenOwnerDashboard = {
                                                if (uiState.isVerifiedOwner) showOwnerDashboard = true
                                            },
                                            onDeleteAccount = {
                                                appViewModel.deleteAccount {
                                                    showOwnerDashboard = false
                                                    currentTab = BottomNavTab.HOME
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCartSheet) {
            CartBottomSheet(
                cart = uiState.cart,
                isArabic = uiState.isArabic,
                onUpdateQty = appViewModel::updateCartQuantity,
                onApplyDiscount = appViewModel::applyDiscountCode,
                onCheckout = { appViewModel.launchShopifyCheckout(context) },
                onDismiss = { showCartSheet = false }
            )
        }

        if (showSupportSheet) {
            AiCustomerSupportSheet(
                messages = uiState.supportMessages,
                isTyping = uiState.isSupportTyping,
                isArabic = uiState.isArabic,
                onSendMessage = appViewModel::sendSupportMessage,
                onDismiss = { showSupportSheet = false }
            )
        }
    }
}
