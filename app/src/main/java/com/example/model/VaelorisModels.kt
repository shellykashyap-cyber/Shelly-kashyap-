package com.example.model

import androidx.compose.runtime.Immutable

enum class ServiceMode(
    val title: String,
    val shortTitle: String,
    val badge: String,
    val subtitle: String,
    val inputHint: String,
    val demoData: String
) {
    EXTRACTION(
        title = "Data Extraction",
        shortTitle = "Extract",
        badge = "SCHEMA JSON",
        subtitle = "Extract key entities, numbers, dates & line items without guessing missing fields.",
        inputHint = "Paste raw invoices, receipts, emails, or attach a receipt photo…",
        demoData = """
            TAX INVOICE / VENDOR RECEIPT
            Vendor: Apex Cloud & Infra Pvt. Ltd. (GSTIN: 29AABCA4821M1Z5)
            Invoice No: VLR-2026-0842 | Date: 18 Nov 2026
            Billed To: Vaeloris Analytics Studio, Indiranagar, Bengaluru
            
            Line Items:
            1. Dedicated GPU Inference Node (A100 Cluster) | Qty: 2 | ₹48,500.00
            2. High-Throughput Vector Storage (4 TB NVMe) | Qty: 1 | ₹14,200.00
            3. Managed API Gateway & Telemetry Add-on | Qty: 1 | ₹7,800.00
            
            Subtotal: ₹70,500.00
            IGST (18%): ₹12,690.00
            Grand Total: ₹83,190.00
            Payment Terms: Net 15 Days | Due Date: 03 Dec 2026
            Status: Pending Approval
        """.trimIndent()
    ),
    SUMMARIZATION(
        title = "Data Summarization",
        shortTitle = "Summarize",
        badge = "EXEC BRIEF",
        subtitle = "Condense long reports into executive-ready bullets highlighting metrics & actions.",
        inputHint = "Paste meeting transcripts, quarterly memos, research briefs, or reports…",
        demoData = """
            Q3 FY26 Operations & Product Review — Vaeloris Enterprise Suite
            During Q3, customer onboarding time dropped from 14 days to 6.5 days after launching automated schema templates across 42 mid-market logistics clients. Monthly recurring revenue grew 24% QoQ to ₹38.4L, though cloud inference costs rose 19% due to uncached batch runs on legacy endpoints. Support tickets spiked 31% in October following the CSV importer update, primarily around malformed UTF-8 headers; engineering shipped a hotfix on Nov 4 reducing ticket volume by 62%. Key blockers remaining for Q4: (1) enterprise SSO audit sign-off due Dec 10, (2) hiring two senior data engineers for the Bengaluru pod, and (3) migrating 18 legacy accounts off v1 pipelines before Jan 15. Leadership approved a ₹6.5L automation sprint to cut token waste by 30%.
        """.trimIndent()
    ),
    ANALYSIS(
        title = "Data Analysis",
        shortTitle = "Analyze",
        badge = "₹ AUDIT",
        subtitle = "Calculate totals, profit margins, percentages (₹) & pinpoint bottlenecks or waste.",
        inputHint = "Paste sales ledgers, P&L figures, expenses, or operational metrics…",
        demoData = """
            Monthly Store & D2C Performance Ledger — October 2026
            Gross Revenue:
            - Direct Web Storefront: ₹12,40,000 (1,550 orders)
            - Marketplace Channel A: ₹6,80,000 (920 orders)
            - B2B Wholesale Bulk: ₹4,30,000 (18 orders)
            
            Direct Costs & Expenses:
            - Cost of Goods Sold (COGS): ₹11,95,000
            - Marketplace Commissions & Penalties: ₹1,76,800
            - Performance Ad Spend (ROAS 2.3x on Web): ₹3,20,000
            - Return-to-Origin (RTO) & Reverse Logistics Waste: ₹1,42,000 (18% RTO on COD orders)
            - Warehouse Packing & Staff Overtime: ₹1,65,000 (₹42,000 overtime due to evening dispatch backlog)
            - SaaS & Payment Gateway Fees: ₹58,400
        """.trimIndent()
    ),
    MODELING(
        title = "Data Modeling",
        shortTitle = "Model",
        badge = "FORECAST",
        subtitle = "Build step-by-step financial forecasts, staffing models & predictive ML guidance.",
        inputHint = "Paste historical series, growth assumptions, staffing targets, or ML problem…",
        demoData = """
            6-Month Demand & Staffing Scenario (Vaeloris Fulfillment Hub):
            Monthly Order Volume (May–Oct): 4,200 | 4,650 | 5,100 | 5,480 | 6,050 | 6,700
            Average Order Value (AOV): ₹1,450 | Gross Margin before ops: 38%
            Current Team: 12 packers (each handles 24 orders/shift, 25 shifts/month)
            Cost per packer: ₹22,000/month | Overtime cost: ₹180/order above capacity
            Upcoming Q4 Festive Spike: Expected +28% demand lift in Nov & Dec, normalizing to +10% baseline in Jan.
            Goal: Forecast Nov–Jan revenue & gross profit, determine optimal full-time hires vs overtime, and recommend the best statistical/ML forecasting model for 2027.
        """.trimIndent()
    )
}

enum class ExtractionViewMode {
    CARDS,
    JSON
}

@Immutable
data class ExtractedEntity(
    val label: String,
    val value: String,
    val category: String
)

@Immutable
data class ExtractedDate(
    val event: String,
    val date: String
)

@Immutable
data class ExtractedMetric(
    val label: String,
    val value: String,
    val unit: String
)

@Immutable
data class ExtractedLineItem(
    val description: String,
    val quantity: String,
    val amount: String
)

@Immutable
data class ExtractedReport(
    val documentTitle: String,
    val documentType: String,
    val summaryNote: String,
    val entities: List<ExtractedEntity>,
    val dates: List<ExtractedDate>,
    val metrics: List<ExtractedMetric>,
    val lineItems: List<ExtractedLineItem>,
    val missingOrUnclearFields: List<String>
)

sealed interface OutputState {
    data object Idle : OutputState
    data object Loading : OutputState
    data class Streaming(
        val mode: ServiceMode,
        val markdownText: String
    ) : OutputState

    data class SuccessMarkdown(
        val mode: ServiceMode,
        val markdownText: String,
        val reportTitle: String
    ) : OutputState

    data class SuccessExtraction(
        val report: ExtractedReport,
        val rawJson: String
    ) : OutputState

    data class Error(
        val message: String
    ) : OutputState
}
