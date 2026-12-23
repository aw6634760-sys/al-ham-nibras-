package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ApiOutcome
import com.example.ai.GeminiPaperService
import com.example.data.AlHamRepository
import com.example.data.AppTab
import com.example.data.AuthResult
import com.example.data.CheckingMode
import com.example.data.NetworkMonitor
import com.example.data.QuestionPaperBlueprint
import com.example.data.SessionStore
import com.example.data.UserRole
import com.example.data.db.AlHamDatabase
import com.example.data.db.AnswerSheetEntity
import com.example.data.db.QuestionPaperEntity
import com.example.data.db.StudentResultEntity
import com.example.data.db.UserAccountEntity
import com.example.media.ImageCompressor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AlHamUiState(
    val isBootstrapped: Boolean = false,
    val currentUser: UserAccountEntity? = null,
    val showApiKeyScreen: Boolean = false,
    val savedApiKey: String = "",
    val activeTab: AppTab = AppTab.SETUP,
    val isOnline: Boolean = true,
    val syncModeLabel: String = "Local Safe Mode",

    // Auth state
    val authBusy: Boolean = false,
    val authError: String? = null,

    // API Key setup state
    val apiKeyTesting: Boolean = false,
    val apiKeyStatusMessage: String? = null,
    val apiKeyIsError: Boolean = false,

    // Question paper setup
    val selectedSubject: String = "English",
    val manualQuestionText: String = "",
    val questionPaperImages: List<String> = emptyList(),
    val latestQuestionPaper: QuestionPaperEntity? = null,
    val latestBlueprint: QuestionPaperBlueprint? = null,
    val extractingPaper: Boolean = false,
    val paperStatusMessage: String? = null,
    val paperStatusIsError: Boolean = false,

    // Paper sheets & checking
    val checkingMode: CheckingMode = CheckingMode.NORMAL,
    val answerSheets: List<AnswerSheetEntity> = emptyList(),
    val compressingSheets: Boolean = false,
    val checkingSheets: Boolean = false,
    val checkingProgressText: String = "",
    val checkingError: String? = null,
    val recentBatchResults: List<StudentResultEntity> = emptyList(),

    // Offline warning banner triggered by AI action while offline
    val showOfflineActionWarning: Boolean = false,

    // Teacher's isolated results
    val allResultsForOwner: List<StudentResultEntity> = emptyList(),

    // Super Admin accounts table
    val allAccounts: List<UserAccountEntity> = emptyList(),
    val adminStatusMessage: String? = null,
    val adminStatusIsError: Boolean = false,

    // Global transient toast/banner
    val infoBanner: String? = null
)

class AlHamViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AlHamDatabase.getInstance(application)
    private val sessionStore = SessionStore(application)
    private val repository = AlHamRepository(database, sessionStore)
    private val networkMonitor = NetworkMonitor(application)
    private val geminiService = GeminiPaperService()

    private val _uiState = MutableStateFlow(
        AlHamUiState(
            selectedSubject = sessionStore.getSelectedSubject(),
            checkingMode = sessionStore.getCheckingMode(),
            syncModeLabel = repository.syncModeLabel,
            isOnline = networkMonitor.isOnline.value
        )
    )
    val uiState: StateFlow<AlHamUiState> = _uiState.asStateFlow()

    private var userDataJobs: List<Job> = emptyList()
    private var adminAccountsJob: Job? = null

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        showOfflineActionWarning = if (online) false else state.showOfflineActionWarning
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.initialize()
            val restored = repository.restoreLoggedInAccount()
            if (restored != null) {
                attachLoggedInUser(restored, isFreshLogin = false)
            }
            _uiState.update { it.copy(isBootstrapped = true) }
        }
    }

    private fun isAuthorizedSuperAdmin(account: UserAccountEntity): Boolean {
        return account.role == UserRole.SUPER_ADMIN.name &&
            AlHamDatabase.isAllowedSuperAdminEmail(account.email)
    }

    private fun attachLoggedInUser(account: UserAccountEntity, isFreshLogin: Boolean) {
        detachUserStreams()
        val key = sessionStore.getGeminiApiKey(account.id)
        val isSuperAdmin = isAuthorizedSuperAdmin(account)
        val defaultTab = if (isSuperAdmin) AppTab.ADMIN else AppTab.SETUP
        val restoredTab = if (isFreshLogin) {
            defaultTab
        } else {
            val saved = sessionStore.getActiveTab(defaultTab)
            if (saved == AppTab.ADMIN && !isSuperAdmin) AppTab.SETUP else saved
        }
        sessionStore.saveActiveTab(restoredTab)

        // Immediately check BYOK key for School/Teacher accounts
        val needsKey = !isSuperAdmin && key.isBlank()
        val manualText = sessionStore.getManualQuestionText(account.id)

        _uiState.update {
            it.copy(
                currentUser = account,
                savedApiKey = key,
                showApiKeyScreen = needsKey,
                activeTab = restoredTab,
                manualQuestionText = manualText,
                authError = null,
                apiKeyStatusMessage = null,
                apiKeyIsError = false,
                paperStatusMessage = null,
                checkingError = null,
                recentBatchResults = emptyList(),
                showOfflineActionWarning = false
            )
        }

        // Subscribe strictly to THIS user's isolated data
        val paperJob = viewModelScope.launch {
            repository.observeLatestQuestionPaper(account.id).collect { qp ->
                val bp = qp?.let { QuestionPaperBlueprint.fromJson(it.extractedJson) }
                _uiState.update { it.copy(latestQuestionPaper = qp, latestBlueprint = bp) }
            }
        }
        val sheetsJob = viewModelScope.launch {
            repository.observeSheets(account.id).collect { list ->
                _uiState.update { it.copy(answerSheets = list) }
            }
        }
        val resultsJob = viewModelScope.launch {
            repository.observeResults(account.id).collect { list ->
                _uiState.update { it.copy(allResultsForOwner = list) }
            }
        }
        userDataJobs = listOf(paperJob, sheetsJob, resultsJob)

        if (isSuperAdmin) {
            adminAccountsJob = viewModelScope.launch {
                repository.observeAllAccounts().collect { list ->
                    _uiState.update { it.copy(allAccounts = list) }
                }
            }
        }
    }

    private fun detachUserStreams() {
        userDataJobs.forEach { it.cancel() }
        userDataJobs = emptyList()
        adminAccountsJob?.cancel()
        adminAccountsJob = null
    }

    fun login(email: String, password: String, expectedRole: UserRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            when (val res = repository.login(email, password, expectedRole)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(authBusy = false) }
                    attachLoggedInUser(res.account, isFreshLogin = true)
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(authBusy = false, authError = res.message) }
                }
            }
        }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun logout() {
        detachUserStreams()
        repository.logout()
        _uiState.update {
            AlHamUiState(
                isBootstrapped = true,
                isOnline = networkMonitor.isOnline.value,
                selectedSubject = sessionStore.getSelectedSubject(),
                checkingMode = sessionStore.getCheckingMode(),
                syncModeLabel = repository.syncModeLabel
            )
        }
    }

    fun selectTab(tab: AppTab) {
        val user = _uiState.value.currentUser ?: return
        if (tab == AppTab.ADMIN && !isAuthorizedSuperAdmin(user)) return
        sessionStore.saveActiveTab(tab)
        _uiState.update { it.copy(activeTab = tab, showApiKeyScreen = false) }
    }

    fun openApiKeySettings() {
        _uiState.update {
            it.copy(
                showApiKeyScreen = true,
                apiKeyStatusMessage = null,
                apiKeyIsError = false
            )
        }
    }

    fun closeApiKeySettingsIfAllowed() {
        val state = _uiState.value
        val user = state.currentUser ?: return
        if (user.role == UserRole.SUPER_ADMIN.name || state.savedApiKey.isNotBlank()) {
            _uiState.update { it.copy(showApiKeyScreen = false) }
        }
    }

    fun testGeminiKey(keyInput: String) {
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    showOfflineActionWarning = true,
                    apiKeyStatusMessage = "Internet is offline. Connect Wi-Fi/data to test the API key.",
                    apiKeyIsError = true
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(apiKeyTesting = true, apiKeyStatusMessage = null, apiKeyIsError = false) }
            when (val res = geminiService.testApiKey(keyInput)) {
                is ApiOutcome.Success -> _uiState.update {
                    it.copy(apiKeyTesting = false, apiKeyStatusMessage = res.data, apiKeyIsError = false)
                }
                is ApiOutcome.Failure -> _uiState.update {
                    it.copy(apiKeyTesting = false, apiKeyStatusMessage = res.message, apiKeyIsError = true)
                }
            }
        }
    }

    fun saveGeminiKeyAndContinue(keyInput: String) {
        val user = _uiState.value.currentUser ?: return
        val clean = keyInput.trim()
        if (clean.length < 15) {
            _uiState.update {
                it.copy(
                    apiKeyStatusMessage = "Please paste a valid Gemini API key from Google AI Studio.",
                    apiKeyIsError = true
                )
            }
            return
        }
        sessionStore.saveGeminiApiKey(user.id, clean)
        _uiState.update {
            it.copy(
                savedApiKey = clean,
                showApiKeyScreen = false,
                apiKeyStatusMessage = null,
                apiKeyIsError = false,
                infoBanner = "Gemini API Key saved securely on this device."
            )
        }
    }

    fun selectSubject(subject: String) {
        sessionStore.saveSelectedSubject(subject)
        _uiState.update { it.copy(selectedSubject = subject) }
    }

    fun updateManualQuestionText(text: String) {
        val user = _uiState.value.currentUser ?: return
        sessionStore.saveManualQuestionText(user.id, text)
        _uiState.update { it.copy(manualQuestionText = text) }
    }

    fun addQuestionPaperImagesFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val added = mutableListOf<String>()
            uris.forEach { uri ->
                val compressed = ImageCompressor.compressUriToFile(ctx, uri, folder = "qpapers")
                if (compressed != null) added.add(compressed.filePath)
            }
            if (added.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        questionPaperImages = it.questionPaperImages + added,
                        paperStatusMessage = "${added.size} image(s) compressed & ready.",
                        paperStatusIsError = false
                    )
                }
            }
        }
    }

    fun addQuestionPaperCapturedFile(path: String) {
        _uiState.update {
            it.copy(
                questionPaperImages = it.questionPaperImages + path,
                paperStatusMessage = "Question paper page captured & compressed.",
                paperStatusIsError = false
            )
        }
    }

    fun removeQuestionPaperImage(path: String) {
        runCatching { File(path).delete() }
        _uiState.update {
            it.copy(questionPaperImages = it.questionPaperImages.filterNot { p -> p == path })
        }
    }

    fun clearQuestionPaperSetup() {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            _uiState.value.questionPaperImages.forEach { runCatching { File(it).delete() } }
            sessionStore.saveManualQuestionText(user.id, "")
            repository.clearQuestionPaper(user.id)
            _uiState.update {
                it.copy(
                    questionPaperImages = emptyList(),
                    manualQuestionText = "",
                    paperStatusMessage = "Question paper cleared.",
                    paperStatusIsError = false
                )
            }
        }
    }

    fun extractQuestionPaperFast() {
        val state = _uiState.value
        val user = state.currentUser ?: return
        if (!networkMonitor.checkCurrentlyConnected()) {
            _uiState.update { it.copy(isOnline = false, showOfflineActionWarning = true) }
            return
        }
        if (state.savedApiKey.isBlank()) {
            _uiState.update { it.copy(showApiKeyScreen = true) }
            return
        }
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    extractingPaper = true,
                    paperStatusMessage = "Reading question paper quickly...",
                    paperStatusIsError = false,
                    showOfflineActionWarning = false
                )
            }
            when (
                val res = geminiService.extractQuestionPaper(
                    rawKey = state.savedApiKey,
                    subject = state.selectedSubject,
                    imagePaths = state.questionPaperImages,
                    manualText = state.manualQuestionText
                )
            ) {
                is ApiOutcome.Success -> {
                    val elapsedSec = String.format(
                        java.util.Locale.US,
                        "%.1f",
                        (System.currentTimeMillis() - startMs) / 1000.0
                    )
                    repository.saveQuestionPaper(
                        ownerId = user.id,
                        subject = state.selectedSubject,
                        blueprint = res.data,
                        rawNotes = state.manualQuestionText
                    )
                    _uiState.update {
                        it.copy(
                            extractingPaper = false,
                            paperStatusMessage = "Extracted ${res.data.questions.size} questions (${res.data.detectedMedium} Medium) in ${elapsedSec}s.",
                            paperStatusIsError = false
                        )
                    }
                }
                is ApiOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            extractingPaper = false,
                            paperStatusMessage = res.message,
                            paperStatusIsError = true
                        )
                    }
                }
            }
        }
    }

    // --- Tab 3: Checking Mode & Sheets ---
    fun selectCheckingMode(mode: CheckingMode) {
        sessionStore.saveCheckingMode(mode)
        _uiState.update { it.copy(checkingMode = mode) }
    }

    fun addAnswerSheetsFromUris(uris: List<Uri>) {
        val user = _uiState.value.currentUser ?: return
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(compressingSheets = true, checkingError = null) }
            var addedCount = 0
            uris.forEach { uri ->
                val compressed = ImageCompressor.compressUriToFile(ctx, uri, folder = "sheets")
                if (compressed != null) {
                    repository.addSheet(user.id, compressed.filePath, compressed.sizeBytes)
                    addedCount++
                }
            }
            _uiState.update {
                it.copy(
                    compressingSheets = false,
                    infoBanner = if (addedCount > 0) "Compressed & added $addedCount sheet(s)." else null
                )
            }
        }
    }

    fun addScannedSheetFile(filePath: String, sizeBytes: Long) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.addSheet(user.id, filePath, sizeBytes)
        }
    }

    fun deleteSheet(sheet: AnswerSheetEntity) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.deleteSheet(user.id, sheet)
        }
    }

    fun clearAllSheets() {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.clearSheets(user.id)
            _uiState.update { it.copy(recentBatchResults = emptyList(), checkingError = null) }
        }
    }

    fun autoGroupAndCheckAllSheets() {
        val state = _uiState.value
        val user = state.currentUser ?: return
        if (!networkMonitor.checkCurrentlyConnected()) {
            _uiState.update { it.copy(isOnline = false, showOfflineActionWarning = true) }
            return
        }
        if (state.savedApiKey.isBlank()) {
            _uiState.update { it.copy(showApiKeyScreen = true) }
            return
        }
        if (state.answerSheets.isEmpty()) {
            _uiState.update { it.copy(checkingError = "Scan or upload at least one answer sheet first.") }
            return
        }

        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    checkingSheets = true,
                    checkingError = null,
                    checkingProgressText = "Auto-grouping & checking ${state.answerSheets.size} sheet(s)...",
                    showOfflineActionWarning = false
                )
            }
            val outcome = geminiService.groupAndCheckSheets(
                rawKey = state.savedApiKey,
                subject = state.selectedSubject,
                checkingMode = state.checkingMode,
                blueprint = state.latestBlueprint,
                sheetPaths = state.answerSheets.map { it.imagePath },
                onBatchProgress = { current, total ->
                    val label = if (total > 1) {
                        "Processing batch $current of $total..."
                    } else {
                        "Grouping students & checking ${state.answerSheets.size} sheet(s)..."
                    }
                    _uiState.update { it.copy(checkingProgressText = label) }
                }
            )
            when (outcome) {
                is ApiOutcome.Success -> {
                    val saved = repository.saveGradingResults(
                        owner = user,
                        subject = state.selectedSubject,
                        checkingMode = state.checkingMode,
                        grouped = outcome.data
                    )
                    // Refresh current user count in state
                    val refreshedUser = repository.getAccountById(user.id) ?: user
                    val elapsedSec = String.format(
                        java.util.Locale.US,
                        "%.1f",
                        (System.currentTimeMillis() - startMs) / 1000.0
                    )
                    _uiState.update {
                        it.copy(
                            currentUser = refreshedUser,
                            checkingSheets = false,
                            checkingProgressText = "",
                            recentBatchResults = saved,
                            infoBanner = "Graded ${saved.size} student(s) in ${elapsedSec}s! Saved to Result Dashboard."
                        )
                    }
                }
                is ApiOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            checkingSheets = false,
                            checkingProgressText = "",
                            checkingError = outcome.message
                        )
                    }
                }
            }
        }
    }

    // --- Tab 4: Result Dashboard ---
    fun deleteResult(resultId: String) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.deleteResult(user.id, resultId)
            _uiState.update { state ->
                state.copy(recentBatchResults = state.recentBatchResults.filterNot { it.id == resultId })
            }
        }
    }

    // --- Tab 1: Super Admin Management ---
    fun createTeacherAccount(
        displayName: String,
        schoolName: String,
        email: String,
        password: String,
        expiryDateMillis: Long?
    ) {
        val user = _uiState.value.currentUser ?: return
        if (!isAuthorizedSuperAdmin(user)) return
        viewModelScope.launch {
            val result = repository.createTeacherAccount(displayName, schoolName, email, password, expiryDateMillis)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            adminStatusMessage = "Created account for ${displayName.trim()}.",
                            adminStatusIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            adminStatusMessage = err.localizedMessage ?: "Failed to create account.",
                            adminStatusIsError = true
                        )
                    }
                }
            )
        }
    }

    fun toggleBlockAccount(account: UserAccountEntity) {
        val user = _uiState.value.currentUser ?: return
        if (!isAuthorizedSuperAdmin(user)) return
        viewModelScope.launch {
            val next = !account.isBlocked
            repository.setAccountBlocked(account.id, next)
            _uiState.update {
                it.copy(
                    adminStatusMessage = "${account.displayName} is now ${if (next) "BLOCKED" else "ACTIVE"}.",
                    adminStatusIsError = false
                )
            }
        }
    }

    fun updateAccountExpiry(accountId: String, expiryMillis: Long?) {
        val user = _uiState.value.currentUser ?: return
        if (!isAuthorizedSuperAdmin(user)) return
        viewModelScope.launch {
            repository.updateAccountExpiry(accountId, expiryMillis)
            _uiState.update {
                it.copy(
                    adminStatusMessage = "Expiry date updated.",
                    adminStatusIsError = false
                )
            }
        }
    }

    fun deleteTeacherAccount(accountId: String) {
        val user = _uiState.value.currentUser ?: return
        if (!isAuthorizedSuperAdmin(user)) return
        viewModelScope.launch {
            repository.deleteTeacherAccount(accountId)
            _uiState.update {
                it.copy(
                    adminStatusMessage = "Teacher account removed.",
                    adminStatusIsError = false
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(infoBanner = null, showOfflineActionWarning = false) }
    }

    fun clearAdminStatus() {
        _uiState.update { it.copy(adminStatusMessage = null) }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }
}
