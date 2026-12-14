package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirestoreWorkflowRepository
import com.example.data.model.AdminAuditLog
import com.example.data.model.AiMatchStatus
import com.example.data.model.OwnerWorkflowItem
import com.example.data.model.OwnerWorkflowKind
import com.example.data.model.OwnerWorkflowState
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.data.model.ShopifyOrderSummary
import com.example.data.shopify.CatalogRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OwnerAnalyticsSummary(
    val totalEnquiries: Int = 0,
    val pendingAiMatches: Int = 0,
    val activeSourcingCount: Int = 0,
    val orderedOrCompletedCount: Int = 0,
    val quotedPipelineAed: Double = 0.0,
    val openWorkflowAlerts: Int = 0,
    val enquiriesByCategory: Map<String, Int> = emptyMap()
)

data class OwnerDashboardUiState(
    val isLoading: Boolean = true,
    val isAuthorizedOwner: Boolean = false,
    val enquiries: List<QuotationRequest> = emptyList(),
    val pendingAiMatchEnquiries: List<QuotationRequest> = emptyList(),
    val workflows: List<OwnerWorkflowItem> = emptyList(),
    val auditLogs: List<AdminAuditLog> = emptyList(),
    val orders: List<ShopifyOrderSummary> = emptyList(),
    val analytics: OwnerAnalyticsSummary = OwnerAnalyticsSummary(),
    val errorMessage: String? = null,
    val actionBanner: String? = null,
    val isSaving: Boolean = false
)

/**
 * Role-gated ViewModel exclusively for Energia Cooling's Private Owner Dashboard.
 * Verifies owner role before attaching Firestore listeners and records every owner action
 * in the immutable adminAuditLogs collection.
 */
class OwnerDashboardViewModel(
    private val firestoreRepo: FirestoreWorkflowRepository,
    catalogRepo: CatalogRepository
) : ViewModel() {

    companion object {
        private const val TAG = "OwnerDashboardVM"
    }

    private val _uiState = MutableStateFlow(
        OwnerDashboardUiState(orders = catalogRepo.getSampleOrders())
    )
    val uiState: StateFlow<OwnerDashboardUiState> = _uiState.asStateFlow()

    init {
        verifyAndStart()
    }

    private fun verifyAndStart() {
        viewModelScope.launch {
            val authorized = firestoreRepo.verifyOwnerRole()
            if (!authorized) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthorizedOwner = false,
                        errorMessage = "Access denied. Verified Energia Cooling owner credentials are required."
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isAuthorizedOwner = true, errorMessage = null) }
            observeOwnerStreams()
        }
    }

    private fun observeOwnerStreams() {
        viewModelScope.launch {
            firestoreRepo.observeAllQuotationsForOwner()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Owner enquiries listener failed", fsErr ?: error)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = (fsErr ?: error).message ?: "Could not load enquiries."
                        )
                    }
                }
                .collect { allEnquiries ->
                    val pendingAi = allEnquiries.filter { req ->
                        !req.aiMatchApproved && req.parsedAiMatchStatus != AiMatchStatus.MANUAL_REQUEST
                    }
                    _uiState.update { state ->
                        val updated = state.copy(
                            isLoading = false,
                            enquiries = allEnquiries,
                            pendingAiMatchEnquiries = pendingAi
                        )
                        updated.copy(analytics = computeAnalytics(allEnquiries, updated.workflows))
                    }
                }
        }

        viewModelScope.launch {
            firestoreRepo.observeOwnerWorkflows()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Owner workflows listener failed", fsErr ?: error)
                }
                .collect { items ->
                    _uiState.update { state ->
                        state.copy(
                            workflows = items,
                            analytics = computeAnalytics(state.enquiries, items)
                        )
                    }
                }
        }

        viewModelScope.launch {
            firestoreRepo.observeAdminAuditLogs()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Audit log listener failed", fsErr ?: error)
                }
                .collect { logs ->
                    _uiState.update { it.copy(auditLogs = logs) }
                }
        }
    }

    private fun computeAnalytics(
        enquiries: List<QuotationRequest>,
        workflows: List<OwnerWorkflowItem>
    ): OwnerAnalyticsSummary {
        val pendingAi = enquiries.count { !it.aiMatchApproved && it.parsedAiMatchStatus != AiMatchStatus.MANUAL_REQUEST }
        val activeSourcing = enquiries.count {
            it.parsedStatus in setOf(
                QuotationStatus.SUBMITTED,
                QuotationStatus.UNDER_REVIEW,
                QuotationStatus.PART_IDENTIFICATION_REQUIRED,
                QuotationStatus.SOURCING
            )
        }
        val orderedCompleted = enquiries.count {
            it.parsedStatus in setOf(QuotationStatus.ORDERED, QuotationStatus.SHIPPED, QuotationStatus.COMPLETED)
        }
        val pipelineAed = enquiries.sumOf { (it.quotedPriceAed ?: 0.0) * it.quantity }
        val openWf = workflows.count { it.parsedState == OwnerWorkflowState.OPEN }
        val byCat = enquiries.groupingBy { it.equipmentType.ifBlank { "Other" } }.eachCount()

        return OwnerAnalyticsSummary(
            totalEnquiries = enquiries.size,
            pendingAiMatches = pendingAi,
            activeSourcingCount = activeSourcing,
            orderedOrCompletedCount = orderedCompleted,
            quotedPipelineAed = pipelineAed,
            openWorkflowAlerts = openWf,
            enquiriesByCategory = byCat
        )
    }

    fun updateEnquiry(
        request: QuotationRequest,
        newStatus: QuotationStatus,
        approveAiMatch: Boolean,
        quotedPriceAed: Double?,
        quoteNotes: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            firestoreRepo.ownerUpdateQuotation(
                request = request,
                newStatus = newStatus,
                approveAiMatch = approveAiMatch,
                quotedPriceAed = quotedPriceAed,
                quoteDraftNotes = quoteNotes
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            actionBanner = "Updated ${request.referenceNumber} (${newStatus.labelEn}) & logged in audit trail."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.localizedMessage ?: "Failed to update enquiry."
                        )
                    }
                }
            )
        }
    }

    fun logOwnerWorkflow(
        kind: OwnerWorkflowKind,
        title: String,
        detail: String,
        relatedPartNumber: String
    ) {
        if (title.isBlank() || detail.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            firestoreRepo.createOwnerWorkflowItem(kind, title, detail, relatedPartNumber).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, actionBanner = "Logged ${kind.labelEn} item.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.localizedMessage ?: "Failed to create item.")
                    }
                }
            )
        }
    }

    fun updateWorkflowState(item: OwnerWorkflowItem, newState: OwnerWorkflowState) {
        viewModelScope.launch {
            firestoreRepo.resolveOwnerWorkflowItem(item, newState).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(actionBanner = "${item.title} marked ${newState.name} & audited.")
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(actionBanner = null, errorMessage = null) }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return OwnerDashboardViewModel(
                firestoreRepo = FirestoreWorkflowRepository(appCtx),
                catalogRepo = CatalogRepository()
            ) as T
        }
    }
}
