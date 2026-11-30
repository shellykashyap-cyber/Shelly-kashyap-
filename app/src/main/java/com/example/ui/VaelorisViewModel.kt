package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.VaelorisAiRepository
import com.example.data.local.ReportEntity
import com.example.data.local.ReportHistoryRepository
import com.example.data.local.VaelorisDatabase
import com.example.model.ExtractionViewMode
import com.example.model.OutputState
import com.example.model.ServiceMode
import com.example.security.AppCheckStatus
import com.example.security.diagnoseAppCheckFailure
import com.example.security.verifyAppCheckTokenForInference
import com.example.util.FileUtils
import com.example.util.ImageUtils
import com.example.util.ReportExportHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

private const val TAG = "VaelorisViewModel"
private const val AI_TIMEOUT_MS = 60_000L

@Immutable
data class WorkspaceUiState(
    val activeMode: ServiceMode = ServiceMode.EXTRACTION,
    val inputText: String = "",
    val uploadedFileName: String? = null,
    val isLoadingFile: Boolean = false,
    val attachedBitmap: Bitmap? = null,
    val isLoadingImage: Boolean = false,
    val extractionViewMode: ExtractionViewMode = ExtractionViewMode.CARDS,
    val outputState: OutputState = OutputState.Idle,
    val isHeroExpanded: Boolean = true,
    val historyFilter: ServiceMode? = null,
    val lastGeneratedAtMillis: Long? = null
)

class VaelorisViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository = VaelorisAiRepository()
    private val historyRepository = ReportHistoryRepository(
        VaelorisDatabase.getInstance(application).reportDao()
    )

    private val _uiState = MutableStateFlow(WorkspaceUiState())
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    val historyReports: StateFlow<List<ReportEntity>> = historyRepository.allReports
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private var activeInferenceJob: Job? = null

    init {
        viewModelScope.launch {
            withTimeoutOrNull(15_000L) {
                verifyAppCheckTokenForInference()
            }
        }
    }

    fun selectMode(mode: ServiceMode) {
        _uiState.update { state ->
            state.copy(
                activeMode = mode,
                outputState = if (state.outputState is OutputState.Error) OutputState.Idle else state.outputState
            )
        }
    }

    fun updateInputText(newText: String) {
        _uiState.update { it.copy(inputText = newText) }
    }

    fun loadDemoDataForActiveMode() {
        _uiState.update { state ->
            state.copy(
                inputText = state.activeMode.demoData,
                uploadedFileName = null,
                attachedBitmap = null
            )
        }
    }

    fun clearInput() {
        _uiState.update {
            it.copy(
                inputText = "",
                uploadedFileName = null,
                attachedBitmap = null,
                outputState = OutputState.Idle
            )
        }
    }

    fun uploadTextFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFile = true) }
            try {
                val loaded = FileUtils.readTextFileFromUri(getApplication(), uri)
                _uiState.update {
                    it.copy(
                        inputText = loaded.content,
                        uploadedFileName = loaded.fileName,
                        isLoadingFile = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read uploaded text/csv file", e)
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        outputState = OutputState.Error("Could not read the selected file. Please choose a valid .csv or .txt file.")
                    )
                }
            }
        }
    }

    fun clearUploadedFile() {
        _uiState.update {
            it.copy(
                uploadedFileName = null,
                inputText = ""
            )
        }
    }

    fun attachReceiptPhoto(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true) }
            try {
                val bitmap = ImageUtils.loadScaledBitmap(getApplication(), uri)
                _uiState.update {
                    it.copy(
                        attachedBitmap = bitmap,
                        isLoadingImage = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected receipt image", e)
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        outputState = OutputState.Error("Could not read the selected image. Please try another photo.")
                    )
                }
            }
        }
    }

    fun clearAttachedPhoto() {
        _uiState.update { it.copy(attachedBitmap = null) }
    }

    fun setExtractionViewMode(viewMode: ExtractionViewMode) {
        _uiState.update { it.copy(extractionViewMode = viewMode) }
    }

    fun toggleHeroExpanded() {
        _uiState.update { it.copy(isHeroExpanded = !it.isHeroExpanded) }
    }

    fun setHistoryFilter(mode: ServiceMode?) {
        _uiState.update { it.copy(historyFilter = mode) }
    }

    fun runVaelorisAi() {
        val currentState = _uiState.value
        val trimmedInput = currentState.inputText.trim()
        val bitmap = currentState.attachedBitmap
        if (trimmedInput.isEmpty() && bitmap == null) {
            _uiState.update {
                it.copy(outputState = OutputState.Error("Enter raw text or attach a receipt photo to run Vaeloris AI."))
            }
            return
        }

        activeInferenceJob?.cancel()
        val mode = currentState.activeMode

        activeInferenceJob = viewModelScope.launch {
            _uiState.update { it.copy(outputState = OutputState.Loading) }
            try {
                val appCheckResult = withTimeoutOrNull(25_000L) {
                    verifyAppCheckTokenForInference()
                }
                if (appCheckResult == null) {
                    _uiState.update {
                        it.copy(
                            outputState = OutputState.Error(
                                "App Check verification timed out after 25s (${AppCheckStatus.summary}). Please check internet connection and retry."
                            )
                        )
                    }
                    return@launch
                }
                val appCheckError = appCheckResult.exceptionOrNull()
                if (appCheckError != null) {
                    _uiState.update {
                        it.copy(
                            outputState = OutputState.Error(
                                appCheckError.localizedMessage ?: "App Check verification failed."
                            )
                        )
                    }
                    return@launch
                }

                if (mode == ServiceMode.EXTRACTION) {
                    val (report, rawJson) = withTimeout(AI_TIMEOUT_MS) {
                        aiRepository.runExtraction(trimmedInput, bitmap)
                    }
                    val now = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            outputState = OutputState.SuccessExtraction(report, rawJson),
                            lastGeneratedAtMillis = now
                        )
                    }
                    persistReport(
                        mode = mode,
                        title = report.documentTitle,
                        rawInput = trimmedInput,
                        outputContent = ReportExportHelper.formatExtractedReportAsText(report),
                        rawJson = rawJson,
                        hadImage = bitmap != null,
                        createdAt = now
                    )
                } else {
                    val buffer = StringBuilder()
                    withTimeout(AI_TIMEOUT_MS) {
                        aiRepository.streamReport(mode, trimmedInput, bitmap).collect { chunk ->
                            buffer.append(chunk)
                            _uiState.update {
                                it.copy(
                                    outputState = OutputState.Streaming(
                                        mode = mode,
                                        markdownText = buffer.toString()
                                    )
                                )
                            }
                        }
                    }
                    val finalText = buffer.toString().trim()
                    if (finalText.isEmpty()) {
                        _uiState.update {
                            it.copy(outputState = OutputState.Error("Gemini returned an empty report. Please try again."))
                        }
                    } else {
                        val now = System.currentTimeMillis()
                        val derivedTitle = deriveReportTitle(mode, finalText)
                        _uiState.update {
                            it.copy(
                                outputState = OutputState.SuccessMarkdown(
                                    mode = mode,
                                    markdownText = finalText,
                                    reportTitle = derivedTitle
                                ),
                                lastGeneratedAtMillis = now
                            )
                        }
                        persistReport(
                            mode = mode,
                            title = derivedTitle,
                            rawInput = trimmedInput,
                            outputContent = finalText,
                            rawJson = null,
                            hadImage = bitmap != null,
                            createdAt = now
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vaeloris AI timed out after 60s", e)
                _uiState.update {
                    it.copy(
                        outputState = OutputState.Error(
                            "Gemini AI timed out after 60 seconds (App Check passed). Please check internet speed and retry."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vaeloris AI execution failed", e)
                val rawMessage = e.localizedMessage ?: "Vaeloris AI request failed."
                val finalMessage = if (rawMessage.contains("App Check", ignoreCase = true)) {
                    val detail = withTimeoutOrNull(4_000L) { diagnoseAppCheckFailure() } ?: "token_check_timeout"
                    "$rawMessage (${AppCheckStatus.summary} | $detail)"
                } else {
                    rawMessage
                }
                _uiState.update {
                    it.copy(outputState = OutputState.Error(finalMessage))
                }
            }
        }
    }

    fun loadReportFromHistory(entity: ReportEntity) {
        val mode = ServiceMode.entries.find { it.name == entity.modeName } ?: ServiceMode.EXTRACTION
        val restoredOutput = if (mode == ServiceMode.EXTRACTION && !entity.rawJson.isNullOrBlank()) {
            try {
                val report = aiRepository.parseExtractedReport(JSONObject(entity.rawJson))
                OutputState.SuccessExtraction(report = report, rawJson = entity.rawJson)
            } catch (e: Exception) {
                OutputState.SuccessMarkdown(
                    mode = mode,
                    markdownText = entity.outputContent,
                    reportTitle = entity.title
                )
            }
        } else {
            OutputState.SuccessMarkdown(
                mode = mode,
                markdownText = entity.outputContent,
                reportTitle = entity.title
            )
        }

        _uiState.update {
            it.copy(
                activeMode = mode,
                inputText = entity.rawInput,
                uploadedFileName = null,
                attachedBitmap = null,
                outputState = restoredOutput,
                lastGeneratedAtMillis = entity.createdAtEpochMillis
            )
        }
    }

    fun deleteHistoryReport(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteReport(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    fun buildExportContent(): Triple<String, String, String>? {
        val state = _uiState.value
        val timestamp = ReportExportHelper.formatTimestamp(
            state.lastGeneratedAtMillis ?: System.currentTimeMillis()
        )
        return when (val out = state.outputState) {
            is OutputState.SuccessExtraction -> {
                val text = if (state.extractionViewMode == ExtractionViewMode.JSON) {
                    out.rawJson
                } else {
                    ReportExportHelper.formatExtractedReportAsText(out.report)
                }
                Triple(out.report.documentTitle, "${ServiceMode.EXTRACTION.title} • $timestamp", text)
            }
            is OutputState.SuccessMarkdown -> {
                Triple(out.reportTitle, "${out.mode.title} • $timestamp", out.markdownText)
            }
            else -> null
        }
    }

    private suspend fun persistReport(
        mode: ServiceMode,
        title: String,
        rawInput: String,
        outputContent: String,
        rawJson: String?,
        hadImage: Boolean,
        createdAt: Long
    ) {
        val preview = when {
            rawInput.isNotBlank() -> rawInput.lineSequence().firstOrNull()?.take(110).orEmpty()
            hadImage -> "Receipt / Document Photo Attachment"
            else -> mode.title
        }
        historyRepository.saveReport(
            ReportEntity(
                modeName = mode.name,
                title = title,
                inputPreview = preview,
                rawInput = rawInput,
                outputContent = outputContent,
                rawJson = rawJson,
                hadImageAttachment = hadImage,
                createdAtEpochMillis = createdAt
            )
        )
    }

    private fun deriveReportTitle(mode: ServiceMode, markdown: String): String {
        val firstHeader = markdown.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("#") }
            ?.trimStart('#', ' ')
            ?.take(60)
        return if (!firstHeader.isNullOrBlank()) {
            "${mode.shortTitle}: $firstHeader"
        } else {
            "${mode.title} Report"
        }
    }
}
