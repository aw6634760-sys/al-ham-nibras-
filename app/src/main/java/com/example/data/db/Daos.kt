package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts ORDER BY CASE WHEN role = 'SUPER_ADMIN' THEN 0 ELSE 1 END, createdAtMillis DESC")
    fun observeAllAccounts(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): UserAccountEntity?

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: UserAccountEntity)

    @Update
    suspend fun update(account: UserAccountEntity)

    @Query("UPDATE user_accounts SET isBlocked = :blocked WHERE id = :id")
    suspend fun setBlocked(id: String, blocked: Boolean)

    @Query("UPDATE user_accounts SET expiryDateMillis = :expiryMillis WHERE id = :id")
    suspend fun updateExpiry(id: String, expiryMillis: Long?)

    @Query("UPDATE user_accounts SET checkedPapersCount = checkedPapersCount + :delta WHERE id = :id")
    suspend fun incrementCheckedCount(id: String, delta: Int)

    @Query("DELETE FROM user_accounts WHERE id = :id AND role != 'SUPER_ADMIN'")
    suspend fun deleteTeacherById(id: String)
}

@Dao
interface QuestionPaperDao {
    @Query("SELECT * FROM question_papers WHERE ownerId = :ownerId ORDER BY updatedAtMillis DESC LIMIT 1")
    fun observeLatestForOwner(ownerId: String): Flow<QuestionPaperEntity?>

    @Query("SELECT * FROM question_papers WHERE ownerId = :ownerId AND id = :paperId LIMIT 1")
    suspend fun getByIdForOwner(ownerId: String, paperId: String): QuestionPaperEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(paper: QuestionPaperEntity)

    @Query("DELETE FROM question_papers WHERE ownerId = :ownerId")
    suspend fun clearForOwner(ownerId: String)
}

@Dao
interface AnswerSheetDao {
    @Query("SELECT * FROM answer_sheets WHERE ownerId = :ownerId ORDER BY orderIndex ASC, capturedAtMillis ASC")
    fun observeSheetsForOwner(ownerId: String): Flow<List<AnswerSheetEntity>>

    @Query("SELECT * FROM answer_sheets WHERE ownerId = :ownerId ORDER BY orderIndex ASC, capturedAtMillis ASC")
    suspend fun getSheetsForOwner(ownerId: String): List<AnswerSheetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sheets: List<AnswerSheetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sheet: AnswerSheetEntity)

    @Query("DELETE FROM answer_sheets WHERE ownerId = :ownerId AND id = :sheetId")
    suspend fun deleteById(ownerId: String, sheetId: String)

    @Query("DELETE FROM answer_sheets WHERE ownerId = :ownerId")
    suspend fun clearForOwner(ownerId: String)
}

@Dao
interface StudentResultDao {
    // Strictly isolated to ownerId — no teacher can ever read another teacher's results
    @Query("SELECT * FROM student_results WHERE ownerId = :ownerId ORDER BY createdAtMillis DESC")
    fun observeResultsForOwner(ownerId: String): Flow<List<StudentResultEntity>>

    @Query("SELECT COUNT(*) FROM student_results WHERE ownerId = :ownerId")
    suspend fun countForOwner(ownerId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(results: List<StudentResultEntity>)

    @Query("UPDATE student_results SET syncedToCloud = 1 WHERE ownerId = :ownerId AND id IN (:ids)")
    suspend fun markSynced(ownerId: String, ids: List<String>)

    @Query("DELETE FROM student_results WHERE ownerId = :ownerId AND id = :id")
    suspend fun deleteById(ownerId: String, id: String)
}
