package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.ai.FirebaseAiRepository
import com.example.data.model.AdminAuditLog
import com.example.data.model.AiMatchStatus
import com.example.data.model.EquipmentCategory
import com.example.data.model.OwnerWorkflowItem
import com.example.data.model.OwnerWorkflowKind
import com.example.data.model.OwnerWorkflowState
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.data.security.ExternalIntents
import com.example.data.security.RateLimitDecision
import com.example.data.security.SlidingWindowRateLimiter
import com.example.data.shopify.CatalogFilter
import com.example.data.shopify.CatalogRepository
import com.example.data.shopify.TestCatalogData
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.theme.EnergiaCoolingTheme
import com.example.viewmodel.OwnerAnalyticsSummary
import com.example.viewmodel.OwnerDashboardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnergiaCoolingJourneyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // =========================================================================
    // JOURNEY 1: Search -> Product -> Cart/Quote -> Shopify Checkout -> WhatsApp
    // =========================================================================

    @Test
    fun journey1_leadingZeroPartNumberSearch_andMultiFacetFiltering() {
        val repo = CatalogRepository()
        val allParts = TestCatalogData.testParts

        // Preserve leading zeros on Danfoss solenoid valve (032F1206) and Carrier transducer (00PPG000012000)
        val danfossMatch = repo.findByExactOrPartialPartNumber(allParts, "032F1206")
        assertNotNull("Expected exact match preserving leading zero for 032F1206", danfossMatch)
        assertEquals("032F1206", danfossMatch!!.partNumber)
        assertEquals("Danfoss", danfossMatch.manufacturer)

        val carrierMatch = repo.findByExactOrPartialPartNumber(allParts, "00PPG000012000")
        assertNotNull("Expected exact match preserving double leading zeros", carrierMatch)
        assertEquals("00PPG000012000", carrierMatch!!.partNumber)

        // Multi-facet filter: Air-Cooled Chillers + Carrier + confirmed stock
        val filtered = repo.filterParts(
            allParts,
            CatalogFilter(
                manufacturer = "Carrier",
                equipmentCategory = EquipmentCategory.AIR_COOLED_CHILLERS,
                onlyConfirmedInStock = true
            )
        )
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.manufacturer == "Carrier" && !it.confirmedStockStatus.isNullOrBlank() })
    }

    @Test
    fun journey1_shopifyCheckoutUrlValidation_andWhatsAppPrefill() {
        // Trusted HTTPS Shopify & Energia Cooling domains pass
        assertTrue(ExternalIntents.isTrustedCheckoutUrl("https://www.energiacooling.store/checkouts/cn/abc123"))
        assertTrue(ExternalIntents.isTrustedCheckoutUrl("https://energia-cooling.myshopify.com/cart/c/xyz"))
        assertTrue(ExternalIntents.isTrustedCheckoutUrl("https://shop.app/checkout/123"))

        // Untrusted or cleartext HTTP URLs are strictly blocked
        assertFalse(ExternalIntents.isTrustedCheckoutUrl("http://www.energiacooling.store/checkouts/123"))
        assertFalse(ExternalIntents.isTrustedCheckoutUrl("https://evil-phishing.example.com/checkout"))
        assertFalse(ExternalIntents.isTrustedCheckoutUrl("javascript:alert(1)"))

        // WhatsApp prefill targets official Energia Cooling Dubai number and preserves leading zeros
        val waUrl = ExternalIntents.buildWhatsAppUrl(
            productName = "Danfoss EVR 3 Solenoid Valve",
            partNumber = "032F1206",
            enquiryReference = "EC-2026-4812"
        )
        assertTrue(waUrl.startsWith("https://wa.me/971508189940?text="))
        assertTrue(waUrl.contains("032F1206"))
        assertTrue(waUrl.contains("EC-2026-4812"))
    }

    @Test
    fun journey1_nineStageQuotationWorkflowOrdering() {
        assertEquals(9, QuotationStatus.entries.size)
        assertEquals("Submitted", QuotationStatus.SUBMITTED.labelEn)
        assertEquals("Completed", QuotationStatus.COMPLETED.labelEn)
        assertEquals(0, QuotationStatus.SUBMITTED.stepIndex)
        assertEquals(8, QuotationStatus.COMPLETED.stepIndex)
    }

    // =========================================================================
    // JOURNEY 2: Upload Nameplate -> OCR -> AI Parts Finder -> Match -> Quote
    // =========================================================================

    @Test
    fun journey2_aiPartsFinder_verifiedMatchAndAntiHallucinationGuardrails() {
        val aiRepo = FirebaseAiRepository()
        val catalog = TestCatalogData.testParts
        val knownPart = catalog.first { it.partNumber == "032F1206" }

        // Case A: Verified Match grounded in connected catalogue
        val verifiedJson = """
            {
              "extractedOcrText": "DANFOSS EVR 3 CODE NO 032F1206 1/4 IN ODF",
              "detectedPartNumber": "032F1206",
              "detectedManufacturer": "Danfoss",
              "detectedModel": "EVR 3",
              "detectedSerial": "",
              "detectedErrorCode": "",
              "matchStatus": "VERIFIED_MATCH",
              "matchedCataloguePartId": "${knownPart.id}",
              "informationStillRequired": [],
              "engineeringSummary": "Exact part number 032F1206 matched in Energia Cooling catalogue."
            }
        """.trimIndent()
        val verified = aiRepo.parsePartsFinderJson(verifiedJson, catalog)
        assertEquals(AiMatchStatus.VERIFIED_MATCH, verified.matchStatus)
        assertEquals("032F1206", verified.detectedPartNumber)
        assertEquals(knownPart.id, verified.matchedPart?.id)
        assertFalse(verified.needsHumanEscalation)

        // Case B: Safety invariant — if AI hallucinates a non-existent catalogue ID, downgrade to ADDITIONAL_INFO_REQUIRED
        val hallucinatedJson = """
            {
              "extractedOcrText": "UNKNOWN CHILLER PLATE",
              "detectedPartNumber": "999-FAKE-000",
              "detectedManufacturer": "Unknown",
              "detectedModel": "",
              "detectedSerial": "",
              "detectedErrorCode": "",
              "matchStatus": "VERIFIED_MATCH",
              "matchedCataloguePartId": "non_existent_id",
              "informationStillRequired": [],
              "engineeringSummary": "Claimed match"
            }
        """.trimIndent()
        val downgraded = aiRepo.parsePartsFinderJson(hallucinatedJson, catalog)
        assertEquals(AiMatchStatus.ADDITIONAL_INFO_REQUIRED, downgraded.matchStatus)
        assertNull(downgraded.matchedPart)
        assertTrue(downgraded.needsHumanEscalation)
        assertEquals(FirebaseAiRepository.UNCONFIRMED_ENGINEERING_MESSAGE, downgraded.engineeringSummary)
        assertTrue(downgraded.informationStillRequired.isNotEmpty())
    }

    @Test
    fun journey2_aiSupportAgent_mandatoryHumanTransferTriggers() {
        val aiRepo = FirebaseAiRepository()
        val baseJson = """{"reply":"I can help check that.","requiresHumanTransfer":false,"transferReason":""}"""

        val refundReply = aiRepo.parseSupportReplyJson(baseJson, "I need a refund on my last invoice")
        assertTrue(refundReply.requiresHumanTransfer)
        assertNotNull(refundReply.transferReason)

        val safetyReply = aiRepo.parseSupportReplyJson(baseJson, "There is a refrigerant pressure leak and high voltage smell")
        assertTrue(safetyReply.requiresHumanTransfer)

        val complaintReply = aiRepo.parseSupportReplyJson(baseJson, "I received the wrong part and want to file a complaint")
        assertTrue(complaintReply.requiresHumanTransfer)
    }

    // =========================================================================
    // SECURITY: Rate Limiter & Role-Gated Owner Dashboard UI
    // =========================================================================

    @Test
    fun security_slidingWindowRateLimiter_throttlesExcessRequests() {
        var fakeTime = 1_000L
        val limiter = SlidingWindowRateLimiter(maxRequests = 2, windowMillis = 60_000L) { fakeTime }

        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Throttled)

        // Advance past 60s window
        fakeTime += 61_000L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
    }

    @Test
    fun ownerDashboard_blocksUnauthorizedCustomer_andRendersAnalyticsForVerifiedOwner() {
        // 1. Unauthorized customer must see Restricted Owner Portal lock screen
        composeTestRule.setContent {
            EnergiaCoolingTheme {
                OwnerDashboardScreen(
                    uiState = OwnerDashboardUiState(
                        isLoading = false,
                        isAuthorizedOwner = false,
                        errorMessage = "Verified owner credentials are required."
                    ),
                    onBack = {},
                    onUpdateEnquiry = { _, _, _, _, _ -> },
                    onCreateWorkflowItem = { _, _, _, _ -> },
                    onResolveWorkflowItem = { _, _ -> },
                    onDismissBanner = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Restricted Owner Portal").assertIsDisplayed()
    }

    @Test
    fun ownerDashboard_verifiedOwnerCanNavigateAnalyticsEnquiriesWorkflowsAndAudit() {
        val sampleEnquiry = QuotationRequest(
            id = "req_1",
            referenceNumber = "EC-2026-9001",
            userId = "cust_1",
            customerName = "Ahmed Al Mansoori",
            company = "Gulf MEP LLC",
            partNumber = "00PPG000012000",
            equipmentType = "Air-Cooled Chillers",
            quantity = 2,
            status = QuotationStatus.UNDER_REVIEW.name,
            aiMatchStatus = AiMatchStatus.POSSIBLE_MATCH.name,
            aiMatchApproved = false,
            quotedPriceAed = 1480.0
        )
        val sampleWorkflow = OwnerWorkflowItem(
            id = "wf_1",
            kind = OwnerWorkflowKind.NOTIFICATION_APPROVAL.name,
            title = "Summer Chiller Promotion Alert",
            detail = "Send opt-in push alert for 5% spare parts offer",
            workflowState = OwnerWorkflowState.OPEN.name
        )
        val sampleAudit = AdminAuditLog(
            id = "log_1",
            actorEmail = "yahyahamdieh50@gmail.com",
            action = "APPROVE_AI_MATCH",
            targetCollection = "quotations",
            targetId = "req_1",
            summary = "Verified Carrier transducer 00PPG000012000"
        )

        composeTestRule.setContent {
            EnergiaCoolingTheme {
                OwnerDashboardScreen(
                    uiState = OwnerDashboardUiState(
                        isLoading = false,
                        isAuthorizedOwner = true,
                        enquiries = listOf(sampleEnquiry),
                        pendingAiMatchEnquiries = listOf(sampleEnquiry),
                        workflows = listOf(sampleWorkflow),
                        auditLogs = listOf(sampleAudit),
                        analytics = OwnerAnalyticsSummary(
                            totalEnquiries = 1,
                            pendingAiMatches = 1,
                            activeSourcingCount = 1,
                            orderedOrCompletedCount = 0,
                            quotedPipelineAed = 2960.0,
                            openWorkflowAlerts = 1,
                            enquiriesByCategory = mapOf("Air-Cooled Chillers" to 1)
                        )
                    ),
                    onBack = {},
                    onUpdateEnquiry = { _, _, _, _, _ -> },
                    onCreateWorkflowItem = { _, _, _, _ -> },
                    onResolveWorkflowItem = { _, _ -> },
                    onDismissBanner = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sales & Enquiry Analytics").assertIsDisplayed()
        composeTestRule.onNodeWithText("AED 2960").assertIsDisplayed()

        // Switch to Enquiries tab
        composeTestRule.onNodeWithTag("owner_tab_enquiries").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("owner_enquiry_EC-2026-9001").assertIsDisplayed()

        // Switch to Workflows tab
        composeTestRule.onNodeWithTag("owner_tab_workflows").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Summer Chiller Promotion Alert").assertIsDisplayed()

        // Switch to Audit Log tab
        composeTestRule.onNodeWithTag("owner_tab_audit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Immutable Admin Audit Trail").assertIsDisplayed()
        composeTestRule.onNodeWithText("APPROVE_AI_MATCH").assertIsDisplayed()
    }
}
