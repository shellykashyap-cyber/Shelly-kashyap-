package com.example

import com.example.model.ExtractedDate
import com.example.model.ExtractedEntity
import com.example.model.ExtractedLineItem
import com.example.model.ExtractedMetric
import com.example.model.ExtractedReport
import com.example.model.ServiceMode
import com.example.util.ReportExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaelorisLogicTest {

    @Test
    fun `all service modes provide non-empty demo data`() {
        ServiceMode.entries.forEach { mode ->
            assertTrue("Demo data missing for $mode", mode.demoData.isNotBlank())
        }
        assertTrue(ServiceMode.ANALYSIS.demoData.contains("₹"))
    }

    @Test
    fun `formatExtractedReportAsText includes entities, metrics, dates, items, and missing fields`() {
        val report = ExtractedReport(
            documentTitle = "Apex Vendor Invoice",
            documentType = "Invoice",
            summaryNote = "GPU cluster invoice from Apex Cloud.",
            entities = listOf(
                ExtractedEntity(
                    label = "Vendor",
                    value = "Apex Cloud Pvt. Ltd.",
                    category = "Organization"
                )
            ),
            dates = listOf(
                ExtractedDate(event = "Invoice Date", date = "18 Nov 2026")
            ),
            metrics = listOf(
                ExtractedMetric(label = "Grand Total", value = "83,190.00", unit = "INR")
            ),
            lineItems = listOf(
                ExtractedLineItem(
                    description = "GPU Inference Node",
                    quantity = "2",
                    amount = "₹48,500.00"
                )
            ),
            missingOrUnclearFields = listOf("Purchase Order Number")
        )

        val formatted = ReportExportHelper.formatExtractedReportAsText(report)
        assertTrue(formatted.contains("Apex Vendor Invoice (Invoice)"))
        assertTrue(formatted.contains("Apex Cloud Pvt. Ltd."))
        assertTrue(formatted.contains("18 Nov 2026"))
        assertTrue(formatted.contains("83,190.00 INR"))
        assertTrue(formatted.contains("GPU Inference Node"))
        assertTrue(formatted.contains("Purchase Order Number"))
        assertEquals(4, ServiceMode.entries.size)
    }
}
