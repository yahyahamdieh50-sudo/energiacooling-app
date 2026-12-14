package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EquipmentCategory(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val shortEn: String,
    val shortAr: String
) {
    AIR_COOLED_CHILLERS("air_cooled_chillers", "Air-cooled chillers", "مبردات مبردة بالهواء", "Air Chillers", "مبردات هواء"),
    WATER_COOLED_CHILLERS("water_cooled_chillers", "Water-cooled chillers", "مبردات مبردة بالماء", "Water Chillers", "مبردات ماء"),
    VRV_VRF("vrv_vrf", "VRV and VRF systems", "أنظمة VRV و VRF", "VRV / VRF", "VRV / VRF"),
    DX_SPLIT("dx_split", "DX and split units", "وحدات DX وسبليت", "DX & Split", "DX وسبليت"),
    REFRIGERATION("refrigeration", "Refrigeration systems", "أنظمة التبريد", "Refrigeration", "أنظمة التبريد"),
    AHU_FAHU_FCU("ahu_fahu_fcu", "AHU, FAHU and FCU", "وحدات AHU و FAHU و FCU", "AHU / FCU", "AHU / FCU"),
    PACKAGED_ROOFTOP("packaged_rooftop", "Packaged and rooftop units", "وحدات مدمجة وسطحية", "Rooftop Units", "وحدات سطحية"),
    PUMPS("pumps", "Pumps", "المضخات", "Pumps", "المضخات"),
    CONTROLS_BMS("controls_bms", "Controls and BMS", "أنظمة التحكم و BMS", "Controls & BMS", "التحكم و BMS");

    fun label(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun shortLabel(isArabic: Boolean): String = if (isArabic) shortAr else shortEn
}

data class SparePart(
    val id: String,
    val partNumber: String, // Exact OEM part number preserving leading zeros
    val name: String,
    val nameAr: String = name,
    val manufacturer: String,
    val equipmentCategory: EquipmentCategory,
    val productType: String,
    val compatibleEquipment: List<String>, // Only verified compatibility; empty if unverified
    val technicalDescription: String,
    val technicalDescriptionAr: String = technicalDescription,
    val priceAed: Double?, // Null means "Request Quotation"
    val confirmedStockStatus: String?, // Shown only when confirmed
    val confirmedDeliveryInfo: String?, // Shown only when confirmed
    val imageUrl: String? = null,
    @DrawableRes val localImageRes: Int? = null,
    val shopifyVariantId: String? = null,
    val shopifyProductHandle: String? = null,
    val popular: Boolean = false,
    val recentlyAdded: Boolean = false,
    val testData: Boolean = false
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else name
    fun localizedDescription(isArabic: Boolean): String = if (isArabic) technicalDescriptionAr else technicalDescription
}

data class CartItem(
    val part: SparePart,
    val quantity: Int
) {
    val lineTotalAed: Double
        get() = (part.priceAed ?: 0.0) * quantity
}

data class CartState(
    val cartId: String? = null,
    val items: List<CartItem> = emptyList(),
    val discountCode: String = "",
    val discountPercent: Double = 0.0,
    val checkoutUrl: String? = null,
    val isCheckingOut: Boolean = false,
    val checkoutError: String? = null
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val subtotalAed: Double get() = items.sumOf { it.lineTotalAed }
    val totalAed: Double get() = subtotalAed * (1.0 - (discountPercent / 100.0))
}

data class PromotionBanner(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val promoCode: String?,
    val categoryFilter: EquipmentCategory? = null,
    val testData: Boolean = true
)

data class ShopifyOrderSummary(
    val orderNumber: String,
    val dateLabel: String,
    val totalAed: Double,
    val fulfillmentStatus: String,
    val trackingNumber: String?,
    val itemsSummary: String,
    val testData: Boolean = true
)

// --- Firestore Models (Strictly aligned with firebase-blueprint.json & firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val company: String = "",
    val deliveryLocation: String = "",
    val language: String = "en",
    val notifyQuotations: Boolean = true,
    val notifyOrders: Boolean = true,
    val notifyShipping: Boolean = true,
    val notifyReplies: Boolean = true,
    val notifyPromotions: Boolean = false,
    val favouritePartIds: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val recentPartIds: List<String> = emptyList(),
    val documentNotes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class QuotationStatus(val labelEn: String, val labelAr: String, val stepIndex: Int) {
    SUBMITTED("Submitted", "تم الإرسال", 0),
    UNDER_REVIEW("Under review", "قيد المراجعة", 1),
    PART_IDENTIFICATION_REQUIRED("Part identification required", "مطلوب تحديد القطعة", 2),
    SOURCING("Sourcing", "جاري التوريد", 3),
    QUOTATION_PREPARED("Quotation prepared", "تم إعداد عرض السعر", 4),
    AWAITING_CUSTOMER_APPROVAL("Awaiting customer approval", "بانتظار موافقة العميل", 5),
    ORDERED("Ordered", "تم الطلب", 6),
    SHIPPED("Shipped", "تم الشحن", 7),
    COMPLETED("Completed", "مكتمل", 8);

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromRaw(raw: String): QuotationStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class AiMatchStatus(val labelEn: String, val labelAr: String) {
    VERIFIED_MATCH("Verified match", "مطابقة مؤكدة"),
    POSSIBLE_MATCH("Possible match — model confirmation required", "مطابقة محتملة — يلزم تأكيد الموديل"),
    ADDITIONAL_INFO_REQUIRED("Additional information required", "مطلوب معلومات إضافية"),
    MANUAL_REQUEST("Manual quotation enquiry", "طلب عرض سعر يدوي");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromRaw(raw: String): AiMatchStatus =
            entries.firstOrNull { it.name == raw } ?: ADDITIONAL_INFO_REQUIRED
    }
}

@Keep
@IgnoreExtraProperties
data class QuotationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceNumber: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val company: String = "",
    val deliveryLocation: String = "",
    val equipmentType: String = "",
    val manufacturer: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val partNumber: String = "",
    val partName: String = "",
    val quantity: Long = 1L,
    val errorCode: String = "",
    val customerNotes: String = "",
    val attachmentLabels: List<String> = emptyList(),
    val aiMatchStatus: String = AiMatchStatus.MANUAL_REQUEST.name,
    val aiExtractedSummary: String = "",
    val aiMatchApproved: Boolean = false,
    val status: String = QuotationStatus.SUBMITTED.name,
    val quotedPriceAed: Double? = null,
    val quoteDraftNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: QuotationStatus get() = QuotationStatus.fromRaw(status)
    val parsedAiMatchStatus: AiMatchStatus get() = AiMatchStatus.fromRaw(aiMatchStatus)
}

enum class NotificationType(val labelEn: String, val labelAr: String) {
    QUOTATION_UPDATE("Quotation Update", "تحديث عرض السعر"),
    ORDER_CONFIRMATION("Order Confirmation", "تأكيد الطلب"),
    PAYMENT_STATUS("Payment Status", "حالة الدفع"),
    SHIPPING_UPDATE("Shipping & Delivery", "الشحن والتوصيل"),
    ENERGIA_REPLY("Reply from Energia Cooling", "رد من إنيرجيا كولينج"),
    PART_FOUND("Requested Part Found", "تم العثور على القطعة المطلوبة"),
    PROMOTION("Approved Promotion", "عرض معتمد");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: QUOTATION_UPDATE
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = NotificationType.QUOTATION_UPDATE.name,
    val title: String = "",
    val body: String = "",
    val referenceId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: NotificationType get() = NotificationType.fromRaw(type)
}

enum class OwnerWorkflowKind(val labelEn: String) {
    FAILED_WORKFLOW("Failed Workflow"),
    MISSING_PRODUCT_INFO("Missing Product Info"),
    NOTIFICATION_APPROVAL("Notification / Promo Approval");

    companion object {
        fun fromRaw(raw: String): OwnerWorkflowKind =
            entries.firstOrNull { it.name == raw } ?: MISSING_PRODUCT_INFO
    }
}

enum class OwnerWorkflowState {
    OPEN, APPROVED, RESOLVED, DISMISSED;

    companion object {
        fun fromRaw(raw: String): OwnerWorkflowState =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class OwnerWorkflowItem(
    @DocumentId val id: String = "",
    val kind: String = OwnerWorkflowKind.MISSING_PRODUCT_INFO.name,
    val title: String = "",
    val detail: String = "",
    val relatedPartNumber: String = "",
    val workflowState: String = OwnerWorkflowState.OPEN.name,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedKind: OwnerWorkflowKind get() = OwnerWorkflowKind.fromRaw(kind)
    val parsedState: OwnerWorkflowState get() = OwnerWorkflowState.fromRaw(workflowState)
}

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- AI Parts Finder, Fault-to-Part & Customer Service Models ---

data class AiPartsFinderResult(
    val matchStatus: AiMatchStatus,
    val extractedOcrText: String,
    val detectedPartNumber: String?,
    val detectedManufacturer: String?,
    val detectedModel: String?,
    val detectedSerial: String?,
    val detectedErrorCode: String?,
    val matchedPart: SparePart?,
    val informationStillRequired: List<String>,
    val engineeringSummary: String,
    val needsHumanEscalation: Boolean = false
)

data class FaultDiagramComponent(
    val markerNumber: Int,
    val xFraction: Float, // 0f..1f normalized coordinate on diagram
    val yFraction: Float,
    val name: String,
    val nameAr: String,
    val locationInsideEquipment: String,
    val functionDescription: String,
    val relationshipToFault: String,
    val technicalDetails: String,
    val linkedPartNumber: String?, // Verified catalogue part number if available
    val compatibleModels: List<String>
)

data class FaultCodeEntry(
    val equipmentCategory: EquipmentCategory,
    val manufacturer: String,
    val modelSeries: String,
    val errorCode: String,
    val faultTitle: String,
    val manufacturerNote: String,
    val possibleComponents: List<FaultDiagramComponent>
)

data class SupportChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val requiresHumanTransfer: Boolean = false,
    val transferReason: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class QuotationDraft(
    val equipmentType: String = EquipmentCategory.AIR_COOLED_CHILLERS.titleEn,
    val manufacturer: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val partNumber: String = "",
    val partName: String = "",
    val quantity: Int = 1,
    val errorCode: String = "",
    val customerNotes: String = "",
    val attachmentLabels: List<String> = emptyList(),
    val aiMatchStatus: AiMatchStatus = AiMatchStatus.MANUAL_REQUEST,
    val aiExtractedSummary: String = ""
)
