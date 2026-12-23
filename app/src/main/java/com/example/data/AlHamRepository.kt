package com.example.data

import com.example.data.db.AlHamDatabase
import com.example.data.db.AnswerSheetEntity
import com.example.data.db.QuestionPaperEntity
import com.example.data.db.StudentResultEntity
import com.example.data.db.UserAccountEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class AuthResult {
    data class Success(val account: UserAccountEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AlHamRepository(
    private val database: AlHamDatabase,
    val sessionStore: SessionStore,
    private val cloudSync: CloudSyncRepository = LocalFallbackCloudSync()
) {
    private val userDao = database.userAccountDao()
    private val paperDao = database.questionPaperDao()
    private val sheetDao = database.answerSheetDao()
    private val resultDao = database.studentResultDao()

    val syncModeLabel: String get() = cloudSync.syncModeLabel

    suspend fun initialize() {
        database.ensureSeededAccounts()
    }

    suspend fun restoreLoggedInAccount(): UserAccountEntity? = withContext(Dispatchers.IO) {
        val savedId = sessionStore.getLoggedInUserId() ?: return@withContext null
        val account = userDao.findById(savedId) ?: return@withContext null
        if (account.role == UserRole.SUPER_ADMIN.name && !AlHamDatabase.isAllowedSuperAdminEmail(account.email)) {
            sessionStore.clearSessionOnly()
            return@withContext null
        }
        if (account.isBlocked) {
            sessionStore.clearSessionOnly()
            return@withContext null
        }
        val expiry = account.expiryDateMillis
        if (account.role != UserRole.SUPER_ADMIN.name && expiry != null && System.currentTimeMillis() > expiry) {
            sessionStore.clearSessionOnly()
            return@withContext null
        }
        account
    }

    suspend fun login(email: String, password: String, expectedRole: UserRole): AuthResult =
        withContext(Dispatchers.IO) {
            val cleanEmail = email.trim().lowercase()
            if (cleanEmail.isEmpty() || password.isEmpty()) {
                return@withContext AuthResult.Error("Please enter both email and password.")
            }

            if (expectedRole == UserRole.SUPER_ADMIN && !AlHamDatabase.isAllowedSuperAdminEmail(cleanEmail)) {
                return@withContext AuthResult.Error("Unauthorized email for Super Admin access.")
            }

            val lookupEmail = if (expectedRole == UserRole.SUPER_ADMIN) {
                AlHamDatabase.PRIMARY_SUPER_ADMIN_EMAIL
            } else {
                cleanEmail
            }

            val account = userDao.findByEmail(lookupEmail)
                ?: return@withContext AuthResult.Error("No account found with this email.")

            if (account.role != expectedRole.name) {
                val hint = if (expectedRole == UserRole.SUPER_ADMIN) {
                    "Please use the Teacher Login tab for teacher accounts."
                } else {
                    "Please use the Super Admin Login tab for admin accounts."
                }
                return@withContext AuthResult.Error(hint)
            }

            if (expectedRole == UserRole.SUPER_ADMIN && !AlHamDatabase.isAllowedSuperAdminEmail(account.email)) {
                return@withContext AuthResult.Error("Unauthorized email for Super Admin access.")
            }

            if (!SecurityUtils.verifyPassword(password, account.passwordSalt, account.passwordHash)) {
                return@withContext AuthResult.Error("Incorrect password. Please try again.")
            }

            if (account.isBlocked) {
                return@withContext AuthResult.Error("This account is blocked by Super Admin.")
            }

            val expiry = account.expiryDateMillis
            if (account.role != UserRole.SUPER_ADMIN.name && expiry != null && System.currentTimeMillis() > expiry) {
                return@withContext AuthResult.Error("Account validity has expired. Contact Super Admin.")
            }

            sessionStore.saveLoggedInUserId(account.id)
            AuthResult.Success(account)
        }

    fun logout() {
        sessionStore.clearSessionOnly()
    }

    // --- Admin Management (Super Admin only) ---
    fun observeAllAccounts(): Flow<List<UserAccountEntity>> = userDao.observeAllAccounts()

    suspend fun createTeacherAccount(
        displayName: String,
        schoolName: String,
        email: String,
        password: String,
        expiryDateMillis: Long?
    ): Result<UserAccountEntity> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (AlHamDatabase.isAllowedSuperAdminEmail(cleanEmail)) {
            return@withContext Result.failure(
                IllegalArgumentException("This email is reserved for Super Admin.")
            )
        }
        if (displayName.isBlank() || schoolName.isBlank() || cleanEmail.isBlank() || password.length < 6) {
            return@withContext Result.failure(
                IllegalArgumentException("All fields required (password min 6 characters).")
            )
        }
        if (userDao.findByEmail(cleanEmail) != null) {
            return@withContext Result.failure(
                IllegalArgumentException("An account with this email already exists.")
            )
        }
        val salt = SecurityUtils.generateSalt()
        val account = UserAccountEntity(
            id = UUID.randomUUID().toString(),
            email = cleanEmail,
            displayName = displayName.trim(),
            schoolName = schoolName.trim(),
            role = UserRole.TEACHER.name,
            passwordSalt = salt,
            passwordHash = SecurityUtils.hashPassword(password, salt),
            isBlocked = false,
            expiryDateMillis = expiryDateMillis,
            checkedPapersCount = 0
        )
        userDao.upsert(account)
        Result.success(account)
    }

    suspend fun setAccountBlocked(accountId: String, blocked: Boolean) = withContext(Dispatchers.IO) {
        userDao.setBlocked(accountId, blocked)
    }

    suspend fun updateAccountExpiry(accountId: String, expiryMillis: Long?) = withContext(Dispatchers.IO) {
        userDao.updateExpiry(accountId, expiryMillis)
    }

    suspend fun deleteTeacherAccount(accountId: String) = withContext(Dispatchers.IO) {
        userDao.deleteTeacherById(accountId)
    }

    suspend fun getAccountById(id: String): UserAccountEntity? = withContext(Dispatchers.IO) {
        userDao.findById(id)
    }

    // --- Question Paper Setup (Strictly isolated to ownerId) ---
    fun observeLatestQuestionPaper(ownerId: String): Flow<QuestionPaperEntity?> =
        paperDao.observeLatestForOwner(ownerId)

    suspend fun saveQuestionPaper(
        ownerId: String,
        subject: String,
        blueprint: QuestionPaperBlueprint,
        rawNotes: String
    ): QuestionPaperEntity = withContext(Dispatchers.IO) {
        val entity = QuestionPaperEntity(
            id = "qp-$ownerId",
            ownerId = ownerId,
            subject = subject,
            detectedMedium = blueprint.detectedMedium,
            extractedJson = blueprint.toJson(),
            rawNotes = rawNotes,
            totalMaxMarks = blueprint.totalMaxMarks,
            updatedAtMillis = System.currentTimeMillis()
        )
        paperDao.upsert(entity)
        entity
    }

    suspend fun clearQuestionPaper(ownerId: String) = withContext(Dispatchers.IO) {
        paperDao.clearForOwner(ownerId)
    }

    // --- Answer Sheets (Strictly isolated to ownerId) ---
    fun observeSheets(ownerId: String): Flow<List<AnswerSheetEntity>> =
        sheetDao.observeSheetsForOwner(ownerId)

    suspend fun getSheets(ownerId: String): List<AnswerSheetEntity> =
        withContext(Dispatchers.IO) { sheetDao.getSheetsForOwner(ownerId) }

    suspend fun addSheet(ownerId: String, filePath: String, sizeBytes: Long) =
        withContext(Dispatchers.IO) {
            val existing = sheetDao.getSheetsForOwner(ownerId)
            val nextIndex = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            sheetDao.insert(
                AnswerSheetEntity(
                    id = UUID.randomUUID().toString(),
                    ownerId = ownerId,
                    imagePath = filePath,
                    orderIndex = nextIndex,
                    sizeBytes = sizeBytes
                )
            )
        }

    suspend fun deleteSheet(ownerId: String, sheet: AnswerSheetEntity) =
        withContext(Dispatchers.IO) {
            sheetDao.deleteById(ownerId, sheet.id)
            runCatching { File(sheet.imagePath).delete() }
        }

    suspend fun clearSheets(ownerId: String) = withContext(Dispatchers.IO) {
        val existing = sheetDao.getSheetsForOwner(ownerId)
        sheetDao.clearForOwner(ownerId)
        existing.forEach { runCatching { File(it.imagePath).delete() } }
    }

    // --- Student Results (Strictly isolated to ownerId) ---
    fun observeResults(ownerId: String): Flow<List<StudentResultEntity>> =
        resultDao.observeResultsForOwner(ownerId)

    suspend fun saveGradingResults(
        owner: UserAccountEntity,
        subject: String,
        checkingMode: CheckingMode,
        grouped: List<GroupedStudentGrading>
    ): List<StudentResultEntity> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entities = grouped.mapIndexed { idx, group ->
            val awarded = group.questions.sumOf { it.marksAwarded }
            val max = group.questions.sumOf { it.maxMarks }.let { if (it <= 0.0) 1.0 else it }
            val pct = ((awarded / max) * 100.0).coerceIn(0.0, 100.0)
            StudentResultEntity(
                id = UUID.randomUUID().toString(),
                ownerId = owner.id,
                schoolName = owner.schoolName,
                teacherName = owner.displayName,
                subject = subject,
                detectedMedium = group.detectedMedium,
                checkingMode = checkingMode.title,
                studentName = group.studentName,
                rollNumber = group.rollNumber,
                totalMarksAwarded = awarded,
                totalMaxMarks = max,
                percentage = pct,
                questionsJson = GradedQuestionJson.encode(group.questions),
                sheetCount = group.sheetCount,
                sheetRangeLabel = group.sheetRangeLabel,
                createdAtMillis = now - idx,
                syncedToCloud = false
            )
        }
        resultDao.insertAll(entities)
        // Increment teacher's exact checked paper count (1 per grouped student paper checked)
        userDao.incrementCheckedCount(owner.id, entities.size)

        // Optional cloud sync hook (no-op unless Firebase ENABLE_CLOUD_SYNC = true)
        if (cloudSync.isCloudEnabled) {
            val pushed = cloudSync.pushStudentResults(owner.id, entities)
            if (pushed) {
                resultDao.markSynced(owner.id, entities.map { it.id })
            }
            userDao.findById(owner.id)?.let { updated ->
                cloudSync.pushTeacherAccountCount(updated)
            }
        }
        entities
    }

    suspend fun deleteResult(ownerId: String, resultId: String) = withContext(Dispatchers.IO) {
        resultDao.deleteById(ownerId, resultId)
    }
}
