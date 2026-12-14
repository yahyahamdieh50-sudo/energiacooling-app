package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiMatchStatus
import com.example.data.model.AiPartsFinderResult
import com.example.data.model.QuotationRequest
import com.example.data.model.SparePart
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiSupportReply(
    val text: String,
    val requiresHumanTransfer: Boolean,
    val transferReason: String?
)

/**
 * Keyless Firebase AI Logic repository powering Energia Cooling's AI Parts Finder (multimodal OCR
 * + grounded catalogue matching) and AI Customer Service Agent with automatic human escalation.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to gemini-3.5-flash-lite (MINIMAL).
 */
class FirebaseAiRepository {

    companion object {
        private const val TAG = "EnergiaAiRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        const val UNCONFIRMED_ENGINEERING_MESSAGE =
            "We can assist you with identifying and sourcing this part. Please upload the equipment nameplate and the existing part label."

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val partsFinderSchema = Schema.obj(
        properties = mapOf(
            "extractedOcrText" to Schema.string(description = "Raw text extracted via OCR from any uploaded nameplate, part label, or error screenshot. Empty string if no image."),
            "detectedPartNumber" to Schema.string(description = "Exact OEM part number preserving all leading zeros, or empty string if unknown."),
            "detectedManufacturer" to Schema.string(description = "HVAC manufacturer name if confirmed from input or photo, else empty string."),
            "detectedModel" to Schema.string(description = "Equipment model number if confirmed, else empty string."),
            "detectedSerial" to Schema.string(description = "Equipment serial number if visible, else empty string."),
            "detectedErrorCode" to Schema.string(description = "Fault/error code if detected, else empty string."),
            "matchStatus" to Schema.enumeration(
                values = listOf("VERIFIED_MATCH", "POSSIBLE_MATCH", "ADDITIONAL_INFO_REQUIRED"),
                description = "Use VERIFIED_MATCH ONLY when an exact partNumber from the provided catalogue is confirmed. Use POSSIBLE_MATCH when a catalogue part is plausible but exact model confirmation is required. Otherwise use ADDITIONAL_INFO_REQUIRED."
            ),
            "matchedCataloguePartId" to Schema.string(description = "Exact 'id' from the provided Energia Cooling catalogue list ONLY if matched, otherwise empty string. NEVER invent an ID or part number."),
            "informationStillRequired" to Schema.array(
                items = Schema.string(),
                description = "List of missing details needed from the customer (e.g., equipment nameplate, full model number, voltage/coil spec)."
            ),
            "engineeringSummary" to Schema.string(description = "Concise, accurate engineering explanation grounded strictly in the input and provided catalogue.")
        )
    )

    private val supportAgentSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Helpful, concise response for an Energia Cooling customer."),
            "requiresHumanTransfer" to Schema.boolean(description = "True when compatibility is uncertain, technical/safety decision is needed, customer has a complaint, payment/refund support is requested, or answer cannot be confirmed."),
            "transferReason" to Schema.string(description = "Short reason for transferring to a human specialist, or empty string.")
        )
    )

    private fun partsFinderSystemInstruction() = content {
        text(
            """
            You are Energia Cooling's Senior HVAC Spare-Parts Identification AI (Dubai, UAE).
            STRICT ENGINEERING RULES — NEVER VIOLATE:
            1. NEVER invent a part number, SKU, price, stock count, delivery date, or compatibility claim.
            2. Preserve leading zeros in every part number (e.g., 032F1206, 00PPG000012000, 025-29139-001).
            3. You may ONLY set matchedCataloguePartId to an exact 'id' present in the CONNECTED CATALOGUE JSON provided in the prompt.
            4. Set matchStatus = VERIFIED_MATCH ONLY when the exact part number matches the connected catalogue or verified compatible equipment is explicitly stated in the catalogue.
            5. Set matchStatus = POSSIBLE_MATCH when a catalogue item is likely related (e.g. via error code or series) but exact unit model confirmation is still required.
            6. If the exact part cannot be confirmed from the input/image and catalogue, set matchStatus = ADDITIONAL_INFO_REQUIRED, leave matchedCataloguePartId empty, and set engineeringSummary to exactly:
               "$UNCONFIRMED_ENGINEERING_MESSAGE"
            7. If an image is provided, perform careful OCR of the equipment nameplate, part label, or controller error screen and put all readable text into extractedOcrText.
            """.trimIndent()
        )
    }

    private fun supportSystemInstruction() = content {
        text(
            """
            You are Energia Cooling's Customer Service Agent (https://www.energiacooling.store, Dubai, UAE).
            Help customers with general HVAC spare-parts questions, quotation status lookups, and catalogue enquiries.
            NEVER invent prices, stock levels, delivery dates, or compatibility confirmations.
            You MUST set requiresHumanTransfer = true whenever ANY of these occur:
            - Part compatibility is uncertain or unverified
            - A technical, electrical, refrigerant, or safety decision is required
            - The customer expresses a complaint or dissatisfaction
            - Payment, invoice, cancellation, or refund support is needed
            - You cannot confirm the answer with certainty from the provided context
            """.trimIndent()
        )
    }

    private fun createPartsFinderModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = partsFinderSystemInstruction(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = partsFinderSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createSupportModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = supportSystemInstruction(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = supportAgentSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPartsModel by lazy {
        createPartsFinderModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackPartsModel by lazy {
        createPartsFinderModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primarySupportModel by lazy {
        createSupportModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackSupportModel by lazy {
        createSupportModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun identifyPart(
        partNumber: String,
        manufacturer: String,
        equipmentModel: String,
        serialNumber: String,
        errorCode: String,
        issueDescription: String,
        attachedImages: List<Bitmap>,
        catalog: List<SparePart>
    ): AiPartsFinderResult {
        val catalogDigest = catalog.joinToString("\n") { p ->
            "- id=${p.id} | partNumber=${p.partNumber} | name=${p.name} | mfr=${p.manufacturer} | cat=${p.equipmentCategory.titleEn} | compat=${p.compatibleEquipment.joinToString("; ")}"
        }

        val promptContent = content {
            text(
                """
                CUSTOMER ENQUIRY INPUT:
                - OEM Part Number: ${partNumber.ifBlank { "Not provided" }}
                - Manufacturer / Brand: ${manufacturer.ifBlank { "Not provided" }}
                - Equipment Model: ${equipmentModel.ifBlank { "Not provided" }}
                - Serial Number: ${serialNumber.ifBlank { "Not provided" }}
                - Error Code: ${errorCode.ifBlank { "Not provided" }}
                - Issue / Part Description: ${issueDescription.ifBlank { "Not provided" }}
                - Uploaded Photos Count: ${attachedImages.size}

                CONNECTED ENERGIA COOLING CATALOGUE (ONLY match against IDs in this list):
                $catalogDigest
                """.trimIndent()
            )
            attachedImages.forEach { bitmap ->
                image(bitmap)
            }
        }

        val jsonString = runWithFallback(primaryPartsModel, fallbackPartsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        return parsePartsFinderJson(jsonString, catalog)
    }

    /**
     * Pure JSON parser exposed for deterministic Robolectric/unit verification of the
     * OCR -> AI Parts Finder -> Quotation Request pipeline.
     */
    fun parsePartsFinderJson(jsonString: String, catalog: List<SparePart>): AiPartsFinderResult {
        val json = JSONObject(jsonString)
        val rawStatus = json.optString("matchStatus", AiMatchStatus.ADDITIONAL_INFO_REQUIRED.name)
        val parsedStatus = AiMatchStatus.fromRaw(rawStatus)
        val matchedId = json.optString("matchedCataloguePartId", "").trim()
        val matchedPart = catalog.firstOrNull { it.id == matchedId }

        // Safety invariant: never claim VERIFIED_MATCH if no actual catalogue part exists
        val safeStatus = if (parsedStatus == AiMatchStatus.VERIFIED_MATCH && matchedPart == null) {
            AiMatchStatus.ADDITIONAL_INFO_REQUIRED
        } else {
            parsedStatus
        }

        val missingArray = json.optJSONArray("informationStillRequired")
        val missingInfo = buildList {
            if (missingArray != null) {
                for (i in 0 until missingArray.length()) {
                    missingArray.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
            if (safeStatus == AiMatchStatus.ADDITIONAL_INFO_REQUIRED && isEmpty()) {
                add("Clear photo of equipment nameplate (model & serial)")
                add("Photo of existing spare-part label or OEM part number")
            }
        }

        val summary = json.optString("engineeringSummary", "").trim().ifBlank {
            UNCONFIRMED_ENGINEERING_MESSAGE
        }
        val finalSummary = if (safeStatus == AiMatchStatus.ADDITIONAL_INFO_REQUIRED && matchedPart == null) {
            UNCONFIRMED_ENGINEERING_MESSAGE
        } else {
            summary
        }

        return AiPartsFinderResult(
            matchStatus = safeStatus,
            extractedOcrText = json.optString("extractedOcrText", "").trim(),
            detectedPartNumber = json.optString("detectedPartNumber", "").trim().ifBlank { null },
            detectedManufacturer = json.optString("detectedManufacturer", "").trim().ifBlank { null },
            detectedModel = json.optString("detectedModel", "").trim().ifBlank { null },
            detectedSerial = json.optString("detectedSerial", "").trim().ifBlank { null },
            detectedErrorCode = json.optString("detectedErrorCode", "").trim().ifBlank { null },
            matchedPart = matchedPart,
            informationStillRequired = missingInfo,
            engineeringSummary = finalSummary,
            needsHumanEscalation = safeStatus != AiMatchStatus.VERIFIED_MATCH
        )
    }

    suspend fun askCustomerService(
        userMessage: String,
        recentQuotations: List<QuotationRequest>,
        catalog: List<SparePart>
    ): AiSupportReply {
        val quotesContext = if (recentQuotations.isEmpty()) {
            "No signed-in quotation requests."
        } else {
            recentQuotations.take(5).joinToString("\n") {
                "- Ref ${it.referenceNumber}: part=${it.partNumber}, status=${it.parsedStatus.labelEn}, quotedAed=${it.quotedPriceAed ?: "Pending"}"
            }
        }

        val partsContext = catalog.take(10).joinToString("\n") {
            "- ${it.partNumber}: ${it.name} (${it.manufacturer}), Price=${it.priceAed?.let { p -> "AED $p" } ?: "Request Quotation"}"
        }

        val prompt = """
            Customer message: $userMessage

            Customer's active quotation requests:
            $quotesContext

            Connected catalogue summary:
            $partsContext
        """.trimIndent()

        val jsonString = runWithFallback(primarySupportModel, fallbackSupportModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        return parseSupportReplyJson(jsonString, userMessage)
    }

    fun parseSupportReplyJson(jsonString: String, originalMessage: String): AiSupportReply {
        val json = JSONObject(jsonString)
        val reply = json.optString("reply", "").trim()
            .ifBlank { "Let me connect you with an Energia Cooling specialist who can confirm this for you." }
        var needsTransfer = json.optBoolean("requiresHumanTransfer", false)
        var reason = json.optString("transferReason", "").trim().ifBlank { null }

        // Deterministic safety guardrail for mandatory escalation triggers
        val lower = originalMessage.lowercase()
        val mandatoryTrigger = when {
            listOf("refund", "payment", "invoice", "charged", "billing").any { it in lower } ->
                "Payment or refund support requires an Energia Cooling specialist."
            listOf("complaint", "angry", "damaged", "wrong part", "terrible", "delay").any { it in lower } ->
                "Customer complaint — escalating directly to Energia Cooling support."
            listOf("safety", "leak", "fire", "voltage", "wiring", "refrigerant pressure", "high voltage").any { it in lower } ->
                "Technical/safety decision requires a certified HVAC engineer."
            else -> null
        }
        if (mandatoryTrigger != null) {
            needsTransfer = true
            reason = reason ?: mandatoryTrigger
        }

        return AiSupportReply(
            text = reply,
            requiresHumanTransfer = needsTransfer,
            transferReason = reason
        )
    }
}
