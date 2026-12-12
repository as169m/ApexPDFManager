package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.database.DocumentEntity
import com.example.engine.registry.PdfCapabilityRegistry
import com.example.feature.WorkstationViewModel
import com.example.feature.create.CreateStudioScreen
import com.example.feature.dashboard.HomeDashboardScreen
import com.example.feature.documents.DocumentLibraryScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.reader.PdfReaderScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.tools.DocumentDetailsSheet
import com.example.feature.tools.ExportedImagesResultDialog
import com.example.feature.tools.ExtractedTextResultDialog
import com.example.feature.tools.ProcessingHistoryDialog
import com.example.feature.tools.ToolExecutionDialog
import com.example.feature.tools.ToolsHubScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

private object NavRoutes {
    const val HOME = "home"
    const val DOCUMENTS = "documents"
    const val CREATE = "create"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
    const val READER = "reader/{documentId}"
    fun reader(docId: Long) = "reader/$docId"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(NavRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(NavRoutes.DOCUMENTS, "Documents", Icons.Filled.Folder, Icons.Outlined.Folder),
    TopLevelDestination(NavRoutes.CREATE, "Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    TopLevelDestination(NavRoutes.TOOLS, "Tools", Icons.Filled.Build, Icons.Outlined.Build),
    TopLevelDestination(NavRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {

    private val incomingPdfUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractIncomingPdfUri(intent)?.let { incomingPdfUri.value = it }

        val container = (application as ApexPdfApplication).container

        setContent {
            val workstationVm: WorkstationViewModel = viewModel(
                factory = WorkstationViewModel.Factory(container)
            )
            val preferences by workstationVm.preferences.collectAsStateWithLifecycle()
            val pendingUri by incomingPdfUri.collectAsStateWithLifecycle()

            MyApplicationTheme(themePreset = preferences.themePreset) {
                if (!preferences.onboardingCompleted && pendingUri == null) {
                    OnboardingScreen(
                        preferences = preferences,
                        onSelectTheme = workstationVm::setThemePreset,
                        onSelectScrollMode = workstationVm::setDefaultScrollMode,
                        onComplete = workstationVm::completeOnboarding
                    )
                } else {
                    ApexWorkstationApp(
                        viewModel = workstationVm,
                        pendingIncomingUri = pendingUri,
                        onConsumeIncomingUri = { incomingPdfUri.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractIncomingPdfUri(intent)?.let { incomingPdfUri.value = it }
    }

    @Suppress("DEPRECATION")
    private fun extractIncomingPdfUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            else -> null
        }
    }
}

@Composable
private fun ApexWorkstationApp(
    viewModel: WorkstationViewModel,
    pendingIncomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val activeDocs by viewModel.activeDocuments.collectAsStateWithLifecycle()
    val recentDocs by viewModel.recentDocuments.collectAsStateWithLifecycle()
    val favoriteDocs by viewModel.favoriteDocuments.collectAsStateWithLifecycle()
    val trashedDocs by viewModel.trashedDocuments.collectAsStateWithLifecycle()
    val duplicates by viewModel.exactDuplicates.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val recentJobs by viewModel.recentJobs.collectAsStateWithLifecycle()
    val storageSnapshot by viewModel.storageSnapshot.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val extractedTextResult by viewModel.extractedTextResult.collectAsStateWithLifecycle()

    var selectedDocumentForSheet by remember { mutableStateOf<DocumentEntity?>(null) }
    var activeToolId by remember { mutableStateOf<String?>(null) }
    var activeToolPreselectedDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var createInitialTab by remember { mutableIntStateOf(0) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var exportedImageFiles by remember { mutableStateOf<List<File>?>(null) }

    // SAF PDF picker (zero storage permission required)
    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdfUri(uri) { docId ->
                navController.navigate(NavRoutes.reader(docId))
            }
        }
    }

    // Handle incoming external ACTION_VIEW / ACTION_SEND PDFs
    LaunchedEffect(pendingIncomingUri) {
        val uri = pendingIncomingUri ?: return@LaunchedEffect
        onConsumeIncomingUri()
        viewModel.completeOnboarding()
        viewModel.importPdfUri(uri) { docId ->
            navController.navigate(NavRoutes.reader(docId))
        }
    }

    // Collect status events for Snackbar
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.createdDocumentId != null && !event.isError) "Open" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.createdDocumentId != null) {
                navController.navigate(NavRoutes.reader(event.createdDocumentId))
            }
        }
    }

    fun launchTool(toolId: String, doc: DocumentEntity? = null) {
        when (toolId) {
            PdfCapabilityRegistry.TOOL_IMAGES_TO_PDF -> {
                createInitialTab = 1
                navController.navigate(NavRoutes.CREATE) { launchSingleTop = true }
            }
            PdfCapabilityRegistry.TOOL_TEXT_TO_PDF -> {
                createInitialTab = 0
                navController.navigate(NavRoutes.CREATE) { launchSingleTop = true }
            }
            else -> {
                activeToolPreselectedDoc = doc
                activeToolId = toolId
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isReaderRoute = currentRoute?.startsWith("reader/") == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isReaderRoute && !useNavRail) {
                    NavigationBar {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(NavRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isReaderRoute) Modifier else Modifier.padding(innerPadding))
            ) {
                if (!isReaderRoute && useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(NavRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME
                    ) {
                        composable(NavRoutes.HOME) {
                            HomeDashboardScreen(
                                documents = activeDocs,
                                recentDocuments = recentDocs,
                                favoriteDocuments = favoriteDocs,
                                recentJobs = recentJobs,
                                storageSnapshot = storageSnapshot,
                                preferences = preferences,
                                renderingEngine = viewModel.container.renderingEngine,
                                onOpenPdfPicker = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                onOpenDocument = { id -> navController.navigate(NavRoutes.reader(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDocumentOptions = { doc -> selectedDocumentForSheet = doc },
                                onNavigateToCreate = {
                                    createInitialTab = 0
                                    navController.navigate(NavRoutes.CREATE) { launchSingleTop = true }
                                },
                                onNavigateToDocuments = {
                                    navController.navigate(NavRoutes.DOCUMENTS) { launchSingleTop = true }
                                },
                                onNavigateToTool = { toolId -> launchTool(toolId) }
                            )
                        }

                        composable(NavRoutes.DOCUMENTS) {
                            DocumentLibraryScreen(
                                activeDocuments = activeDocs,
                                recentDocuments = recentDocs,
                                favoriteDocuments = favoriteDocs,
                                trashedDocuments = trashedDocs,
                                exactDuplicates = duplicates,
                                folders = folders,
                                renderingEngine = viewModel.container.renderingEngine,
                                onImportPdf = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                onOpenDocument = { id -> navController.navigate(NavRoutes.reader(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDocumentOptions = { doc -> selectedDocumentForSheet = doc },
                                onCreateFolder = viewModel::createFolder,
                                onDeleteFolder = viewModel::deleteFolder,
                                onRestoreDocument = viewModel::restoreFromTrash,
                                onDeletePermanently = viewModel::deletePermanently,
                                onEmptyTrash = viewModel::emptyTrash
                            )
                        }

                        composable(NavRoutes.CREATE) {
                            CreateStudioScreen(
                                defaultPageSize = preferences.defaultPageSize,
                                isBusy = isBusy,
                                initialTab = createInitialTab,
                                onCreateTextPdf = { title, body, author, pageSize, headerFooter, pageNumbers ->
                                    viewModel.createPdfFromTextWithCallback(
                                        title, body, author, pageSize, headerFooter, pageNumbers
                                    ) { docId ->
                                        navController.navigate(NavRoutes.reader(docId))
                                    }
                                },
                                onCreateImagesPdf = { title, images, pageSize, scaleMode ->
                                    viewModel.createPdfFromImages(title, images, pageSize, scaleMode) { docId ->
                                        navController.navigate(NavRoutes.reader(docId))
                                    }
                                }
                            )
                        }

                        composable(NavRoutes.TOOLS) {
                            ToolsHubScreen(
                                completedJobsCount = recentJobs.count { it.status == "COMPLETED" },
                                onSelectTool = { toolId -> launchTool(toolId) },
                                onOpenHistory = { showHistoryDialog = true }
                            )
                        }

                        composable(NavRoutes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                storageSnapshot = storageSnapshot,
                                sdkAdapter = viewModel.container.sdkAdapter,
                                onSelectTheme = viewModel::setThemePreset,
                                onSelectReadingMode = viewModel::setDefaultReadingMode,
                                onSelectScrollMode = viewModel::setDefaultScrollMode,
                                onTogglePrivateMode = viewModel::setPrivateReadingMode,
                                onToggleReadingHistory = viewModel::setReadingHistoryEnabled,
                                onSelectDefaultPageSize = viewModel::setDefaultPageSize,
                                onClearCache = viewModel::clearCache
                            )
                        }

                        composable(
                            route = NavRoutes.READER,
                            arguments = listOf(navArgument("documentId") { type = NavType.LongType })
                        ) { entry ->
                            val docId = entry.arguments?.getLong("documentId") ?: -1L
                            PdfReaderScreen(
                                documentId = docId,
                                container = viewModel.container,
                                onBack = { navController.popBackStack() },
                                onShare = { doc -> viewModel.shareDocument(context, doc) },
                                onPrint = { doc -> viewModel.printDocument(context, doc) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Document Details & Actions Sheet
    selectedDocumentForSheet?.let { doc ->
        DocumentDetailsSheet(
            document = doc,
            folders = folders,
            onDismiss = { selectedDocumentForSheet = null },
            onOpenReader = {
                selectedDocumentForSheet = null
                navController.navigate(NavRoutes.reader(doc.id))
            },
            onShare = {
                selectedDocumentForSheet = null
                viewModel.shareDocument(context, doc)
            },
            onPrint = {
                selectedDocumentForSheet = null
                viewModel.printDocument(context, doc)
            },
            onAssignFolder = { folderId ->
                viewModel.assignFolder(doc.id, folderId)
                selectedDocumentForSheet = doc.copy(folderId = folderId)
            },
            onLaunchToolForDoc = { toolId ->
                selectedDocumentForSheet = null
                launchTool(toolId, doc)
            },
            onMoveToTrash = {
                selectedDocumentForSheet = null
                viewModel.moveToTrash(doc.id)
            }
        )
    }

    // Native Tool Execution Dialogs
    activeToolId?.let { toolId ->
        ToolExecutionDialog(
            toolId = toolId,
            documents = activeDocs,
            preselectedDocument = activeToolPreselectedDoc,
            renderingEngine = viewModel.container.renderingEngine,
            isBusy = isBusy,
            onDismiss = {
                activeToolId = null
                activeToolPreselectedDoc = null
            },
            onMerge = { docs, outTitle ->
                activeToolId = null
                viewModel.mergeDocuments(docs, outTitle) { docId ->
                    navController.navigate(NavRoutes.reader(docId))
                }
            },
            onSplit = { doc, expr, removeMode, outTitle ->
                activeToolId = null
                viewModel.splitDocument(doc, expr, removeMode, outTitle) { docId ->
                    navController.navigate(NavRoutes.reader(docId))
                }
            },
            onOrganize = { doc, edits, outTitle ->
                activeToolId = null
                viewModel.organizeDocumentPages(doc, edits, outTitle) { docId ->
                    navController.navigate(NavRoutes.reader(docId))
                }
            },
            onWatermark = { doc, config, outTitle ->
                activeToolId = null
                viewModel.applyWatermark(doc, config, outTitle) { docId ->
                    navController.navigate(NavRoutes.reader(docId))
                }
            },
            onExtractText = { doc ->
                viewModel.extractTextFromDocument(doc)
            },
            onExportImages = { doc, range, dpi, asPng ->
                activeToolId = null
                viewModel.exportPdfToImages(doc, range, dpi, asPng) { files ->
                    exportedImageFiles = files
                }
            },
            onProtect = { doc, config, outTitle ->
                activeToolId = null
                viewModel.protectDocument(doc, config, outTitle) { _ -> }
            },
            onUnlock = { doc, pwd, outTitle ->
                activeToolId = null
                viewModel.unlockDocument(doc, pwd, outTitle) { docId ->
                    navController.navigate(NavRoutes.reader(docId))
                }
            },
            onUpdateMetadata = { doc, meta, sanitizeAll, outTitle ->
                activeToolId = null
                viewModel.updateDocumentMetadata(doc, meta, sanitizeAll, outTitle) { _ -> }
            }
        )
    }

    // Extracted Text Viewer Dialog
    extractedTextResult?.let { (docTitle, result) ->
        ExtractedTextResultDialog(
            documentTitle = docTitle,
            result = result,
            onDismiss = viewModel::clearExtractedTextResult
        )
    }

    // Exported Images Result Dialog
    exportedImageFiles?.let { files ->
        ExportedImagesResultDialog(
            files = files,
            onShareFile = { file -> viewModel.shareImageFile(context, file) },
            onDismiss = { exportedImageFiles = null }
        )
    }

    // Processing Queue & Audit Log Dialog
    if (showHistoryDialog) {
        ProcessingHistoryDialog(
            jobs = recentJobs,
            onClearHistory = viewModel::clearJobHistory,
            onDismiss = { showHistoryDialog = false }
        )
    }
}
