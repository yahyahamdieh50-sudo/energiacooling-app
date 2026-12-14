package com.example.data.shopify

import com.example.BuildConfig
import com.example.data.model.CartItem
import com.example.data.model.EquipmentCategory
import com.example.data.model.SparePart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Shopify Storefront GraphQL API client.
 * Uses ONLY public Storefront API credentials from BuildConfig (Secrets panel).
 * NEVER stores or calls Shopify Admin API credentials on the client.
 */
class ShopifyStorefrontClient(
    private val storeDomain: String = BuildConfig.SHOPIFY_STORE_DOMAIN,
    private val storefrontToken: String = BuildConfig.SHOPIFY_STOREFRONT_ACCESS_TOKEN
) {
    companion object {
        private const val API_VERSION = "2025-01"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun isConfigured(): Boolean {
        val domainClean = storeDomain.trim()
        val tokenClean = storefrontToken.trim()
        return domainClean.isNotBlank() &&
            !domainClean.startsWith("YOUR_") &&
            tokenClean.isNotBlank() &&
            !tokenClean.startsWith("YOUR_")
    }

    private fun endpointUrl(): String {
        val cleanDomain = storeDomain.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')
        return "https://$cleanDomain/api/$API_VERSION/graphql.json"
    }

    suspend fun fetchProducts(limit: Int = 50): Result<List<SparePart>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Shopify Storefront credentials not configured."))
        }
        val query = """
            query GetHvacParts(${"$"}first: Int!) {
              products(first: ${"$"}first) {
                edges {
                  node {
                    id
                    handle
                    title
                    vendor
                    productType
                    description
                    tags
                    featuredImage { url }
                    variants(first: 1) {
                      edges {
                        node {
                          id
                          sku
                          availableForSale
                          quantityAvailable
                          price { amount currencyCode }
                        }
                      }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val variables = JSONObject().put("first", limit)
        executeGraphQl(query, variables).map { root ->
            val edges = root.optJSONObject("data")
                ?.optJSONObject("products")
                ?.optJSONArray("edges") ?: JSONArray()

            (0 until edges.length()).mapNotNull { idx ->
                val node = edges.optJSONObject(idx)?.optJSONObject("node") ?: return@mapNotNull null
                val variantNode = node.optJSONObject("variants")
                    ?.optJSONArray("edges")
                    ?.optJSONObject(0)
                    ?.optJSONObject("node")

                val sku = variantNode?.optString("sku").orEmpty().ifBlank {
                    node.optString("handle").uppercase()
                }
                val priceAmount = variantNode?.optJSONObject("price")?.optString("amount")?.toDoubleOrNull()
                val available = variantNode?.optBoolean("availableForSale", false) ?: false
                val qty = variantNode?.optInt("quantityAvailable", -1) ?: -1
                val confirmedStock = when {
                    qty > 0 -> "Confirmed in stock ($qty units)"
                    available -> "Confirmed available"
                    else -> null
                }
                val tagsJson = node.optJSONArray("tags") ?: JSONArray()
                val tags = (0 until tagsJson.length()).map { tagsJson.optString(it) }
                val category = mapCategoryFromTags(node.optString("productType"), tags)
                val compatible = tags.filter { it.startsWith("compat:", ignoreCase = true) }
                    .map { it.substringAfter(":").trim() }

                SparePart(
                    id = node.optString("id"),
                    partNumber = sku, // Preserves exact leading zeros from Shopify SKU
                    name = node.optString("title"),
                    manufacturer = node.optString("vendor").ifBlank { "OEM" },
                    equipmentCategory = category,
                    productType = node.optString("productType").ifBlank { "Spare Part" },
                    compatibleEquipment = compatible,
                    technicalDescription = node.optString("description"),
                    priceAed = priceAmount?.takeIf { it > 0.0 },
                    confirmedStockStatus = confirmedStock,
                    confirmedDeliveryInfo = tags.firstOrNull { it.startsWith("delivery:", ignoreCase = true) }
                        ?.substringAfter(":")?.trim(),
                    imageUrl = node.optJSONObject("featuredImage")?.optString("url"),
                    shopifyVariantId = variantNode?.optString("id"),
                    shopifyProductHandle = node.optString("handle"),
                    popular = tags.any { it.equals("popular", ignoreCase = true) },
                    recentlyAdded = tags.any { it.equals("new", ignoreCase = true) },
                    testData = false
                )
            }
        }
    }

    suspend fun createCheckoutCart(
        items: List<CartItem>,
        discountCode: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            // Return official Energia Cooling storefront URL when operating with test catalogue
            val querySuffix = items.joinToString(",") { "${it.part.partNumber}:${it.quantity}" }
            return@withContext Result.success(
                "https://www.energiacooling.store/cart?ref=android_test&items=${java.net.URLEncoder.encode(querySuffix, "UTF-8")}"
            )
        }
        val lines = JSONArray()
        items.forEach { item ->
            val variantId = item.part.shopifyVariantId ?: return@forEach
            lines.put(
                JSONObject()
                    .put("merchandiseId", variantId)
                    .put("quantity", item.quantity)
            )
        }
        if (lines.length() == 0) {
            return@withContext Result.failure(IllegalStateException("No purchasable Shopify variants in cart."))
        }

        val input = JSONObject().put("lines", lines)
        if (!discountCode.isNullOrBlank()) {
            input.put("discountCodes", JSONArray().put(discountCode.trim()))
        }

        val mutation = """
            mutation CartCreate(${"$"}input: CartInput!) {
              cartCreate(input: ${"$"}input) {
                cart { id checkoutUrl }
                userErrors { field message }
              }
            }
        """.trimIndent()

        executeGraphQl(mutation, JSONObject().put("input", input)).mapCatching { root ->
            val cartCreate = root.optJSONObject("data")?.optJSONObject("cartCreate")
            val errors = cartCreate?.optJSONArray("userErrors")
            if (errors != null && errors.length() > 0) {
                throw IllegalStateException(errors.optJSONObject(0)?.optString("message") ?: "Checkout error")
            }
            val checkoutUrl = cartCreate?.optJSONObject("cart")?.optString("checkoutUrl").orEmpty()
            if (checkoutUrl.isBlank()) {
                throw IllegalStateException("Shopify did not return a checkout URL.")
            }
            checkoutUrl
        }
    }

    private fun executeGraphQl(query: String, variables: JSONObject): Result<JSONObject> {
        return try {
            val payload = JSONObject()
                .put("query", query)
                .put("variables", variables)
                .toString()

            val request = Request.Builder()
                .url(endpointUrl())
                .addHeader("X-Shopify-Storefront-Access-Token", storefrontToken.trim())
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return Result.failure(IllegalStateException("Shopify API HTTP ${response.code}"))
                }
                val json = JSONObject(bodyStr)
                val gqlErrors = json.optJSONArray("errors")
                if (gqlErrors != null && gqlErrors.length() > 0) {
                    val msg = gqlErrors.optJSONObject(0)?.optString("message") ?: "GraphQL error"
                    return Result.failure(IllegalStateException(msg))
                }
                Result.success(json)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapCategoryFromTags(productType: String, tags: List<String>): EquipmentCategory {
        val haystack = (tags + productType).joinToString(" ").lowercase()
        return when {
            "water-cooled" in haystack || "water cooled" in haystack -> EquipmentCategory.WATER_COOLED_CHILLERS
            "chiller" in haystack -> EquipmentCategory.AIR_COOLED_CHILLERS
            "vrv" in haystack || "vrf" in haystack -> EquipmentCategory.VRV_VRF
            "split" in haystack || "dx" in haystack -> EquipmentCategory.DX_SPLIT
            "refrigeration" in haystack || "cold room" in haystack -> EquipmentCategory.REFRIGERATION
            "ahu" in haystack || "fahu" in haystack || "fcu" in haystack -> EquipmentCategory.AHU_FAHU_FCU
            "rooftop" in haystack || "packaged" in haystack -> EquipmentCategory.PACKAGED_ROOFTOP
            "pump" in haystack -> EquipmentCategory.PUMPS
            "bms" in haystack || "control" in haystack || "actuator" in haystack || "sensor" in haystack -> EquipmentCategory.CONTROLS_BMS
            else -> EquipmentCategory.AIR_COOLED_CHILLERS
        }
    }
}
