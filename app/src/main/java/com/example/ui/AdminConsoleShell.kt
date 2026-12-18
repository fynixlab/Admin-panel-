package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AdminViewModel
import com.example.data.AdminWorkspaceRepository
import com.example.data.TargetDatabaseRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestore

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    USERS("ইউজার", Icons.Filled.Group, Icons.Outlined.Group, "nav_users"),
    NOTICE_ADS("নোটিশ ও অ্যাড", Icons.Filled.Campaign, Icons.Outlined.Campaign, "nav_notice_ads"),
    SETTINGS("সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleShell(
    currentUserId: String,
    adminEmail: String,
    onSignOut: () -> Unit
) {
    val viewModel: AdminViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val workspaceDbId = app.getString(R.string.firestore_database_id)
                val targetDbId = app.getString(R.string.user_app_firestore_database_id)
                val workspaceDb = FirebaseFirestore.getInstance(workspaceDbId)
                val targetDb = FirebaseFirestore.getInstance(targetDbId)
                AdminViewModel(
                    workspaceRepo = AdminWorkspaceRepository(workspaceDb),
                    targetRepo = TargetDatabaseRepository(targetDb),
                    currentUserId = currentUserId,
                    adminEmail = adminEmail
                )
            }
        }
    )

    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val userCollectionPath by viewModel.userCollectionPath.collectAsStateWithLifecycle()
    val noticeConfigState by viewModel.noticeConfigState.collectAsStateWithLifecycle()
    val adConfigState by viewModel.adConfigState.collectAsStateWithLifecycle()
    val updateConfigState by viewModel.updateConfigState.collectAsStateWithLifecycle()

    val savedCollectionsState by viewModel.savedCollectionsState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val selectedCollectionPath by viewModel.selectedCollectionPath.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val selectedDocumentPath by viewModel.selectedDocumentPath.collectAsStateWithLifecycle()
    val inspectedDocumentState by viewModel.inspectedDocumentState.collectAsStateWithLifecycle()
    val probeResults by viewModel.probeResults.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AdminTab.USERS) }
    var showRawExplorer by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (selectedDocumentPath != null) {
        val docPath = selectedDocumentPath!!
        DocumentInspectorScreen(
            documentPath = docPath,
            documentState = inspectedDocumentState,
            isMutating = isMutating,
            onBack = { viewModel.closeDocument() },
            onOpenSubcollection = { subPath ->
                viewModel.selectCollection(subPath)
                showRawExplorer = true
            },
            onUpsertField = { path, key, value ->
                viewModel.upsertTargetField(path, key, value)
            },
            onDeleteField = { path, key ->
                viewModel.deleteTargetField(path, key)
            },
            onDeleteDocument = { path ->
                viewModel.deleteTargetDocument(path)
            }
        )
        return
    }

    val savedBookmarks = (savedCollectionsState as? UiState.Success)?.data.orEmpty()

    if (showRawExplorer) {
        ExplorerTab(
            selectedCollectionPath = selectedCollectionPath,
            documentsState = documentsState,
            savedCollections = savedBookmarks,
            isMutating = isMutating,
            onBack = { showRawExplorer = false },
            onSelectCollection = { viewModel.selectCollection(it) },
            onRefresh = { viewModel.refreshCurrentCollection() },
            onOpenDocument = { docPath -> viewModel.openDocument(docPath) },
            onCreateDocument = { colPath, customId, fields ->
                viewModel.createTargetDocument(colPath, customId, fields)
            },
            onDeleteDocument = { docPath ->
                viewModel.deleteTargetDocument(docPath)
            },
            onPinCollection = { path, label, category ->
                viewModel.pinCollection(path, label, category)
            }
        )
        return
    }

    if (currentTab != AdminTab.USERS) {
        BackHandler { currentTab = AdminTab.USERS }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                AdminTab.USERS -> "অ্যাডমিন প্যানেল"
                                AdminTab.NOTICE_ADS -> "নোটিশ ও ৫সে. অ্যাড"
                                AdminTab.SETTINGS -> "ডেটাবেজ ও সেটিংস"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (currentTab) {
                        AdminTab.USERS -> UsersDashboardTab(
                            usersState = usersState,
                            noticeConfigState = noticeConfigState,
                            adConfigState = adConfigState,
                            updateConfigState = updateConfigState,
                            userCollectionPath = userCollectionPath,
                            isMutating = isMutating,
                            onRefresh = { viewModel.refreshUsers() },
                            onOpenNoticeAndAds = { currentTab = AdminTab.NOTICE_ADS },
                            onToggleUserBlocked = { user -> viewModel.toggleUserBlocked(user) },
                            onAddSimpleUser = { name, phone, email, pin ->
                                viewModel.addSimpleUser(name, phone, email, pin)
                            },
                            onInspectRawDocument = { docPath -> viewModel.openDocument(docPath) }
                        )

                        AdminTab.NOTICE_ADS -> NoticeAndAdsTab(
                            noticeConfigState = noticeConfigState,
                            adConfigState = adConfigState,
                            updateConfigState = updateConfigState,
                            isMutating = isMutating,
                            onSaveAd = { enabled, duration, title, msg, img, url, btn ->
                                viewModel.saveAd(enabled, duration, title, msg, img, url, btn)
                            },
                            onSaveNotice = { enabled, title, msg, type ->
                                viewModel.saveNotice(enabled, title, msg, type)
                            },
                            onSaveUpdate = { enabled, force, version, msg, url ->
                                viewModel.saveUpdate(enabled, force, version, msg, url)
                            }
                        )

                        AdminTab.SETTINGS -> DatabaseAndSettingsTab(
                            adminEmail = adminEmail,
                            userCollectionPath = userCollectionPath,
                            probeResults = probeResults,
                            isProbing = isProbing,
                            logsState = logsState,
                            onSetUserCollectionPath = { viewModel.setUserCollectionPath(it) },
                            onProbeCollections = { viewModel.probeCommonCollections() },
                            onOpenExplorerCollection = { path ->
                                viewModel.selectCollection(path)
                                showRawExplorer = true
                            },
                            onDeleteLog = { viewModel.deleteLogEntry(it) },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
