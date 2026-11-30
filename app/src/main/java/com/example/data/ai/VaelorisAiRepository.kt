package com.example.data.ai

import android.graphics.Bitmap
import com.example.model.ExtractedDate
import com.example.model.ExtractedEntity
import com.example.model.ExtractedLineItem
import com.example.model.ExtractedMetric
import com.example.model.ExtractedReport
import com.example.model.ServiceMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import org.json.JSONArray
import org.json.JSONObject

class VaelorisAiRepository {

    private val extractionSchema = Schema.obj(
        properties = mapOf(
            "documentTitle" to Schema.string(description = "Concise title of the analyzed document or receipt"),
            "documentType" to Schema.string(description = "Category such as Invoice, Receipt, Ledger, Contract, or Report"),
            "summaryNote" to Schema.string(description = "One-sentence factual summary of what was extracted"),
            "entities" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Entity name or role (e.g., Vendor, GSTIN, Client)"),
                        "value" to Schema.string(description = "Exact extracted value from source"),
                        "category" to Schema.string(description = "Entity category (Organization, Person, ID, Location, Status)")
                    )
                ),
                description = "Key named entities and identifiers found explicitly in the source"
            ),
            "dates" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "event" to Schema.string(description = "What the date refers to (e.g., Invoice Date, Due Date)"),
                        "date" to Schema.string(description = "Exact date string from source")
                    )
                ),
                description = "Explicit dates or timeframes mentioned in the source"
            ),
            "metrics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Metric or total label (e.g., Subtotal, IGST, Grand Total)"),
                        "value" to Schema.string(description = "Exact numeric or currency value"),
                        "unit" to Schema.string(description = "Currency or unit (e.g., INR, %, units, or empty)")
                    )
                ),
                description = "Key numeric figures, taxes, totals, and counts"
            ),
            "lineItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "description" to Schema.string(description = "Item or service description"),
                        "quantity" to Schema.string(description = "Quantity or count if stated, otherwise N/A"),
                        "amount" to Schema.string(description = "Line item amount or rate")
                    )
                ),
                description = "Extracted itemized rows or entries"
            ),
            "missingOrUnclearFields" to Schema.array(
                items = Schema.string(),
                description = "Expected fields that are absent, blank, or illegible in the source—never guessed"
            )
        )
    )

    private val extractionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = extractionSchema
                temperature = 0.1f
            },
            systemInstruction = content {
                text(
                    "You are Vaeloris Data Extraction Engine. Extract ONLY explicitly stated entities, " +
                        "numbers, dates, metrics, and line items from the provided text or image into the " +
                        "JSON schema. NEVER guess, infer, or fabricate missing fields. If an expected field " +
                        "(such as payment method, tax ID, or quantity) is absent or illegible, record its " +
                        "name in missingOrUnclearFields."
                )
            }
        )
    }

    private val summarizationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.3f
            },
            systemInstruction = content {
                text(
                    "You are Vaeloris Executive Summarization Engine. Condense long text, memos, or " +
                        "document images into concise, executive-ready bullet points highlighting key metrics " +
                        "and priority action items. Use clear Markdown sections:\n" +
                        "## Executive Summary\n" +
                        "## Key Metrics & Facts\n" +
                        "## Priority Action Items\n" +
                        "Keep bullets crisp, quantified, and free of filler."
                )
            }
        )
    }

    private val analysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
            },
            systemInstruction = content {
                text(
                    "You are Vaeloris Data & Financial Analysis Engine. Analyze raw business numbers, " +
                        "ledgers, or receipt images. Calculate exact totals, gross and net profit margins, " +
                        "and percentage shares. Use Indian Rupee formatting with the ₹ symbol (e.g. ₹1,24,500) " +
                        "where Indian currency or unspecified ₹ figures apply. Identify operational bottlenecks, " +
                        "waste, or leakage, and provide actionable recommendations. Use clear Markdown sections:\n" +
                        "## Financial Totals & Margins\n" +
                        "## Channel & Cost Breakdown (%)\n" +
                        "## Bottlenecks & Waste Identified\n" +
                        "## Actionable Recommendations"
                )
            }
        )
    }

    private val modelingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.25f
            },
            systemInstruction = content {
                text(
                    "You are Vaeloris Quantitative Modeling Engine. Build step-by-step financial forecasts, " +
                        "inventory/staffing models, or recommend the best predictive ML/statistical model with " +
                        "explicit equations, transparent assumptions, and worked math. Format Indian Rupee values " +
                        "with ₹ where applicable. Use clear Markdown sections:\n" +
                        "## Model Selection & Rationale\n" +
                        "## Core Variables & Assumptions\n" +
                        "## Step-by-Step Math & Forecast\n" +
                        "## Sensitivity & Decision Recommendation"
                )
            }
        )
    }

    suspend fun runExtraction(
        inputText: String,
        receiptBitmap: Bitmap?
    ): Pair<ExtractedReport, String> {
        val promptContent = buildPromptContent(
            inputText = inputText,
            receiptBitmap = receiptBitmap,
            fallbackImagePrompt = "Extract all explicit entities, numbers, dates, metrics, and line items from this receipt or document image without guessing missing fields."
        )
        val buffer = StringBuilder()
        extractionModel.generateContentStream(promptContent).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        val rawJsonString = buffer.toString().trim()
        if (rawJsonString.isEmpty()) {
            throw IllegalStateException("Vaeloris Extraction returned an empty response.")
        }
        val json = JSONObject(rawJsonString)
        val report = parseExtractedReport(json)
        return report to json.toString(2)
    }

    fun streamReport(
        mode: ServiceMode,
        inputText: String,
        receiptBitmap: Bitmap?
    ): Flow<String> {
        val model = when (mode) {
            ServiceMode.EXTRACTION -> extractionModel
            ServiceMode.SUMMARIZATION -> summarizationModel
            ServiceMode.ANALYSIS -> analysisModel
            ServiceMode.MODELING -> modelingModel
        }
        val fallbackPrompt = when (mode) {
            ServiceMode.EXTRACTION -> "Extract structured data from this image."
            ServiceMode.SUMMARIZATION -> "Summarize this document image into executive bullet points, key metrics, and action items."
            ServiceMode.ANALYSIS -> "Analyze the numbers and expenses in this document image, calculate totals/margins in ₹ where applicable, and identify waste."
            ServiceMode.MODELING -> "Build a quantitative forecast or predictive model based on the figures in this image."
        }
        val promptContent = buildPromptContent(
            inputText = inputText,
            receiptBitmap = receiptBitmap,
            fallbackImagePrompt = fallbackPrompt
        )
        return model.generateContentStream(promptContent).mapNotNull { chunk ->
            chunk.text
        }
    }

    private fun buildPromptContent(
        inputText: String,
        receiptBitmap: Bitmap?,
        fallbackImagePrompt: String
    ): Content = content {
        if (receiptBitmap != null) {
            image(receiptBitmap)
        }
        val cleanedText = inputText.trim()
        if (cleanedText.isNotEmpty()) {
            text(cleanedText)
        } else {
            text(fallbackImagePrompt)
        }
    }

    fun parseExtractedReport(json: JSONObject): ExtractedReport {
        val entities = json.optJSONArray("entities").mapObjects { item ->
            ExtractedEntity(
                label = item.optString("label", "Field"),
                value = item.optString("value", "—"),
                category = item.optString("category", "General")
            )
        }
        val dates = json.optJSONArray("dates").mapObjects { item ->
            ExtractedDate(
                event = item.optString("event", "Date"),
                date = item.optString("date", "—")
            )
        }
        val metrics = json.optJSONArray("metrics").mapObjects { item ->
            ExtractedMetric(
                label = item.optString("label", "Metric"),
                value = item.optString("value", "—"),
                unit = item.optString("unit", "")
            )
        }
        val lineItems = json.optJSONArray("lineItems").mapObjects { item ->
            ExtractedLineItem(
                description = item.optString("description", "Item"),
                quantity = item.optString("quantity", "N/A"),
                amount = item.optString("amount", "—")
            )
        }
        val missingArray = json.optJSONArray("missingOrUnclearFields")
        val missingFields = buildList {
            if (missingArray != null) {
                for (i in 0 until missingArray.length()) {
                    val value = missingArray.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }
        return ExtractedReport(
            documentTitle = json.optString("documentTitle", "Extracted Intelligence Report"),
            documentType = json.optString("documentType", "Document"),
            summaryNote = json.optString("summaryNote", ""),
            entities = entities,
            dates = dates,
            metrics = metrics,
            lineItems = lineItems,
            missingOrUnclearFields = missingFields
        )
    }

    private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val obj = optJSONObject(i) ?: continue
                add(transform(obj))
            }
        }
    }

    companion object {
        private const val MODEL_NAME = "gemini-3.8-flash"
    }
}
