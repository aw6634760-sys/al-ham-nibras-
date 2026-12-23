package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.UserRole
import com.example.ui.AlHamUiState
import com.example.ui.AlHamViewModel
import com.example.ui.components.AlHamNibrasLogo
import com.example.ui.components.AlHamTopHeader
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.PublisherCreditBadge
import com.example.ui.screens.AdminManagementTab
import com.example.ui.screens.ApiKeySetupScreen
import com.example.ui.screens.CheckingSheetsTab
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.QuestionPaperSetupTab
import com.example.ui.screens.ResultDashboardTab
import com.example.ui.theme.AlHamNibrasTheme
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceSubtle
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: AlHamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            AlHamNibrasTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                AlHamNibrasApp(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AlHamNibrasApp(
    state: AlHamUiState,
    viewModel: AlHamViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.infoBanner) {
        val msg = state.infoBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    Scaffold(
        containerColor = PureWhite,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite)
        ) {
            // Always-visible subtle top center credit badge
            PublisherCreditBadge()

            if (!state.isBootstrapped) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    AlHamNibrasLogo(size = 64.dp)
                }
                return@Column
            }

            val user = state.currentUser
            if (user == null) {
                // Dual Centered Login Screen
                LoginScreen(
                    isBusy = state.authBusy,
                    errorMessage = state.authError,
                    onLogin = viewModel::login,
                    onClearError = viewModel::clearAuthError
                )
                return@Column
            }

            // Always show persistent Top Header when logged in
            AlHamTopHeader(
                user = user,
                isOnline = state.isOnline,
                showApiSettingsButton = true,
                onApiSettingsClick = viewModel::openApiKeySettings,
                onLogoutClick = viewModel::logout
            )

            // Offline action warning banner (bilingual English + Urdu)
            if (state.showOfflineActionWarning || !state.isOnline) {
                OfflineNoticeBanner(
                    onDismiss = if (state.showOfflineActionWarning && state.isOnline) viewModel::dismissBanner else null,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // BYOK Gemini API Key Setup Screen
            if (state.showApiKeyScreen) {
                val canCancel = user.role == UserRole.SUPER_ADMIN.name || state.savedApiKey.isNotBlank()
                BackHandler(enabled = canCancel) {
                    viewModel.closeApiKeySettingsIfAllowed()
                }
                ApiKeySetupScreen(
                    existingKey = state.savedApiKey,
                    canCancel = canCancel,
                    isTesting = state.apiKeyTesting,
                    statusMessage = state.apiKeyStatusMessage,
                    statusIsError = state.apiKeyIsError,
                    onTestKey = viewModel::testGeminiKey,
                    onSaveAndContinue = viewModel::saveGeminiKeyAndContinue,
                    onCancel = viewModel::closeApiKeySettingsIfAllowed
                )
                return@Column
            }

            // Main Workspace with 4 Clear Top Tabs (Admin visible ONLY to authorized Super Admin)
            val isSuperAdmin = user.role == UserRole.SUPER_ADMIN.name &&
                com.example.data.db.AlHamDatabase.isAllowedSuperAdminEmail(user.email)
            val tabs = remember(isSuperAdmin) {
                if (isSuperAdmin) {
                    listOf(AppTab.ADMIN, AppTab.SETUP, AppTab.CHECKING, AppTab.RESULTS)
                } else {
                    listOf(AppTab.SETUP, AppTab.CHECKING, AppTab.RESULTS)
                }
            }
            val selectedIndex = tabs.indexOf(state.activeTab).coerceAtLeast(0)
            val homeTab = tabs.first()

            BackHandler(enabled = state.activeTab != homeTab) {
                viewModel.selectTab(homeTab)
            }

            Surface(
                color = PureWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    TabRow(
                        selectedTabIndex = selectedIndex,
                        containerColor = PureWhite,
                        contentColor = EmeraldPrimary,
                        indicator = { tabPositions ->
                            if (selectedIndex in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                                    height = 3.dp,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab == state.activeTab
                            val icon = when (tab) {
                                AppTab.ADMIN -> Icons.Filled.AdminPanelSettings
                                AppTab.SETUP -> Icons.Filled.Assignment
                                AppTab.CHECKING -> Icons.Filled.DocumentScanner
                                AppTab.RESULTS -> Icons.Filled.AssignmentTurnedIn
                            }
                            val shortLabel = when (tab) {
                                AppTab.ADMIN -> "Admin"
                                AppTab.SETUP -> "Setup"
                                AppTab.CHECKING -> "Check"
                                AppTab.RESULTS -> "Results"
                            }
                            Tab(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                selectedContentColor = EmeraldPrimary,
                                unselectedContentColor = Color(0xFF64748B),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                text = {
                                    Text(
                                        text = if (tabs.size == 4) shortLabel else tab.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                }
            }

            // Tab Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(SurfaceSubtle)
            ) {
                when (state.activeTab) {
                    AppTab.ADMIN -> {
                        if (isSuperAdmin) {
                            AdminManagementTab(
                                accounts = state.allAccounts,
                                syncModeLabel = state.syncModeLabel,
                                statusMessage = state.adminStatusMessage,
                                statusIsError = state.adminStatusIsError,
                                onCreateAccount = viewModel::createTeacherAccount,
                                onToggleBlock = viewModel::toggleBlockAccount,
                                onExtendExpiry = viewModel::updateAccountExpiry,
                                onDeleteAccount = viewModel::deleteTeacherAccount,
                                onDismissStatus = viewModel::clearAdminStatus
                            )
                        }
                    }
                    AppTab.SETUP -> {
                        QuestionPaperSetupTab(
                            selectedSubject = state.selectedSubject,
                            manualText = state.manualQuestionText,
                            imagePaths = state.questionPaperImages,
                            blueprint = state.latestBlueprint,
                            isExtracting = state.extractingPaper,
                            statusMessage = state.paperStatusMessage,
                            statusIsError = state.paperStatusIsError,
                            onSelectSubject = viewModel::selectSubject,
                            onManualTextChange = viewModel::updateManualQuestionText,
                            onAddImagesFromUris = viewModel::addQuestionPaperImagesFromUris,
                            onAddCapturedImage = viewModel::addQuestionPaperCapturedFile,
                            onRemoveImage = viewModel::removeQuestionPaperImage,
                            onClearAll = viewModel::clearQuestionPaperSetup,
                            onFastExtractPaper = viewModel::extractQuestionPaperFast,
                            onProceedToChecking = { viewModel.selectTab(AppTab.CHECKING) }
                        )
                    }
                    AppTab.CHECKING -> {
                        CheckingSheetsTab(
                            selectedSubject = state.selectedSubject,
                            checkingMode = state.checkingMode,
                            blueprint = state.latestBlueprint,
                            sheets = state.answerSheets,
                            isCompressing = state.compressingSheets,
                            isChecking = state.checkingSheets,
                            checkingProgressText = state.checkingProgressText,
                            checkingError = state.checkingError,
                            recentResults = state.recentBatchResults,
                            onSelectMode = viewModel::selectCheckingMode,
                            onAddSheetsFromUris = viewModel::addAnswerSheetsFromUris,
                            onAddScannedSheet = viewModel::addScannedSheetFile,
                            onDeleteSheet = viewModel::deleteSheet,
                            onClearAllSheets = viewModel::clearAllSheets,
                            onAutoGroupAndCheck = viewModel::autoGroupAndCheckAllSheets,
                            onCopiedFeedback = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onDeleteResult = viewModel::deleteResult
                        )
                    }
                    AppTab.RESULTS -> {
                        ResultDashboardTab(
                            results = state.allResultsForOwner,
                            isOnline = state.isOnline,
                            onCopiedFeedback = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onDeleteResult = viewModel::deleteResult
                        )
                    }
                }
            }
        }
    }
}
