package com.example.data

import com.example.data.db.StudentResultEntity
import com.example.data.db.UserAccountEntity

/**
 * Firebase Firestore / Auth Cloud Sync Configuration Placeholder.
 *
 * To enable live multi-device cloud sync with Firebase Firestore:
 * 1. Add your project's `google-services.json` inside `/app/`.
 * 2. Uncomment `libs.firebase.firestore` and `libs.firebase.auth` in `/app/build.gradle.kts`.
 * 3. Flip [ENABLE_CLOUD_SYNC] to `true` and implement the Firestore calls below.
 *
 * Recommended Firestore Collections & Isolation Rules:
 * - `/users/{userId}`: readable/writable only by `SUPER_ADMIN` or matching `ownerId`.
 * - `/users/{ownerId}/questionPapers/{paperId}`: strictly isolated to `request.auth.uid == ownerId`.
 * - `/users/{ownerId}/studentResults/{resultId}`: strictly isolated to `request.auth.uid == ownerId`.
 *
 * Until Firebase is configured, [LocalFallbackCloudSync] transparently stores everything in Room
 * (local SQLite) so the app works 100% offline and out-of-the-box with zero crashes.
 */
object FirebaseSyncConfig {
    const val ENABLE_CLOUD_SYNC: Boolean = false
    const val USERS_COLLECTION: String = "users"
    const val RESULTS_SUBCOLLECTION: String = "studentResults"
    const val PAPERS_SUBCOLLECTION: String = "questionPapers"
}

interface CloudSyncRepository {
    val isCloudEnabled: Boolean
    val syncModeLabel: String
    suspend fun pushStudentResults(ownerId: String, results: List<StudentResultEntity>): Boolean
    suspend fun pushTeacherAccountCount(account: UserAccountEntity): Boolean
}

class LocalFallbackCloudSync : CloudSyncRepository {
    override val isCloudEnabled: Boolean = FirebaseSyncConfig.ENABLE_CLOUD_SYNC

    override val syncModeLabel: String
        get() = if (isCloudEnabled) "Cloud + Local" else "Local Safe Mode"

    override suspend fun pushStudentResults(
        ownerId: String,
        results: List<StudentResultEntity>
    ): Boolean {
        // Placeholder: replace with Firestore batch write when ENABLE_CLOUD_SYNC = true
        return false
    }

    override suspend fun pushTeacherAccountCount(account: UserAccountEntity): Boolean {
        // Placeholder: replace with Firestore document merge when ENABLE_CLOUD_SYNC = true
        return false
    }
}
