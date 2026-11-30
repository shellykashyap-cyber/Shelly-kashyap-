package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.security.configureAppCheck
import com.example.ui.VaelorisViewModel
import com.example.ui.components.VaelorisSplashOverlay
import com.example.ui.components.VaelorisTopBar
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PricingScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.VaelorisTheme
import com.example.util.ReportExportHelper
import com.example.util.openExternalWebsite
import kotlinx.coroutines.launch

const val ROUTE_WORKSPACE = "workspace"
const val ROUTE_PRICING = "pricing"
const val ROUTE_HISTORY = "history"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            VaelorisTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                Box(modifier = Modifier.fillMaxSize()) {
                    VaelorisApp()
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        VaelorisSplashOverlay(
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VaelorisApp(
    viewModel: VaelorisViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_WORKSPACE

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyReports by viewModel.historyReports.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            VaelorisTopBar(
                currentRoute = currentRoute,
                historyCount = historyReports.size,
                onNavigateWorkspace = {
                    if (currentRoute != ROUTE_WORKSPACE) {
                        navController.navigate(ROUTE_WORKSPACE) {
                            popUpTo(ROUTE_WORKSPACE) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onNavigatePricing = {
                    if (currentRoute != ROUTE_PRICING) {
                        navController.navigate(ROUTE_PRICING) {
                            launchSingleTop = true
                        }
                    }
                },
                onNavigateHistory = {
                    if (currentRoute != ROUTE_HISTORY) {
                        navController.navigate(ROUTE_HISTORY) {
                            launchSingleTop = true
                        }
                    }
                },
                onOpenWebsite = {
                    val opened = openExternalWebsite(context)
                    if (!opened) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.msg_browser_unavailable)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_WORKSPACE,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(ROUTE_WORKSPACE) {
                    WorkspaceScreen(
                        uiState = uiState,
                        onSelectMode = viewModel::selectMode,
                        onInputChanged = viewModel::updateInputText,
                        onLoadDemoData = {
                            viewModel.loadDemoDataForActiveMode()
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.msg_demo_loaded, uiState.activeMode.title)
                                )
                            }
                        },
                        onUploadFileUri = viewModel::uploadTextFile,
                        onClearUploadedFile = viewModel::clearUploadedFile,
                        onAttachReceiptUri = viewModel::attachReceiptPhoto,
                        onClearPhoto = viewModel::clearAttachedPhoto,
                        onClearAllInput = viewModel::clearInput,
                        onRunAi = viewModel::runVaelorisAi,
                        onToggleHero = viewModel::toggleHeroExpanded,
                        onChangeExtractionView = viewModel::setExtractionViewMode,
                        onCopyReport = {
                            val exportData = viewModel.buildExportContent()
                            if (exportData != null) {
                                ReportExportHelper.copyToClipboard(
                                    context = context,
                                    label = exportData.first,
                                    text = exportData.third
                                )
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.msg_copied_clipboard)
                                    )
                                }
                            }
                        },
                        onExportPdf = {
                            val exportData = viewModel.buildExportContent()
                            if (exportData != null) {
                                ReportExportHelper.printOrSavePdf(
                                    context = context,
                                    title = exportData.first,
                                    modeLabel = uiState.activeMode.title,
                                    timestampText = ReportExportHelper.formatTimestamp(
                                        uiState.lastGeneratedAtMillis ?: System.currentTimeMillis()
                                    ),
                                    bodyText = exportData.third
                                )
                            }
                        }
                    )
                }

                composable(ROUTE_PRICING) {
                    PricingScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onShowMessage = { msg ->
                            scope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    )
                }

                composable(ROUTE_HISTORY) {
                    HistoryScreen(
                        reports = historyReports,
                        activeFilter = uiState.historyFilter,
                        onSelectFilter = viewModel::setHistoryFilter,
                        onOpenReport = { report ->
                            viewModel.loadReportFromHistory(report)
                            navController.navigate(ROUTE_WORKSPACE) {
                                popUpTo(ROUTE_WORKSPACE) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onDeleteReport = viewModel::deleteHistoryReport,
                        onClearAll = viewModel::clearAllHistory,
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }
    }
}
