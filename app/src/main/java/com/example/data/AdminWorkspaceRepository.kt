package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminWorkspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val AUTHORIZED_ADMIN_EMAIL = "nskskkskssd@gmail.com"
        private const val COLLECTION_BOOKMARKS = "admin_collections"
        private const val COLLECTION_LOGS = "admin_logs"
    }

    private fun requireAuthorizedAdminUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin must sign in with Google before accessing workspace.")
        val email = user.email ?: ""
        check(user.isEmailVerified && email.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)) {
            "Unauthorized account ($email). Access restricted to $AUTHORIZED_ADMIN_EMAIL."
        }
        return user.uid
    }

    fun observeSavedCollections(userId: String): Flow<List<AdminCollection>> = flow {
        val uid = requireAuthorizedAdminUid()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        emitAll(
            db.collection(COLLECTION_BOOKMARKS)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminCollection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.label.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_BOOKMARKS)
                    }
                    throw error
                }
        )
    }

    fun observeAdminLogs(userId: String): Flow<List<AdminLog>> = flow {
        val uid = requireAuthorizedAdminUid()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        emitAll(
            db.collection(COLLECTION_LOGS)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_LOGS)
                    }
                    throw error
                }
        )
    }

    suspend fun addCollectionBookmark(
        userId: String,
        path: String,
        label: String,
        category: CollectionCategory
    ): Result<Unit> {
        val cleanPath = normalizeFirestorePath(path)
        val cleanLabel = label.trim()
        var docPath = COLLECTION_BOOKMARKS
        return try {
            val uid = requireAuthorizedAdminUid()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(isValidCollectionPath(cleanPath)) {
                "Collection path must have an odd number of segments (e.g., users or users/uid/notes)."
            }
            require(cleanPath.length <= 200) { "Collection path must be 200 characters or fewer." }
            require(cleanLabel.isNotEmpty() && cleanLabel.length <= 80) {
                "Label must be between 1 and 80 characters."
            }
            val docRef = db.collection(COLLECTION_BOOKMARKS).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "path" to cleanPath,
                "label" to cleanLabel,
                "category" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCollectionBookmark(
        userId: String,
        id: String,
        path: String,
        label: String,
        category: CollectionCategory
    ): Result<Unit> {
        val cleanPath = normalizeFirestorePath(path)
        val cleanLabel = label.trim()
        val docPath = "$COLLECTION_BOOKMARKS/$id"
        return try {
            val uid = requireAuthorizedAdminUid()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(id.isNotBlank()) { "Bookmark ID is required." }
            require(isValidCollectionPath(cleanPath)) { "Collection path must be valid." }
            require(cleanPath.length <= 200) { "Collection path must be 200 characters or fewer." }
            require(cleanLabel.isNotEmpty() && cleanLabel.length <= 80) {
                "Label must be between 1 and 80 characters."
            }
            db.collection(COLLECTION_BOOKMARKS).document(id).update(
                mapOf(
                    "path" to cleanPath,
                    "label" to cleanLabel,
                    "category" to category.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCollectionBookmark(userId: String, id: String): Result<Unit> {
        val docPath = "$COLLECTION_BOOKMARKS/$id"
        return try {
            val uid = requireAuthorizedAdminUid()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(id.isNotBlank()) { "Bookmark ID is required." }
            db.collection(COLLECTION_BOOKMARKS).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAdminLog(
        userId: String,
        action: LogAction,
        collectionPath: String,
        documentId: String,
        summary: String
    ): Result<Unit> {
        var docPath = COLLECTION_LOGS
        return try {
            val uid = requireAuthorizedAdminUid()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val cleanCol = normalizeFirestorePath(collectionPath).ifBlank { "root" }.take(200)
            val cleanDoc = documentId.trim().ifBlank { "unknown" }.take(128)
            val cleanSummary = summary.trim().ifBlank { action.label }.take(300)
            val docRef = db.collection(COLLECTION_LOGS).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "action" to action.name,
                    "collectionPath" to cleanCol,
                    "documentId" to cleanDoc,
                    "summary" to cleanSummary,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminLog(userId: String, logId: String): Result<Unit> {
        val docPath = "$COLLECTION_LOGS/$logId"
        return try {
            val uid = requireAuthorizedAdminUid()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(logId.isNotBlank()) { "Log ID is required." }
            db.collection(COLLECTION_LOGS).document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
