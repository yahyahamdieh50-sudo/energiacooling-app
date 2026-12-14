package com.example.data.shopify

import com.example.data.model.CartItem
import com.example.data.model.EquipmentCategory
import com.example.data.model.PromotionBanner
import com.example.data.model.ShopifyOrderSummary
import com.example.data.model.SparePart

data class CatalogFilter(
    val query: String = "",
    val manufacturer: String? = null,
    val equipmentCategory: EquipmentCategory? = null,
    val productType: String? = null,
    val partNumberFilter: String = "",
    val maxPriceAed: Double? = null,
    val onlyConfirmedInStock: Boolean = false
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            manufacturer,
            equipmentCategory,
            productType,
            partNumberFilter.takeIf { it.isNotBlank() },
            maxPriceAed,
            true.takeIf { onlyConfirmedInStock }
        ).size
}

data class CatalogSyncResult(
    val parts: List<SparePart>,
    val isLiveShopify: Boolean,
    val syncNotice: String?
)

/**
 * Single source of truth repository connecting to Shopify Storefront API.
 * Falls back transparently to clearly badged TEST DATA when live Shopify credentials
 * are not configured yet. Strictly preserves leading zeros in part numbers.
 */
class CatalogRepository(
    private val shopifyClient: ShopifyStorefrontClient = ShopifyStorefrontClient()
) {
    val isShopifyConfigured: Boolean
        get() = shopifyClient.isConfigured()

    suspend fun loadCatalog(): CatalogSyncResult {
        if (!shopifyClient.isConfigured()) {
            return CatalogSyncResult(
                parts = TestCatalogData.testParts,
                isLiveShopify = false,
                syncNotice = "Shopify Storefront credentials not yet configured — displaying clearly labelled TEST DATA."
            )
        }
        val remote = shopifyClient.fetchProducts()
        return remote.fold(
            onSuccess = { products ->
                if (products.isEmpty()) {
                    CatalogSyncResult(
                        parts = emptyList(),
                        isLiveShopify = true,
                        syncNotice = "Connected to Shopify Storefront — 0 products returned."
                    )
                } else {
                    CatalogSyncResult(
                        parts = products,
                        isLiveShopify = true,
                        syncNotice = null
                    )
                }
            },
            onFailure = { err ->
                CatalogSyncResult(
                    parts = TestCatalogData.testParts,
                    isLiveShopify = false,
                    syncNotice = "Shopify sync error (${err.localizedMessage ?: "offline"}) — showing TEST DATA fallback."
                )
            }
        )
    }

    fun filterParts(parts: List<SparePart>, filter: CatalogFilter): List<SparePart> {
        val rawQuery = filter.query.trim()
        val rawPartNum = filter.partNumberFilter.trim()

        return parts.filter { part ->
            // Exact or partial part-number match strictly preserving leading zeros (case-insensitive string match, never numeric parsing!)
            val matchesQuery = if (rawQuery.isBlank()) {
                true
            } else {
                part.partNumber.contains(rawQuery, ignoreCase = true) ||
                    part.name.contains(rawQuery, ignoreCase = true) ||
                    part.nameAr.contains(rawQuery, ignoreCase = true) ||
                    part.manufacturer.contains(rawQuery, ignoreCase = true) ||
                    part.productType.contains(rawQuery, ignoreCase = true) ||
                    part.technicalDescription.contains(rawQuery, ignoreCase = true) ||
                    part.compatibleEquipment.any { it.contains(rawQuery, ignoreCase = true) }
            }

            val matchesPartNum = if (rawPartNum.isBlank()) {
                true
            } else {
                part.partNumber.equals(rawPartNum, ignoreCase = true) ||
                    part.partNumber.contains(rawPartNum, ignoreCase = true)
            }

            val matchesManufacturer = filter.manufacturer == null ||
                part.manufacturer.equals(filter.manufacturer, ignoreCase = true)

            val matchesCategory = filter.equipmentCategory == null ||
                part.equipmentCategory == filter.equipmentCategory

            val matchesProductType = filter.productType == null ||
                part.productType.equals(filter.productType, ignoreCase = true)

            val matchesMaxPrice = filter.maxPriceAed == null ||
                (part.priceAed != null && part.priceAed <= filter.maxPriceAed)

            val matchesStock = !filter.onlyConfirmedInStock ||
                !part.confirmedStockStatus.isNullOrBlank()

            matchesQuery && matchesPartNum && matchesManufacturer &&
                matchesCategory && matchesProductType && matchesMaxPrice && matchesStock
        }
    }

    fun findByExactOrPartialPartNumber(parts: List<SparePart>, candidate: String): SparePart? {
        val clean = candidate.trim()
        if (clean.isBlank()) return null
        // Exact match preserving leading zeros first
        return parts.firstOrNull { it.partNumber.equals(clean, ignoreCase = true) }
            ?: parts.firstOrNull { it.partNumber.contains(clean, ignoreCase = true) }
    }

    suspend fun createCheckoutUrl(items: List<CartItem>, discountCode: String?): Result<String> {
        return shopifyClient.createCheckoutCart(items, discountCode)
    }

    fun getPromotions(): List<PromotionBanner> = TestCatalogData.testPromotions

    fun getSampleOrders(): List<ShopifyOrderSummary> = TestCatalogData.testOrders
}
