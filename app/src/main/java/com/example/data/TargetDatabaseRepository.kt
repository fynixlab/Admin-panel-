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
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TargetDatabaseRepository(
    private val targetDb: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.user_app_firestore_database_id)
        )
    )

    companion object {
        const val MAIN_NOTICE_DOC = "notices/main_notice"
        const val SPLASH_AD_DOC = "ads/splash_ad"
        const val APP_UPDATE_DOC = "app_config/update_config"
    }

    private fun requireAuthorizedAdmin() {
        val user = auth.currentUser
            ?: throw IllegalStateException("অ্যাডমিন প্যানেল ব্যবহার করতে Google দিয়ে সাইন-ইন করুন।")
        val email = user.email ?: ""
        check(user.isEmailVerified && email.equals(AdminWorkspaceRepository.AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)) {
            "$email অ্যাকাউন্টের অনুমতি নেই।"
        }
    }

    fun observeUsers(collectionPath: String = "users", limit: Long = 200L): Flow<List<AppUserSummary>> = flow {
        requireAuthorizedAdmin()
        val cleanPath = normalizeFirestorePath(collectionPath)
        require(isValidCollectionPath(cleanPath)) { "সঠিক কালেকশন পাথ দিন।" }
        emitAll(
            targetDb.collection(cleanPath)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { AppUserSummary.fromSnapshot(it) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, cleanPath)
                    }
                    throw error
                }
        )
    }

    fun observeNoticeConfig(): Flow<NoticeConfig> = flow {
        requireAuthorizedAdmin()
        emitAll(
            targetDb.document(MAIN_NOTICE_DOC)
                .snapshots()
                .map { snap ->
                    NoticeConfig(
                        enabled = snap.getBoolean("enabled") ?: false,
                        title = snap.getString("title") ?: "",
                        message = snap.getString("message") ?: "",
                        type = snap.getString("type") ?: "INFO",
                        updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, MAIN_NOTICE_DOC)
                    }
                    throw error
                }
        )
    }

    fun observeAdConfig(): Flow<AdConfig> = flow {
        requireAuthorizedAdmin()
        emitAll(
            targetDb.document(SPLASH_AD_DOC)
                .snapshots()
                .map { snap ->
                    AdConfig(
                        enabled = snap.getBoolean("enabled") ?: false,
                        durationSeconds = snap.getLong("durationSeconds") ?: 5L,
                        title = snap.getString("title") ?: "",
                        message = snap.getString("message") ?: "",
                        imageUrl = snap.getString("imageUrl") ?: "",
                        targetUrl = snap.getString("targetUrl") ?: "",
                        buttonText = snap.getString("buttonText") ?: "বিস্তারিত দেখুন",
                        updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, SPLASH_AD_DOC)
                    }
                    throw error
                }
        )
    }

    fun observeUpdateConfig(): Flow<UpdateConfig> = flow {
        requireAuthorizedAdmin()
        emitAll(
            targetDb.document(APP_UPDATE_DOC)
                .snapshots()
                .map { snap ->
                    UpdateConfig(
                        enabled = snap.getBoolean("enabled") ?: false,
                        forceUpdate = snap.getBoolean("forceUpdate") ?: false,
                        latestVersion = snap.getString("latestVersion") ?: "1.0.0",
                        message = snap.getString("message") ?: "",
                        downloadUrl = snap.getString("downloadUrl") ?: "",
                        updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, APP_UPDATE_DOC)
                    }
                    throw error
                }
        )
    }

    suspend fun saveNoticeConfig(
        enabled: Boolean,
        title: String,
        message: String,
        type: String
    ): Result<Unit> = try {
        requireAuthorizedAdmin()
        val payload = mapOf(
            "enabled" to enabled,
            "title" to title.trim(),
            "message" to message.trim(),
            "type" to type,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        targetDb.document(MAIN_NOTICE_DOC).set(payload, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, MAIN_NOTICE_DOC)
        Result.failure(e)
    }

    suspend fun saveAdConfig(
        enabled: Boolean,
        durationSeconds: Long,
        title: String,
        message: String,
        imageUrl: String,
        targetUrl: String,
        buttonText: String
    ): Result<Unit> = try {
        requireAuthorizedAdmin()
        val safeDuration = durationSeconds.coerceIn(1L, 60L)
        val payload = mapOf(
            "enabled" to enabled,
            "durationSeconds" to safeDuration,
            "title" to title.trim(),
            "message" to message.trim(),
            "imageUrl" to imageUrl.trim(),
            "targetUrl" to targetUrl.trim(),
            "buttonText" to buttonText.trim().ifBlank { "বিস্তারিত দেখুন" },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        targetDb.document(SPLASH_AD_DOC).set(payload, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, SPLASH_AD_DOC)
        Result.failure(e)
    }

    suspend fun saveUpdateConfig(
        enabled: Boolean,
        forceUpdate: Boolean,
        latestVersion: String,
        message: String,
        downloadUrl: String
    ): Result<Unit> = try {
        requireAuthorizedAdmin()
        val payload = mapOf(
            "enabled" to enabled,
            "forceUpdate" to forceUpdate,
            "latestVersion" to latestVersion.trim().ifBlank { "1.0.0" },
            "message" to message.trim(),
            "downloadUrl" to downloadUrl.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        targetDb.document(APP_UPDATE_DOC).set(payload, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, APP_UPDATE_DOC)
        Result.failure(e)
    }

    suspend fun toggleUserBlocked(documentPath: String, blockUser: Boolean): Result<Unit> {
        val cleanPath = normalizeFirestorePath(documentPath)
        return try {
            requireAuthorizedAdmin()
            require(isValidDocumentPath(cleanPath)) { "সঠিক ইউজার ডকুমেন্ট পাথ নয়।" }
            targetDb.document(cleanPath).set(
                mapOf(
                    "isBlocked" to blockUser,
                    "blocked" to blockUser,
                    "status" to if (blockUser) "blocked" else "active",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, cleanPath)
            Result.failure(e)
        }
    }

    suspend fun addSimpleUser(
        collectionPath: String,
        name: String,
        phone: String,
        email: String,
        pin: String
    ): Result<String> {
        val cleanPath = normalizeFirestorePath(collectionPath)
        return try {
            requireAuthorizedAdmin()
            require(isValidCollectionPath(cleanPath)) { "সঠিক কালেকশন পাথ নয়।" }
            require(name.isNotBlank()) { "ইউজারের নাম লিখুন।" }
            val docRef = targetDb.collection(cleanPath).document()
            val payload = linkedMapOf<String, Any>(
                "name" to name.trim(),
                "isBlocked" to false,
                "isOnline" to false,
                "status" to "offline",
                "currentActivity" to "নতুন অ্যাকাউন্ট তৈরি হয়েছে",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim()
            if (email.isNotBlank()) payload["email"] = email.trim()
            if (pin.isNotBlank()) payload["pin"] = pin.trim()
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, cleanPath)
            Result.failure(e)
        }
    }

    fun observeCollection(collectionPath: String, limit: Long = 100L): Flow<List<TargetDocument>> = flow {
        requireAuthorizedAdmin()
        val cleanPath = normalizeFirestorePath(collectionPath)
        require(isValidCollectionPath(cleanPath)) {
            "সঠিক কালেকশন পাথ দিন (যেমন: users বা notices)।"
        }
        emitAll(
            targetDb.collection(cleanPath)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { TargetDocument.fromSnapshot(it) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, cleanPath)
                    }
                    throw error
                }
        )
    }

    fun observeDocument(documentPath: String): Flow<TargetDocument?> = flow {
        requireAuthorizedAdmin()
        val cleanPath = normalizeFirestorePath(documentPath)
        require(isValidDocumentPath(cleanPath)) {
            "সঠিক ডকুমেন্ট পাথ নয় '$documentPath'।"
        }
        emitAll(
            targetDb.document(cleanPath)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) TargetDocument.fromSnapshot(snapshot) else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, cleanPath)
                    }
                    throw error
                }
        )
    }

    suspend fun probeCollection(preset: CollectionProbePreset): CollectionProbeResult {
        val cleanPath = normalizeFirestorePath(preset.path)
        return try {
            requireAuthorizedAdmin()
            val snap = targetDb.collection(cleanPath).limit(25).get().await()
            if (snap.isEmpty) {
                CollectionProbeResult(preset, ProbeStatus.EMPTY, 0)
            } else {
                CollectionProbeResult(preset, ProbeStatus.POPULATED, snap.size())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.LIST, cleanPath)
            val status = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                ProbeStatus.DENIED
            } else {
                ProbeStatus.ERROR
            }
            CollectionProbeResult(preset, status, 0, e.localizedMessage ?: e.code.name)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, cleanPath)
            CollectionProbeResult(preset, ProbeStatus.ERROR, 0, e.localizedMessage ?: "স্ক্যান ব্যর্থ")
        }
    }

    suspend fun createDocument(
        collectionPath: String,
        customDocumentId: String?,
        fields: Map<String, Any?>
    ): Result<String> {
        val cleanPath = normalizeFirestorePath(collectionPath)
        var targetDocPath = cleanPath
        return try {
            requireAuthorizedAdmin()
            require(isValidCollectionPath(cleanPath)) { "সঠিক কালেকশন পাথ নয় '$collectionPath'।" }
            val cleanId = customDocumentId?.trim()?.takeIf { it.isNotEmpty() }
            val docRef = if (cleanId != null) {
                require(!cleanId.contains('/')) { "ডকুমেন্ট আইডিতে '/' থাকতে পারবে না।" }
                targetDb.collection(cleanPath).document(cleanId)
            } else {
                targetDb.collection(cleanPath).document()
            }
            targetDocPath = docRef.path
            val sanitizedPayload = fields.filterKeys { it != "id" }
            docRef.set(sanitizedPayload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, targetDocPath)
            Result.failure(e)
        }
    }

    suspend fun upsertField(
        documentPath: String,
        fieldName: String,
        value: Any?
    ): Result<Unit> {
        val cleanPath = normalizeFirestorePath(documentPath)
        return try {
            requireAuthorizedAdmin()
            require(isValidDocumentPath(cleanPath)) { "সঠিক ডকুমেন্ট পাথ নয়।" }
            val cleanField = fieldName.trim()
            require(cleanField.isNotEmpty()) { "ফিল্ডের নাম দিন।" }
            targetDb.document(cleanPath).set(
                mapOf(cleanField to value),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, cleanPath)
            Result.failure(e)
        }
    }

    suspend fun deleteField(
        documentPath: String,
        fieldName: String
    ): Result<Unit> {
        val cleanPath = normalizeFirestorePath(documentPath)
        return try {
            requireAuthorizedAdmin()
            require(isValidDocumentPath(cleanPath)) { "সঠিক ডকুমেন্ট পাথ নয়।" }
            val cleanField = fieldName.trim()
            require(cleanField.isNotEmpty()) { "ফিল্ডের নাম দিন।" }
            targetDb.document(cleanPath).update(
                mapOf(cleanField to FieldValue.delete())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, cleanPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(documentPath: String): Result<Unit> {
        val cleanPath = normalizeFirestorePath(documentPath)
        return try {
            requireAuthorizedAdmin()
            require(isValidDocumentPath(cleanPath)) { "সঠিক ডকুমেন্ট পাথ নয়।" }
            targetDb.document(cleanPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, cleanPath)
            Result.failure(e)
        }
    }
}
