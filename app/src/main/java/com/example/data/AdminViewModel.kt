package com.example.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val workspaceRepo: AdminWorkspaceRepository,
    private val targetRepo: TargetDatabaseRepository,
    private val currentUserId: String,
    val adminEmail: String
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _userCollectionPath = MutableStateFlow("users")
    val userCollectionPath: StateFlow<String> = _userCollectionPath.asStateFlow()

    private val _usersRefreshTrigger = MutableStateFlow(0)

    private val _selectedCollectionPath = MutableStateFlow("users")
    val selectedCollectionPath: StateFlow<String> = _selectedCollectionPath.asStateFlow()

    private val _collectionRefreshTrigger = MutableStateFlow(0)

    private val _selectedDocumentPath = MutableStateFlow<String?>(null)
    val selectedDocumentPath: StateFlow<String?> = _selectedDocumentPath.asStateFlow()

    private val _probeResults = MutableStateFlow<List<CollectionProbeResult>>(emptyList())
    val probeResults: StateFlow<List<CollectionProbeResult>> = _probeResults.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val usersState: StateFlow<UiState<List<AppUserSummary>>> =
        combine(_userCollectionPath, _usersRefreshTrigger) { path, _ -> path }
            .flatMapLatest { path ->
                targetRepo.observeUsers(path)
                    .map<List<AppUserSummary>, UiState<List<AppUserSummary>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreRootError(error)
                        emit(UiState.Error(root.localizedMessage ?: "ইউজার তালিকা লোড করা যায়নি"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val noticeConfigState: StateFlow<UiState<NoticeConfig>> =
        targetRepo.observeNoticeConfig()
            .map<NoticeConfig, UiState<NoticeConfig>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreRootError(error)
                emit(UiState.Error(root.localizedMessage ?: "নোটিশ তথ্য লোড হয়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val adConfigState: StateFlow<UiState<AdConfig>> =
        targetRepo.observeAdConfig()
            .map<AdConfig, UiState<AdConfig>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreRootError(error)
                emit(UiState.Error(root.localizedMessage ?: "অ্যাড তথ্য লোড হয়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val updateConfigState: StateFlow<UiState<UpdateConfig>> =
        targetRepo.observeUpdateConfig()
            .map<UpdateConfig, UiState<UpdateConfig>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreRootError(error)
                emit(UiState.Error(root.localizedMessage ?: "আপডেট তথ্য লোড হয়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val savedCollectionsState: StateFlow<UiState<List<AdminCollection>>> =
        workspaceRepo.observeSavedCollections(currentUserId)
            .map<List<AdminCollection>, UiState<List<AdminCollection>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreRootError(error)
                emit(UiState.Error(root.localizedMessage ?: "বুকমার্ক লোড করা যায়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val logsState: StateFlow<UiState<List<AdminLog>>> =
        workspaceRepo.observeAdminLogs(currentUserId)
            .map<List<AdminLog>, UiState<List<AdminLog>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreRootError(error)
                emit(UiState.Error(root.localizedMessage ?: "অ্যাক্টিভিটি লগ লোড করা যায়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val documentsState: StateFlow<UiState<List<TargetDocument>>> =
        combine(_selectedCollectionPath, _collectionRefreshTrigger) { path, _ -> path }
            .flatMapLatest { path ->
                val clean = normalizeFirestorePath(path)
                if (!isValidCollectionPath(clean)) {
                    flowOf(UiState.Error("কালেকশন পাথ সঠিক নয় (যেমন: users বা notices)।"))
                } else {
                    targetRepo.observeCollection(clean)
                        .map<List<TargetDocument>, UiState<List<TargetDocument>>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreRootError(error)
                            emit(UiState.Error(root.localizedMessage ?: "'$clean' পড়া সম্ভব হয়নি"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val inspectedDocumentState: StateFlow<UiState<TargetDocument?>> =
        _selectedDocumentPath
            .flatMapLatest { docPath ->
                if (docPath.isNullOrBlank()) {
                    flowOf(UiState.Success(null))
                } else {
                    targetRepo.observeDocument(docPath)
                        .map<TargetDocument?, UiState<TargetDocument?>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreRootError(error)
                            emit(UiState.Error(root.localizedMessage ?: "ডকুমেন্ট লোড হয়নি"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        probeCommonCollections()
    }

    fun refreshUsers() {
        _usersRefreshTrigger.value += 1
    }

    fun setUserCollectionPath(path: String) {
        val clean = normalizeFirestorePath(path)
        if (isValidCollectionPath(clean)) {
            _userCollectionPath.value = clean
        }
    }

    fun selectCollection(path: String) {
        val normalized = normalizeFirestorePath(path)
        if (normalized.isNotBlank()) {
            _selectedCollectionPath.value = normalized
            _selectedDocumentPath.value = null
        }
    }

    fun refreshCurrentCollection() {
        _collectionRefreshTrigger.value += 1
    }

    fun openDocument(docPath: String) {
        _selectedDocumentPath.value = normalizeFirestorePath(docPath)
    }

    fun closeDocument() {
        _selectedDocumentPath.value = null
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun saveNotice(enabled: Boolean, title: String, message: String, type: String) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val res = targetRepo.saveNoticeConfig(enabled, title, message, type)
                res.onSuccess {
                    workspaceRepo.recordAdminLog(
                        currentUserId, LogAction.UPDATE, "notices", "main_notice",
                        if (enabled) "নোটিশ চালু করা হয়েছে: $title" else "নোটিশ বন্ধ করা হয়েছে"
                    )
                    _feedbackMessage.value = if (enabled) "নোটিশ সেভ ও চালু হয়েছে!" else "নোটিশ বন্ধ করা হয়েছে।"
                }.onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "নোটিশ সেভ করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun toggleNotice(current: NoticeConfig) {
        saveNotice(!current.enabled, current.title, current.message, current.type)
    }

    fun saveAd(
        enabled: Boolean,
        durationSeconds: Long,
        title: String,
        message: String,
        imageUrl: String,
        targetUrl: String,
        buttonText: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val res = targetRepo.saveAdConfig(
                    enabled, durationSeconds, title, message, imageUrl, targetUrl, buttonText
                )
                res.onSuccess {
                    workspaceRepo.recordAdminLog(
                        currentUserId, LogAction.UPDATE, "ads", "splash_ad",
                        if (enabled) "${durationSeconds}সে. অ্যাড চালু হয়েছে: $title" else "অ্যাড বন্ধ করা হয়েছে"
                    )
                    _feedbackMessage.value = if (enabled) "${durationSeconds} সেকেন্ডের অ্যাড চালু হয়েছে!" else "অ্যাড বন্ধ করা হয়েছে।"
                }.onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "অ্যাড সেভ করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun toggleAd(current: AdConfig) {
        saveAd(
            enabled = !current.enabled,
            durationSeconds = current.durationSeconds,
            title = current.title,
            message = current.message,
            imageUrl = current.imageUrl,
            targetUrl = current.targetUrl,
            buttonText = current.buttonText
        )
    }

    fun saveUpdate(
        enabled: Boolean,
        forceUpdate: Boolean,
        latestVersion: String,
        message: String,
        downloadUrl: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val res = targetRepo.saveUpdateConfig(enabled, forceUpdate, latestVersion, message, downloadUrl)
                res.onSuccess {
                    workspaceRepo.recordAdminLog(
                        currentUserId, LogAction.UPDATE, "app_config", "update_config",
                        if (enabled) "অ্যাপ আপডেট ($latestVersion) চালু করা হয়েছে" else "আপডেট পপ-আপ বন্ধ করা হয়েছে"
                    )
                    _feedbackMessage.value = if (enabled) "আপডেট নোটিশ চালু হয়েছে!" else "আপডেট নোটিশ বন্ধ করা হয়েছে।"
                }.onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "আপডেট তথ্য সেভ করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun toggleUpdate(current: UpdateConfig) {
        saveUpdate(
            enabled = !current.enabled,
            forceUpdate = current.forceUpdate,
            latestVersion = current.latestVersion,
            message = current.message,
            downloadUrl = current.downloadUrl
        )
    }

    fun toggleUserBlocked(user: AppUserSummary) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val nextBlocked = !user.isBlocked
                val res = targetRepo.toggleUserBlocked(user.path, nextBlocked)
                res.onSuccess {
                    workspaceRepo.recordAdminLog(
                        currentUserId,
                        LogAction.UPDATE,
                        _userCollectionPath.value,
                        user.id,
                        if (nextBlocked) "${user.displayName}-কে ব্লক করা হয়েছে" else "${user.displayName}-কে আনব্লক করা হয়েছে"
                    )
                    _feedbackMessage.value = if (nextBlocked) "${user.displayName} ব্লক হয়েছেন" else "${user.displayName} আনব্লক হয়েছেন"
                }.onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "পরিবর্তন করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun addSimpleUser(name: String, phone: String, email: String, pin: String) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val col = _userCollectionPath.value
                val res = targetRepo.addSimpleUser(col, name, phone, email, pin)
                res.onSuccess { newId ->
                    workspaceRepo.recordAdminLog(
                        currentUserId, LogAction.CREATE, col, newId,
                        "নতুন ইউজার যোগ করা হয়েছে: $name"
                    )
                    _feedbackMessage.value = "নতুন ইউজার '$name' যোগ হয়েছে!"
                }.onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "ইউজার যোগ করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun probeCommonCollections() {
        if (_isProbing.value) return
        viewModelScope.launch {
            _isProbing.value = true
            try {
                val saved = (savedCollectionsState.value as? UiState.Success)?.data.orEmpty()
                val customPresets = saved.map {
                    CollectionProbePreset(it.path, it.label, it.resolvedCategory)
                }
                val combined = (customPresets + DefaultCollectionCatalog.commonPresets)
                    .distinctBy { normalizeFirestorePath(it.path) }

                val results = coroutineScope {
                    combined.map { preset ->
                        async { targetRepo.probeCollection(preset) }
                    }.awaitAll()
                }.sortedWith(
                    compareBy<CollectionProbeResult>(
                        {
                            when (it.status) {
                                ProbeStatus.POPULATED -> 0
                                ProbeStatus.EMPTY -> 1
                                ProbeStatus.DENIED -> 2
                                ProbeStatus.ERROR -> 3
                            }
                        },
                        { -it.sampledCount },
                        { it.preset.label.lowercase() }
                    )
                )
                _probeResults.value = results

                // Auto-select populated user collection if "users" is empty
                val usersPopulated = results.firstOrNull {
                    it.preset.path in DefaultCollectionCatalog.userCollectionCandidates &&
                        it.status == ProbeStatus.POPULATED
                }
                if (usersPopulated != null && _userCollectionPath.value == "users") {
                    val directUsers = results.firstOrNull { it.preset.path == "users" }
                    if (directUsers?.status != ProbeStatus.POPULATED) {
                        _userCollectionPath.value = usersPopulated.preset.path
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isProbing.value = false
            }
        }
    }

    fun pinCollection(path: String, label: String, category: CollectionCategory) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = workspaceRepo.addCollectionBookmark(currentUserId, path, label, category)
                _feedbackMessage.value = result.fold(
                    onSuccess = { "'$path' বুকমার্ক করা হয়েছে" },
                    onFailure = { it.localizedMessage ?: "বুকমার্ক করা যায়নি" }
                )
                if (result.isSuccess) selectCollection(path)
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = workspaceRepo.deleteCollectionBookmark(currentUserId, id)
                _feedbackMessage.value = result.fold(
                    onSuccess = { "বুকমার্ক মুছে ফেলা হয়েছে" },
                    onFailure = { it.localizedMessage ?: "মুছে ফেলা যায়নি" }
                )
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun createTargetDocument(
        collectionPath: String,
        customDocumentId: String?,
        fields: Map<String, Any?>,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = targetRepo.createDocument(collectionPath, customDocumentId, fields)
                result.onSuccess { createdId ->
                    workspaceRepo.recordAdminLog(
                        userId = currentUserId,
                        action = LogAction.CREATE,
                        collectionPath = collectionPath,
                        documentId = createdId,
                        summary = "${fields.size}টি ফিল্ডসহ ডকুমেন্ট তৈরি"
                    )
                    _feedbackMessage.value = "'$collectionPath/$createdId' তৈরি হয়েছে"
                    onCreated()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "তৈরি করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun upsertTargetField(
        documentPath: String,
        fieldName: String,
        value: Any?,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = targetRepo.upsertField(documentPath, fieldName, value)
                result.onSuccess {
                    val segments = normalizeFirestorePath(documentPath).split('/')
                    val colPath = segments.dropLast(1).joinToString("/")
                    val docId = segments.lastOrNull() ?: "doc"
                    workspaceRepo.recordAdminLog(
                        userId = currentUserId,
                        action = LogAction.UPDATE,
                        collectionPath = colPath,
                        documentId = docId,
                        summary = "'$fieldName' ফিল্ড আপডেট করা হয়েছে"
                    )
                    _feedbackMessage.value = "'$fieldName' সেভ হয়েছে"
                    onSaved()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "আপডেট করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteTargetField(documentPath: String, fieldName: String) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = targetRepo.deleteField(documentPath, fieldName)
                result.onSuccess {
                    val segments = normalizeFirestorePath(documentPath).split('/')
                    val colPath = segments.dropLast(1).joinToString("/")
                    val docId = segments.lastOrNull() ?: "doc"
                    workspaceRepo.recordAdminLog(
                        userId = currentUserId,
                        action = LogAction.UPDATE,
                        collectionPath = colPath,
                        documentId = docId,
                        summary = "'$fieldName' ফিল্ড মুছে ফেলা হয়েছে"
                    )
                    _feedbackMessage.value = "'$fieldName' মুছে ফেলা হয়েছে"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "ফিল্ড মুছে ফেলা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteTargetDocument(documentPath: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = targetRepo.deleteDocument(documentPath)
                result.onSuccess {
                    val segments = normalizeFirestorePath(documentPath).split('/')
                    val colPath = segments.dropLast(1).joinToString("/")
                    val docId = segments.lastOrNull() ?: "doc"
                    workspaceRepo.recordAdminLog(
                        userId = currentUserId,
                        action = LogAction.DELETE,
                        collectionPath = colPath,
                        documentId = docId,
                        summary = "$docId ডকুমেন্ট ডিলিট করা হয়েছে"
                    )
                    if (_selectedDocumentPath.value == normalizeFirestorePath(documentPath)) {
                        _selectedDocumentPath.value = null
                    }
                    _feedbackMessage.value = "'$docId' ডিলিট হয়েছে"
                    onDeleted()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "ডিলিট করা যায়নি"
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun deleteLogEntry(logId: String) {
        viewModelScope.launch {
            workspaceRepo.deleteAdminLog(currentUserId, logId)
        }
    }
}
