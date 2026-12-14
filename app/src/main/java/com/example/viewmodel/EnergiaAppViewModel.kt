package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FirebaseAiRepository
import com.example.data.firebase.EnergiaAuthHelper
import com.example.data.firebase.FirestoreWorkflowRepository
import com.example.data.model.AiMatchStatus
import com.example.data.model.AiPartsFinderResult
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.CustomerNotification
import com.example.data.model.EquipmentCategory
import com.example.data.model.PromotionBanner
import com.example.data.model.QuotationDraft
import com.example.data.model.QuotationRequest
import com.example.data.model.ShopifyOrderSummary
import com.example.data.model.SparePart
import com.example.data.model.SupportChatMessage
import com.example.data.model.UserProfile
import com.example.data.security.EncryptedLocalStorage
import com.example.data.security.ExternalIntents
import com.example.data.security.FileValidationResult
import com.example.data.security.LocalCustomerPrefs
import com.example.data.security.RateLimitDecision
import com.example.data.security.SlidingWindowRateLimiter
import com.example.data.security.UploadFileValidator
import com.example.data.security.ValidatedPhotoUpload
import com.example.data.shopify.CatalogFilter
import com.example.data.shopify.CatalogRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CatalogUiState {
    data object Loading : CatalogUiState
    data class Ready(
        val allParts: List<SparePart>,
        val filteredParts: List<SparePart>,
        val isLiveShopify: Boolean,
        val syncNotice: String?
    ) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

sealed interface AiFinderUiState {
    data object Idle : AiFinderUiState
    data object Analyzing : AiFinderUiState
    data class Success(val result: AiPartsFinderResult) : AiFinderUiState
    data class Error(val message: String) : AiFinderUiState
}

data class EnergiaMainUiState(
    val currentUser: FirebaseUser? = null,
    val isVerifiedOwner: Boolean = false,
    val isArabic: Boolean = false,
    val localPrefs: LocalCustomerPrefs = LocalCustomerPrefs(),
    val userProfile: UserProfile? = null,
    val catalogState: CatalogUiState = CatalogUiState.Loading,
    val filter: CatalogFilter = CatalogFilter(),
    val promotions: List<PromotionBanner> = emptyList(),
    val orders: List<ShopifyOrderSummary> = emptyList(),
    val cart: CartState = CartState(),
    val quotations: List<QuotationRequest> = emptyList(),
    val quotationsError: String? = null,
    val notifications: List<CustomerNotification> = emptyList(),
    val quotationDraft: QuotationDraft = QuotationDraft(),
    val isSubmittingQuote: Boolean = false,
    val lastSubmittedQuote: QuotationRequest? = null,
    val aiFinderState: AiFinderUiState = AiFinderUiState.Idle,
    val attachedPhotos: List<ValidatedPhotoUpload> = emptyList(),
    val supportMessages: List<SupportChatMessage> = listOf(
        SupportChatMessage(
            id = "welcome",
            fromUser = false,
            text = "Welcome to Energia Cooling Support. Ask about HVAC spare parts, quotation status, or technical sourcing — I will transfer you to a human specialist whenever needed."
        )
    ),
    val isSupportTyping: Boolean = false,
    val snackbarMessage: String? = null
)

class EnergiaAppViewModel(
    private val appContext: Context,
    private val catalogRepo: CatalogRepository,
    private val firestoreRepo: FirestoreWorkflowRepository,
    private val aiRepo: FirebaseAiRepository,
    private val encryptedStorage: EncryptedLocalStorage
) : ViewModel() {

    companion object {
        private const val TAG = "EnergiaAppVM"
    }

    private val _uiState = MutableStateFlow(
        EnergiaMainUiState(
            currentUser = Firebase.auth.currentUser,
            isVerifiedOwner = EnergiaAuthHelper.isVerifiedOwnerEmail(Firebase.auth.currentUser),
            promotions = catalogRepo.getPromotions(),
            orders = catalogRepo.getSampleOrders()
        )
    )
    val uiState: StateFlow<EnergiaMainUiState> = _uiState.asStateFlow()

    private val aiRateLimiter = SlidingWindowRateLimiter(maxRequests = 6, windowMillis = 60_000L)
    private val uploadRateLimiter = SlidingWindowRateLimiter(maxRequests = 10, windowMillis = 60_000L)

    private var profileJob: Job? = null
    private var quotesJob: Job? = null
    private var notifJob: Job? = null

    init {
        observeLocalPrefs()
        refreshCatalog()
        Firebase.auth.currentUser?.let { onUserAuthChanged(it) }
    }

    private fun observeLocalPrefs() {
        viewModelScope.launch {
            encryptedStorage.prefsFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        localPrefs = prefs,
                        isArabic = prefs.languageCode == "ar"
                    )
                }
            }
        }
    }

    fun onUserAuthChanged(user: FirebaseUser?) {
        profileJob?.cancel()
        quotesJob?.cancel()
        notifJob?.cancel()

        val initialOwner = EnergiaAuthHelper.isVerifiedOwnerEmail(user)
        _uiState.update {
            it.copy(
                currentUser = user,
                isVerifiedOwner = initialOwner,
                userProfile = if (user == null) null else it.userProfile,
                quotations = if (user == null) emptyList() else it.quotations,
                notifications = if (user == null) emptyList() else it.notifications
            )
        }

        if (user != null) {
            viewModelScope.launch {
                val verified = firestoreRepo.verifyOwnerRole()
                _uiState.update { it.copy(isVerifiedOwner = verified) }
            }
            startAuthenticatedListeners(user)
        }
    }

    private fun startAuthenticatedListeners(user: FirebaseUser) {
        val uid = user.uid
        profileJob = viewModelScope.launch {
            firestoreRepo.observeUserProfile(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.e(TAG, "Profile stream error", fsError ?: error)
                }
                .collect { profile ->
                    if (profile == null) {
                        // Bootstrap initial profile document cleanly from Google Sign-In info
                        val local = _uiState.value.localPrefs
                        val seed = UserProfile(
                            userId = uid,
                            fullName = user.displayName ?: local.cachedName.ifBlank { "Energia Customer" },
                            email = user.email ?: local.cachedEmail,
                            phone = local.cachedPhone,
                            company = local.cachedCompany,
                            deliveryLocation = local.cachedDeliveryLocation,
                            language = local.languageCode,
                            favouritePartIds = local.localFavouriteIds,
                            recentSearches = local.recentSearches,
                            recentPartIds = local.recentlyViewedIds
                        )
                        firestoreRepo.upsertUserProfile(seed)
                    } else {
                        _uiState.update {
                            it.copy(
                                userProfile = profile,
                                isArabic = profile.language == "ar"
                            )
                        }
                        encryptedStorage.updateEncrypted { local ->
                            local.copy(
                                languageCode = profile.language,
                                cachedName = profile.fullName,
                                cachedPhone = profile.phone,
                                cachedEmail = profile.email,
                                cachedCompany = profile.company,
                                cachedDeliveryLocation = profile.deliveryLocation,
                                localFavouriteIds = profile.favouritePartIds
                            )
                        }
                    }
                }
        }

        quotesJob = viewModelScope.launch {
            firestoreRepo.observeCustomerQuotations(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    _uiState.update {
                        it.copy(quotationsError = root.message ?: "Could not load quotation requests.")
                    }
                }
                .collect { list ->
                    _uiState.update { it.copy(quotations = list, quotationsError = null) }
                }
        }

        notifJob = viewModelScope.launch {
            firestoreRepo.observeCustomerNotifications(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.e(TAG, "Notifications stream error", fsError ?: error)
                }
                .collect { list ->
                    _uiState.update { it.copy(notifications = list) }
                }
        }
    }

    // --- Language & RTL ---

    fun setLanguage(languageCode: String) {
        val normalized = if (languageCode == "ar") "ar" else "en"
        viewModelScope.launch {
            encryptedStorage.saveLanguage(normalized)
            val currentProfile = _uiState.value.userProfile
            if (currentProfile != null && _uiState.value.currentUser != null) {
                firestoreRepo.upsertUserProfile(currentProfile.copy(language = normalized))
            }
        }
    }

    // --- Catalogue, Search & Filters ---

    fun refreshCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(catalogState = CatalogUiState.Loading) }
            try {
                val sync = catalogRepo.loadCatalog()
                val filtered = catalogRepo.filterParts(sync.parts, _uiState.value.filter)
                _uiState.update {
                    it.copy(
                        catalogState = CatalogUiState.Ready(
                            allParts = sync.parts,
                            filteredParts = filtered,
                            isLiveShopify = sync.isLiveShopify,
                            syncNotice = sync.syncNotice
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(catalogState = CatalogUiState.Error(e.localizedMessage ?: "Failed to load catalogue."))
                }
            }
        }
    }

    fun updateFilter(transform: (CatalogFilter) -> CatalogFilter) {
        val updatedFilter = transform(_uiState.value.filter)
        _uiState.update { state ->
            val currentCatalog = state.catalogState
            val updatedCatalog = if (currentCatalog is CatalogUiState.Ready) {
                currentCatalog.copy(filteredParts = catalogRepo.filterParts(currentCatalog.allParts, updatedFilter))
            } else currentCatalog
            state.copy(filter = updatedFilter, catalogState = updatedCatalog)
        }
        val query = updatedFilter.query.trim()
        if (query.length >= 3) {
            recordRecentSearch(query)
        }
    }

    fun clearFilters() {
        updateFilter { CatalogFilter() }
    }

    fun recordPartViewed(partId: String) {
        viewModelScope.launch {
            encryptedStorage.updateEncrypted { prefs ->
                val updated = (listOf(partId) + prefs.recentlyViewedIds.filterNot { it == partId }).take(15)
                prefs.copy(recentlyViewedIds = updated)
            }
        }
    }

    private fun recordRecentSearch(term: String) {
        viewModelScope.launch {
            encryptedStorage.updateEncrypted { prefs ->
                val updated = (listOf(term) + prefs.recentSearches.filterNot { it.equals(term, true) }).take(12)
                prefs.copy(recentSearches = updated)
            }
        }
    }

    fun toggleFavourite(partId: String) {
        viewModelScope.launch {
            val currentFavs = _uiState.value.userProfile?.favouritePartIds
                ?: _uiState.value.localPrefs.localFavouriteIds
            val updatedFavs = if (partId in currentFavs) currentFavs - partId else (listOf(partId) + currentFavs).take(50)

            encryptedStorage.updateEncrypted { it.copy(localFavouriteIds = updatedFavs) }
            val profile = _uiState.value.userProfile
            if (profile != null && _uiState.value.currentUser != null) {
                firestoreRepo.upsertUserProfile(profile.copy(favouritePartIds = updatedFavs))
            }
        }
    }

    fun getAllParts(): List<SparePart> =
        (_uiState.value.catalogState as? CatalogUiState.Ready)?.allParts.orEmpty()

    fun findPartById(partId: String): SparePart? =
        getAllParts().firstOrNull { it.id == partId }

    fun findPartByNumber(partNumber: String): SparePart? =
        catalogRepo.findByExactOrPartialPartNumber(getAllParts(), partNumber)

    // --- Cart & Shopify Checkout ---

    fun addToCart(part: SparePart, quantity: Int = 1) {
        if (part.priceAed == null) {
            showSnackbar("Price is on request — use Request Quotation for ${part.partNumber}.")
            return
        }
        _uiState.update { state ->
            val items = state.cart.items.toMutableList()
            val idx = items.indexOfFirst { it.part.id == part.id }
            if (idx >= 0) {
                val existing = items[idx]
                items[idx] = existing.copy(quantity = (existing.quantity + quantity).coerceAtMost(99))
            } else {
                items.add(CartItem(part, quantity.coerceIn(1, 99)))
            }
            state.copy(
                cart = state.cart.copy(items = items, checkoutError = null),
                snackbarMessage = "Added ${part.partNumber} to cart"
            )
        }
    }

    fun updateCartQuantity(partId: String, delta: Int) {
        _uiState.update { state ->
            val items = state.cart.items.mapNotNull { item ->
                if (item.part.id != partId) item
                else {
                    val newQty = item.quantity + delta
                    if (newQty <= 0) null else item.copy(quantity = newQty.coerceAtMost(99))
                }
            }
            state.copy(cart = state.cart.copy(items = items))
        }
    }

    fun applyDiscountCode(code: String) {
        val clean = code.trim().uppercase()
        val pct = if (clean == "COOL5") 5.0 else 0.0
        _uiState.update {
            it.copy(
                cart = it.cart.copy(discountCode = clean, discountPercent = pct),
                snackbarMessage = if (pct > 0) "Code $clean applied (5% off)" else "Code saved — validated at Shopify Checkout"
            )
        }
    }

    fun launchShopifyCheckout(context: Context) {
        val cart = _uiState.value.cart
        if (cart.items.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(cart = it.cart.copy(isCheckingOut = true, checkoutError = null)) }
            val result = catalogRepo.createCheckoutUrl(cart.items, cart.discountCode.takeIf { it.isNotBlank() })
            result.fold(
                onSuccess = { url ->
                    val opened = ExternalIntents.openShopifyCheckout(context, url)
                    _uiState.update {
                        it.copy(
                            cart = it.cart.copy(isCheckingOut = false, checkoutUrl = url),
                            snackbarMessage = if (opened) "Opening secure Shopify Checkout..." else "Checkout URL ready: $url"
                        )
                    }
                    ExternalIntents.postLocalStatusNotification(
                        context = appContext,
                        title = "Energia Cooling Checkout Initiated",
                        body = "Complete payment in Shopify Checkout for ${cart.itemCount} item(s) (AED ${"%.2f".format(cart.totalAed)}).",
                        notificationId = 3001
                    )
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            cart = it.cart.copy(
                                isCheckingOut = false,
                                checkoutError = err.localizedMessage ?: "Checkout failed."
                            )
                        )
                    }
                }
            )
        }
    }

    // --- Quotation Requests (Auto-Prefilled, Zero Duplicate Entry) ---

    fun prepareQuotationDraft(draft: QuotationDraft) {
        _uiState.update { it.copy(quotationDraft = draft, lastSubmittedQuote = null) }
    }

    fun prepareQuotationFromPart(part: SparePart) {
        prepareQuotationDraft(
            QuotationDraft(
                equipmentType = part.equipmentCategory.titleEn,
                manufacturer = part.manufacturer,
                modelNumber = part.compatibleEquipment.firstOrNull().orEmpty(),
                partNumber = part.partNumber,
                partName = part.name,
                quantity = 1,
                aiMatchStatus = AiMatchStatus.MANUAL_REQUEST
            )
        )
    }

    fun prepareQuotationFromAiResult(result: AiPartsFinderResult) {
        val matched = result.matchedPart
        prepareQuotationDraft(
            QuotationDraft(
                equipmentType = matched?.equipmentCategory?.titleEn ?: EquipmentCategory.AIR_COOLED_CHILLERS.titleEn,
                manufacturer = result.detectedManufacturer ?: matched?.manufacturer.orEmpty(),
                modelNumber = result.detectedModel ?: matched?.compatibleEquipment?.firstOrNull().orEmpty(),
                serialNumber = result.detectedSerial.orEmpty(),
                partNumber = matched?.partNumber ?: result.detectedPartNumber.orEmpty(),
                partName = matched?.name.orEmpty(),
                quantity = 1,
                errorCode = result.detectedErrorCode.orEmpty(),
                customerNotes = result.engineeringSummary,
                attachmentLabels = _uiState.value.attachedPhotos.map { it.displayName },
                aiMatchStatus = result.matchStatus,
                aiExtractedSummary = result.extractedOcrText.ifBlank { result.engineeringSummary }
            )
        )
    }

    fun submitQuotation(
        draft: QuotationDraft,
        customerName: String,
        phone: String,
        email: String,
        company: String,
        deliveryLocation: String
    ) {
        if (_uiState.value.currentUser == null) {
            showSnackbar("Please sign in with Google to submit and track quotation requests.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingQuote = true) }
            // Persist customer details so they never have to re-enter them
            saveCustomerProfileDetails(customerName, phone, email, company, deliveryLocation)

            val res = firestoreRepo.submitQuotationRequest(
                draft = draft,
                customerName = customerName,
                phoneNumber = phone,
                email = email,
                company = company,
                deliveryLocation = deliveryLocation
            )
            res.fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            isSubmittingQuote = false,
                            lastSubmittedQuote = created,
                            quotationDraft = QuotationDraft(),
                            snackbarMessage = "Quotation ${created.referenceNumber} submitted!"
                        )
                    }
                    ExternalIntents.postLocalStatusNotification(
                        context = appContext,
                        title = "Quotation ${created.referenceNumber} Submitted",
                        body = "Status: Submitted. Track live updates in Energia Cooling Requests.",
                        notificationId = created.referenceNumber.hashCode()
                    )
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingQuote = false,
                            snackbarMessage = err.localizedMessage ?: "Failed to submit quotation request."
                        )
                    }
                }
            )
        }
    }

    fun approveQuotation(requestId: String) {
        viewModelScope.launch {
            firestoreRepo.approveCustomerQuotation(requestId).fold(
                onSuccess = { showSnackbar("Quotation approved! Status updated to Ordered.") },
                onFailure = { showSnackbar(it.localizedMessage ?: "Could not approve quotation.") }
            )
        }
    }

    // --- Profile, Documents, Notifications & Account Deletion ---

    fun saveCustomerProfileDetails(
        fullName: String,
        phone: String,
        email: String,
        company: String,
        deliveryLocation: String
    ) {
        viewModelScope.launch {
            encryptedStorage.updateEncrypted {
                it.copy(
                    cachedName = fullName.trim(),
                    cachedPhone = phone.trim(),
                    cachedEmail = email.trim(),
                    cachedCompany = company.trim(),
                    cachedDeliveryLocation = deliveryLocation.trim()
                )
            }
            val uid = _uiState.value.currentUser?.uid ?: return@launch
            val existing = _uiState.value.userProfile ?: UserProfile(userId = uid)
            firestoreRepo.upsertUserProfile(
                existing.copy(
                    userId = uid,
                    fullName = fullName.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    company = company.trim(),
                    deliveryLocation = deliveryLocation.trim()
                )
            ).onSuccess {
                showSnackbar("Profile saved securely")
            }
        }
    }

    fun updateNotificationPrefs(
        quotations: Boolean,
        orders: Boolean,
        shipping: Boolean,
        replies: Boolean,
        promotions: Boolean
    ) {
        viewModelScope.launch {
            encryptedStorage.updateEncrypted { it.copy(notifyPromotions = promotions) }
            val uid = _uiState.value.currentUser?.uid ?: return@launch
            val existing = _uiState.value.userProfile ?: UserProfile(userId = uid)
            firestoreRepo.upsertUserProfile(
                existing.copy(
                    userId = uid,
                    notifyQuotations = quotations,
                    notifyOrders = orders,
                    notifyShipping = shipping,
                    notifyReplies = replies,
                    notifyPromotions = promotions
                )
            )
        }
    }

    fun attachSupportingDocument(context: Context, uri: Uri) {
        when (val decision = uploadRateLimiter.tryAcquire()) {
            is RateLimitDecision.Throttled -> {
                showSnackbar("Upload rate limit reached. Please wait ${decision.retryAfterSeconds}s.")
                return
            }
            is RateLimitDecision.Allowed -> Unit
        }
        val validation = UploadFileValidator.validateSupportingDocument(context, uri)
        validation.fold(
            onSuccess = { docName ->
                viewModelScope.launch {
                    val uid = _uiState.value.currentUser?.uid
                    val existing = _uiState.value.userProfile
                    if (uid != null && existing != null) {
                        val updated = (listOf(docName) + existing.documentNotes).take(20)
                        firestoreRepo.upsertUserProfile(existing.copy(documentNotes = updated))
                    }
                    showSnackbar("Document verified & attached: $docName")
                }
            },
            onFailure = { err ->
                showSnackbar(err.localizedMessage ?: "Invalid document file.")
            }
        )
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(notificationId)
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.deleteUserAccountAndData().fold(
                onSuccess = {
                    encryptedStorage.clearAll()
                    onUserAuthChanged(null)
                    showSnackbar("Account and associated data deleted.")
                    onDeleted()
                },
                onFailure = { err ->
                    showSnackbar(err.localizedMessage ?: "Please sign in again before deleting your account.")
                }
            )
        }
    }

    // --- AI Parts Finder (Multimodal OCR + Grounded Matching) ---

    fun addPhotoAttachment(context: Context, uri: Uri) {
        when (val decision = uploadRateLimiter.tryAcquire()) {
            is RateLimitDecision.Throttled -> {
                showSnackbar("Upload rate limit active. Try again in ${decision.retryAfterSeconds}s.")
                return
            }
            is RateLimitDecision.Allowed -> Unit
        }
        if (_uiState.value.attachedPhotos.size >= 3) {
            showSnackbar("Maximum 3 photos per scan (nameplate, part label, error code).")
            return
        }
        when (val validated = UploadFileValidator.validateAndDecodeImage(context, uri)) {
            is FileValidationResult.Valid -> {
                _uiState.update { it.copy(attachedPhotos = it.attachedPhotos + validated.upload) }
            }
            is FileValidationResult.Invalid -> {
                showSnackbar(validated.reason)
            }
        }
    }

    fun addCapturedBitmap(bitmap: Bitmap, label: String = "camera_nameplate.jpg") {
        if (_uiState.value.attachedPhotos.size >= 3) {
            showSnackbar("Maximum 3 photos per scan.")
            return
        }
        _uiState.update {
            it.copy(
                attachedPhotos = it.attachedPhotos + ValidatedPhotoUpload(
                    displayName = label,
                    mimeType = "image/jpeg",
                    sizeBytes = bitmap.byteCount.toLong(),
                    bitmap = bitmap
                )
            )
        }
    }

    fun removePhotoAttachment(index: Int) {
        _uiState.update { state ->
            state.copy(attachedPhotos = state.attachedPhotos.filterIndexed { i, _ -> i != index })
        }
    }

    fun runAiPartsFinder(
        partNumber: String,
        manufacturer: String,
        equipmentModel: String,
        serialNumber: String,
        errorCode: String,
        issueDescription: String
    ) {
        val photos = _uiState.value.attachedPhotos
        if (partNumber.isBlank() && manufacturer.isBlank() && equipmentModel.isBlank() &&
            serialNumber.isBlank() && errorCode.isBlank() && issueDescription.isBlank() && photos.isEmpty()
        ) {
            _uiState.update {
                it.copy(aiFinderState = AiFinderUiState.Error("Enter a part number, equipment details, error code, or upload a photo to scan."))
            }
            return
        }

        when (val decision = aiRateLimiter.tryAcquire()) {
            is RateLimitDecision.Throttled -> {
                _uiState.update {
                    it.copy(aiFinderState = AiFinderUiState.Error("AI rate limit reached. Please wait ${decision.retryAfterSeconds}s before trying again."))
                }
                return
            }
            is RateLimitDecision.Allowed -> Unit
        }

        viewModelScope.launch {
            _uiState.update { it.copy(aiFinderState = AiFinderUiState.Analyzing) }
            try {
                val result = aiRepo.identifyPart(
                    partNumber = partNumber.trim(),
                    manufacturer = manufacturer.trim(),
                    equipmentModel = equipmentModel.trim(),
                    serialNumber = serialNumber.trim(),
                    errorCode = errorCode.trim(),
                    issueDescription = issueDescription.trim(),
                    attachedImages = photos.map { it.bitmap },
                    catalog = getAllParts()
                )
                _uiState.update { it.copy(aiFinderState = AiFinderUiState.Success(result)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Parts Finder timed out", e)
                _uiState.update {
                    it.copy(aiFinderState = AiFinderUiState.Error("AI analysis timed out. Please retry or submit your nameplate via Request Quotation."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Parts Finder error", e)
                _uiState.update {
                    it.copy(aiFinderState = AiFinderUiState.Error(e.localizedMessage ?: "AI Parts Finder encountered an error."))
                }
            }
        }
    }

    // --- AI Customer Service Agent ---

    fun sendSupportMessage(userText: String) {
        val clean = userText.trim()
        if (clean.isBlank()) return
        when (val decision = aiRateLimiter.tryAcquire()) {
            is RateLimitDecision.Throttled -> {
                showSnackbar("Please wait ${decision.retryAfterSeconds}s before sending another message.")
                return
            }
            is RateLimitDecision.Allowed -> Unit
        }
        val userMsg = SupportChatMessage(id = "u_${System.currentTimeMillis()}", fromUser = true, text = clean)
        _uiState.update {
            it.copy(supportMessages = it.supportMessages + userMsg, isSupportTyping = true)
        }
        viewModelScope.launch {
            try {
                val reply = aiRepo.askCustomerService(
                    userMessage = clean,
                    recentQuotations = _uiState.value.quotations,
                    catalog = getAllParts()
                )
                val botMsg = SupportChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = reply.text,
                    requiresHumanTransfer = reply.requiresHumanTransfer,
                    transferReason = reply.transferReason
                )
                _uiState.update {
                    it.copy(supportMessages = it.supportMessages + botMsg, isSupportTyping = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Support AI error", e)
                val errMsg = SupportChatMessage(
                    id = "e_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = "I could not confirm this automatically (${e.localizedMessage ?: "service unavailable"}). Please transfer to an Energia Cooling specialist on WhatsApp.",
                    requiresHumanTransfer = true,
                    transferReason = "AI service unavailable — specialist handoff recommended."
                )
                _uiState.update {
                    it.copy(supportMessages = it.supportMessages + errMsg, isSupportTyping = false)
                }
            }
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return EnergiaAppViewModel(
                appContext = appCtx,
                catalogRepo = CatalogRepository(),
                firestoreRepo = FirestoreWorkflowRepository(appCtx),
                aiRepo = FirebaseAiRepository(),
                encryptedStorage = EncryptedLocalStorage(appCtx)
            ) as T
        }
    }
}
