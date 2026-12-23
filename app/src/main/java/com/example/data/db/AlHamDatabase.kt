package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.SecurityUtils
import com.example.data.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

@Database(
    entities = [
        UserAccountEntity::class,
        QuestionPaperEntity::class,
        AnswerSheetEntity::class,
        StudentResultEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlHamDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun questionPaperDao(): QuestionPaperDao
    abstract fun answerSheetDao(): AnswerSheetDao
    abstract fun studentResultDao(): StudentResultDao

    suspend fun ensureSeededAccounts() = withContext(Dispatchers.IO) {
        val dao = userAccountDao()
        val existingAdmin = dao.findById(ROOT_ADMIN_ID)
        val needsAdminSync = existingAdmin == null ||
            !existingAdmin.email.equals(PRIMARY_SUPER_ADMIN_EMAIL, ignoreCase = true) ||
            existingAdmin.role != UserRole.SUPER_ADMIN.name ||
            existingAdmin.isBlocked ||
            !SecurityUtils.verifyPassword(
                DEFAULT_SUPER_ADMIN_SECRET,
                existingAdmin.passwordSalt,
                existingAdmin.passwordHash
            )

        if (needsAdminSync) {
            // Remove any stale seeded admin row holding the same email before upserting admin-root
            dao.findByEmail(PRIMARY_SUPER_ADMIN_EMAIL)?.let { collision ->
                if (collision.id != ROOT_ADMIN_ID) {
                    dao.deleteTeacherById(collision.id)
                }
            }
            val adminSalt = SecurityUtils.generateSalt()
            dao.upsert(
                UserAccountEntity(
                    id = ROOT_ADMIN_ID,
                    email = PRIMARY_SUPER_ADMIN_EMAIL,
                    displayName = "Super Admin",
                    schoolName = "Al-Ham Nibras HQ",
                    role = UserRole.SUPER_ADMIN.name,
                    passwordSalt = adminSalt,
                    passwordHash = SecurityUtils.hashPassword(DEFAULT_SUPER_ADMIN_SECRET, adminSalt),
                    isBlocked = false,
                    expiryDateMillis = null,
                    checkedPapersCount = existingAdmin?.checkedPapersCount ?: 0
                )
            )
        }

        val hasAnyTeacher = dao.countAll() > 1
        if (!hasAnyTeacher) {
            val teacherSalt = SecurityUtils.generateSalt()
            dao.upsert(
                UserAccountEntity(
                    id = UUID.randomUUID().toString(),
                    email = "teacher@alhamnibras.edu",
                    displayName = "Demo Teacher",
                    schoolName = "Al-Ham Nibras Model School",
                    role = UserRole.TEACHER.name,
                    passwordSalt = teacherSalt,
                    passwordHash = SecurityUtils.hashPassword("Teacher@1234", teacherSalt),
                    isBlocked = false,
                    expiryDateMillis = System.currentTimeMillis() + 365L * 24L * 60L * 60L * 1000L,
                    checkedPapersCount = 0
                )
            )
        }
    }

    companion object {
        const val ROOT_ADMIN_ID = "admin-root"
        const val PRIMARY_SUPER_ADMIN_EMAIL = "aw6634760@gmail.com"
        val ALLOWED_SUPER_ADMIN_EMAILS = setOf(
            "aw6634760@gmail.com",
            "aw66347602gmail.com"
        )
        private const val DEFAULT_SUPER_ADMIN_SECRET = "ranasonurajput"

        fun isAllowedSuperAdminEmail(email: String): Boolean {
            return email.trim().lowercase() in ALLOWED_SUPER_ADMIN_EMAILS
        }

        @Volatile
        private var INSTANCE: AlHamDatabase? = null

        fun getInstance(context: Context): AlHamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlHamDatabase::class.java,
                    "al_ham_nibras_local.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
