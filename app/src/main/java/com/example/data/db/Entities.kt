package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val schoolName: String,
    val role: String, // "SUPER_ADMIN" or "TEACHER"
    val passwordSalt: String,
    val passwordHash: String,
    val isBlocked: Boolean = false,
    val expiryDateMillis: Long? = null,
    val checkedPapersCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "question_papers",
    indices = [Index(value = ["ownerId"])]
)
data class QuestionPaperEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val subject: String,
    val detectedMedium: String,
    val extractedJson: String,
    val rawNotes: String,
    val totalMaxMarks: Double,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "answer_sheets",
    indices = [Index(value = ["ownerId"])]
)
data class AnswerSheetEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val imagePath: String,
    val orderIndex: Int,
    val sizeBytes: Long,
    val capturedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "student_results",
    indices = [Index(value = ["ownerId"]), Index(value = ["createdAtMillis"])]
)
data class StudentResultEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val schoolName: String,
    val teacherName: String,
    val subject: String,
    val detectedMedium: String,
    val checkingMode: String,
    val studentName: String,
    val rollNumber: String,
    val totalMarksAwarded: Double,
    val totalMaxMarks: Double,
    val percentage: Double,
    val questionsJson: String,
    val sheetCount: Int,
    val sheetRangeLabel: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncedToCloud: Boolean = false
)
