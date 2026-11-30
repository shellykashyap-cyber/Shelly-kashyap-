package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExtractionViewMode
import com.example.model.OutputState
import com.example.model.ServiceMode
import com.example.ui.WorkspaceUiState
import com.example.ui.components.ExtractionOutputContent
import com.example.ui.components.MarkdownReportText
import com.example.ui.components.VaelorisHeroCard
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ReportExportHelper

@Composable
fun WorkspaceScreen(
    uiState: WorkspaceUiState,
    onSelectMode: (ServiceMode) -> Unit,
    onInputChanged: (String) -> Unit,
    onLoadDemoData: () -> Unit,
    onUploadFileUri: (Uri) -> Unit,
    onClearUploadedFile: () -> Unit,
    onAttachReceiptUri: (Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onClearAllInput: () -> Unit,
    onRunAi: () -> Unit,
    onToggleHero: () -> Unit,
    onChangeExtractionView: (ExtractionViewMode) -> Unit,
    onCopyReport: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachReceiptUri(uri)
        }
    }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadFileUri(uri)
        }
    }
    val launchFilePicker: () -> Unit = {
        filePickerLauncher.launch(
            arrayOf(
                "text/plain",
                "text/csv",
                "text/comma-separated-values",
                "application/csv",
                "application/vnd.ms-excel",
                "text/*"
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val isWide = maxWidth >= 780.dp
        val isCompactTabs = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VaelorisHeroCard(
                isExpanded = uiState.isHeroExpanded,
                onToggleExpanded = onToggleHero
            )

            ServiceSelectorTabs(
                activeMode = uiState.activeMode,
                isCompactGrid = isCompactTabs,
                onSelectMode = onSelectMode
            )

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    WorkspaceInputCard(
                        uiState = uiState,
                        onInputChanged = onInputChanged,
                        onLoadDemoData = onLoadDemoData,
                        onUploadFileClick = launchFilePicker,
                        onClearUploadedFile = onClearUploadedFile,
                        onPickReceiptClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearPhoto = onClearPhoto,
                        onClearAllInput = onClearAllInput,
                        onRunAi = onRunAi,
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceOutputCard(
                        uiState = uiState,
                        onChangeExtractionView = onChangeExtractionView,
                        onCopyReport = onCopyReport,
                        onExportPdf = onExportPdf,
                        onRetry = onRunAi,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            } else {
                WorkspaceInputCard(
                    uiState = uiState,
                    onInputChanged = onInputChanged,
                    onLoadDemoData = onLoadDemoData,
                    onUploadFileClick = launchFilePicker,
                    onClearUploadedFile = onClearUploadedFile,
                    onPickReceiptClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearPhoto = onClearPhoto,
                    onClearAllInput = onClearAllInput,
                    onRunAi = onRunAi,
                    modifier = Modifier.fillMaxWidth()
                )
                WorkspaceOutputCard(
                    uiState = uiState,
                    onChangeExtractionView = onChangeExtractionView,
                    onCopyReport = onCopyReport,
                    onExportPdf = onExportPdf,
                    onRetry = onRunAi,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ServiceSelectorTabs(
    activeMode: ServiceMode,
    isCompactGrid: Boolean,
    onSelectMode: (ServiceMode) -> Unit
) {
    val modes = ServiceMode.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "SELECT INTELLIGENCE SERVICE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isCompactGrid) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServiceTabItem(
                        mode = modes[0],
                        selected = activeMode == modes[0],
                        onClick = { onSelectMode(modes[0]) },
                        modifier = Modifier.weight(1f)
                    )
                    ServiceTabItem(
                        mode = modes[1],
                        selected = activeMode == modes[1],
                        onClick = { onSelectMode(modes[1]) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServiceTabItem(
                        mode = modes[2],
                        selected = activeMode == modes[2],
                        onClick = { onSelectMode(modes[2]) },
                        modifier = Modifier.weight(1f)
                    )
                    ServiceTabItem(
                        mode = modes[3],
                        selected = activeMode == modes[3],
                        onClick = { onSelectMode(modes[3]) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                modes.forEach { mode ->
                    ServiceTabItem(
                        mode = mode,
                        selected = activeMode == mode,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceTabItem(
    mode: ServiceMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val icon: ImageVector = when (mode) {
        ServiceMode.EXTRACTION -> Icons.Filled.DataObject
        ServiceMode.SUMMARIZATION -> Icons.Filled.Summarize
        ServiceMode.ANALYSIS -> Icons.Filled.Analytics
        ServiceMode.MODELING -> Icons.Filled.Science
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.primary else colors.outline
        ),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("service_tab_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.title,
                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Surface(
                    color = if (selected) colors.surface else colors.surfaceVariant,
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = mode.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.primary else InkMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkspaceInputCard(
    uiState: WorkspaceUiState,
    onInputChanged: (String) -> Unit,
    onLoadDemoData: () -> Unit,
    onUploadFileClick: () -> Unit,
    onClearUploadedFile: () -> Unit,
    onPickReceiptClick: () -> Unit,
    onClearPhoto: () -> Unit,
    onClearAllInput: () -> Unit,
    onRunAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isRunning = uiState.outputState is OutputState.Loading ||
        uiState.outputState is OutputState.Streaming

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_workspace_input),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = uiState.activeMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (uiState.inputText.isNotEmpty() || uiState.attachedBitmap != null || uiState.uploadedFileName != null) {
                    IconButton(
                        onClick = onClearAllInput,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = stringResource(R.string.btn_clear),
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.inputText,
                onValueChange = onInputChanged,
                placeholder = {
                    Text(
                        text = uiState.activeMode.inputHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                },
                minLines = 6,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.onSurface
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.background,
                    unfocusedContainerColor = colors.background,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outline,
                    cursorColor = colors.primary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workspace_input_field")
            )

            AnimatedVisibility(visible = uiState.uploadedFileName != null || uiState.isLoadingFile) {
                UploadedFileBadge(
                    fileName = uiState.uploadedFileName,
                    isLoading = uiState.isLoadingFile,
                    onClear = onClearUploadedFile
                )
            }

            AnimatedVisibility(visible = uiState.attachedBitmap != null || uiState.isLoadingImage) {
                AttachedReceiptPreview(
                    bitmap = uiState.attachedBitmap,
                    isLoading = uiState.isLoadingImage,
                    onClear = onClearPhoto
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onLoadDemoData,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.primaryContainer.copy(alpha = 0.55f),
                        contentColor = colors.primary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("load_demo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_load_demo),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onUploadFileClick,
                    border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.secondaryContainer.copy(alpha = 0.45f),
                        contentColor = colors.secondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("upload_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_upload_file),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onPickReceiptClick,
                    border = BorderStroke(1.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surfaceVariant.copy(alpha = 0.6f),
                        contentColor = colors.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("attach_receipt_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_attach_receipt),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Button(
                onClick = onRunAi,
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.primaryContainer,
                    disabledContentColor = colors.primary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("run_ai_button")
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.btn_running_ai),
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_run_ai),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadedFileBadge(
    fileName: String?,
    isLoading: Boolean,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("uploaded_file_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.secondary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = "Uploaded file",
                    tint = colors.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = if (isLoading) "Reading file…" else (fileName ?: "Uploaded file"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_uploaded_file_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove uploaded file",
                    tint = colors.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun AttachedReceiptPreview(
    bitmap: Bitmap?,
    isLoading: Boolean,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(36.dp),
                    color = colors.primary,
                    strokeWidth = 2.dp
                )
            } else if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Attached receipt photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLoading) "Processing receipt photo…" else "Receipt / Document Photo Ready",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Text(
                    text = "Included as multimodal input for Gemini",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondary
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove attached photo",
                    tint = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WorkspaceOutputCard(
    uiState: WorkspaceUiState,
    onChangeExtractionView: (ExtractionViewMode) -> Unit,
    onCopyReport: () -> Unit,
    onExportPdf: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val hasExportableReport = uiState.outputState is OutputState.SuccessExtraction ||
        uiState.outputState is OutputState.SuccessMarkdown

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_output_panel),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    uiState.lastGeneratedAtMillis?.let { ts ->
                        if (hasExportableReport) {
                            Text(
                                text = "Generated ${ReportExportHelper.formatTimestamp(ts)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                if (hasExportableReport) {
                    Surface(
                        color = colors.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (hasExportableReport) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackExport = maxWidth < 360.dp
                    if (stackExport) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onCopyReport,
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surfaceVariant.copy(alpha = 0.6f),
                                    contentColor = colors.onSurface
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_copy_report),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onExportPdf,
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = colors.primary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("download_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_download_pdf),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCopyReport,
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surfaceVariant.copy(alpha = 0.6f),
                                    contentColor = colors.onSurface
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_copy_report),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            OutlinedButton(
                                onClick = onExportPdf,
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = colors.primary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("download_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_download_pdf),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            when (val out = uiState.outputState) {
                is OutputState.Idle -> EmptyOutputState(activeMode = uiState.activeMode)
                is OutputState.Loading -> LoadingOutputState(activeMode = uiState.activeMode)
                is OutputState.Streaming -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StreamingIndicatorRow(mode = out.mode)
                        MarkdownReportText(markdown = out.markdownText)
                    }
                }
                is OutputState.SuccessExtraction -> {
                    ExtractionOutputContent(
                        report = out.report,
                        rawJson = out.rawJson,
                        viewMode = uiState.extractionViewMode,
                        onChangeViewMode = onChangeExtractionView
                    )
                }
                is OutputState.SuccessMarkdown -> {
                    MarkdownReportText(markdown = out.markdownText)
                }
                is OutputState.Error -> {
                    ErrorOutputState(
                        message = out.message,
                        onRetry = onRetry
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyOutputState(activeMode: ServiceMode) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.background, colors.primaryContainer.copy(alpha = 0.45f))
                )
            )
            .padding(vertical = 32.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.primaryContainer,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Insights,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.empty_output_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
            Text(
                text = stringResource(R.string.empty_output_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Text(
                    text = "Active Mode: ${activeMode.title} (${activeMode.badge})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingOutputState(activeMode: ServiceMode) {
    val colors = MaterialTheme.colorScheme
    val infiniteTransition = rememberInfiniteTransition(label = "VaelorisPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            color = colors.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "Vaeloris AI is executing ${activeMode.title}…",
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary,
            modifier = Modifier.alpha(pulseAlpha)
        )
        Text(
            text = "Structured validation & calculations underway",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun StreamingIndicatorRow(mode: ServiceMode) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = colors.primary
        )
        Text(
            text = "Streaming ${mode.title}…",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary
        )
    }
}

@Composable
private fun ErrorOutputState(
    message: String,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.errorContainer,
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Error",
                    tint = colors.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Inference Interrupted",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onErrorContainer
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface
            )
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("retry_ai_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
