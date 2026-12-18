package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdConfig
import com.example.data.AppUserSummary
import com.example.data.NoticeConfig
import com.example.data.UiState
import com.example.data.UpdateConfig
import com.example.data.UserFilterTab

@Composable
fun UsersDashboardTab(
    usersState: UiState<List<AppUserSummary>>,
    noticeConfigState: UiState<NoticeConfig>,
    adConfigState: UiState<AdConfig>,
    updateConfigState: UiState<UpdateConfig>,
    userCollectionPath: String,
    isMutating: Boolean,
    onRefresh: () -> Unit,
    onOpenNoticeAndAds: () -> Unit,
    onToggleUserBlocked: (AppUserSummary) -> Unit,
    onAddSimpleUser: (name: String, phone: String, email: String, pin: String) -> Unit,
    onInspectRawDocument: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(UserFilterTab.ALL) }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var selectedUser by remember { mutableStateOf<AppUserSummary?>(null) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val totalCount = users.size
    val onlineCount = remember(users) { users.count { it.isOnline } }
    val blockedCount = remember(users) { users.count { it.isBlocked } }
    val newTodayCount = remember(users) { users.count { it.isNewToday } }
    val usedTodayCount = remember(users) { users.count { it.usedToday } }
    val deviceCount = remember(users) { users.count { it.hasDevice } }

    val filteredUsers = remember(users, searchQuery, selectedFilter) {
        val byFilter = when (selectedFilter) {
            UserFilterTab.ALL -> users
            UserFilterTab.ONLINE -> users.filter { it.isOnline }
            UserFilterTab.TODAY -> users.filter { it.usedToday }
            UserFilterTab.BLOCKED -> users.filter { it.isBlocked }
            UserFilterTab.NEW -> users.filter { it.isNewToday }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byFilter
        else byFilter.filter { u ->
            u.displayName.lowercase().contains(q) ||
                u.contactText.lowercase().contains(q) ||
                u.activityText.lowercase().contains(q) ||
                u.id.lowercase().contains(q)
        }
    }

    val noticeCfg = (noticeConfigState as? UiState.Success)?.data ?: NoticeConfig()
    val adCfg = (adConfigState as? UiState.Success)?.data ?: AdConfig()
    val updateCfg = (updateConfigState as? UiState.Success)?.data ?: UpdateConfig()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Total Users Card (inspired by screenshot 4)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF2563EB),
                                Color(0xFF7C3AED),
                                Color(0xFF059669)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "মোট ইউজার",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "$totalCount",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "/$userCollectionPath",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroStatTile(
                            count = "$onlineCount",
                            label = "অনলাইন",
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatTile(
                            count = "$blockedCount",
                            label = "ব্লকড",
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatTile(
                            count = "$newTodayCount",
                            label = "আজ নতুন",
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatTile(
                            count = "$deviceCount",
                            label = "ডিভাইস",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Status Cards: Notice, 5s Ad, Update
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStatusCard(
                    title = "নোটিশ",
                    statusText = if (noticeCfg.enabled) "চালু আছে" else "বন্ধ",
                    isActive = noticeCfg.enabled,
                    icon = Icons.Filled.NotificationsActive,
                    onClick = onOpenNoticeAndAds,
                    modifier = Modifier.weight(1f)
                )
                QuickStatusCard(
                    title = "${adCfg.durationSeconds}সে. অ্যাড",
                    statusText = if (adCfg.enabled) "চালু আছে" else "বন্ধ",
                    isActive = adCfg.enabled,
                    icon = Icons.Filled.Campaign,
                    onClick = onOpenNoticeAndAds,
                    modifier = Modifier.weight(1f)
                )
                QuickStatusCard(
                    title = "আপডেট",
                    statusText = if (updateCfg.enabled) "চালু আছে" else "বন্ধ",
                    isActive = updateCfg.enabled,
                    icon = Icons.Filled.SystemUpdate,
                    onClick = onOpenNoticeAndAds,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("নাম, ফোন বা ইমেইল দিয়ে খুঁজুন...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "মুছুন")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_search_input")
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserFilterTab.entries.forEach { tab ->
                    val count = when (tab) {
                        UserFilterTab.ALL -> totalCount
                        UserFilterTab.ONLINE -> onlineCount
                        UserFilterTab.TODAY -> usedTodayCount
                        UserFilterTab.BLOCKED -> blockedCount
                        UserFilterTab.NEW -> newTodayCount
                    }
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = {
                            Text(
                                text = if (tab == UserFilterTab.ALL) "${tab.label} ($count)"
                                else "${tab.label} ($count)"
                            )
                        }
                    )
                }
            }
        }

        // Action Buttons Row: + Add User & Refresh (Screenshot 4 layout)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAddUserDialog = true },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_user_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ইউজার যোগ করুন")
                }

                OutlinedButton(
                    onClick = onRefresh,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("refresh_users_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("রিফ্রেশ")
                }
            }
        }

        // Today Active Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            ) {
                Text(
                    text = "আজ $usedTodayCount জন ইউজার অ্যাপ ব্যবহার করেছে",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        // User List State
        when (usersState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ইউজার তথ্য আনতে সমস্যা: ${usersState.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredUsers.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (users.isEmpty()) "এখনো কোনো ইউজার নেই" else "এই ফিল্টারে কোনো ইউজার পাওয়া যায়নি",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ইউজার অ্যাপ থেকে কেউ ঢুকলে বা '+ ইউজার যোগ করুন' চাপা হলে এখানে দেখা যাবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredUsers, key = { it.path }) { user ->
                        UserSummaryCard(
                            user = user,
                            onClick = { selectedUser = user }
                        )
                    }
                }
            }
        }
    }

    if (showAddUserDialog) {
        AddUserDialog(
            isSaving = isMutating,
            onDismiss = { showAddUserDialog = false },
            onAdd = { name, phone, email, pin ->
                onAddSimpleUser(name, phone, email, pin)
                showAddUserDialog = false
            }
        )
    }

    selectedUser?.let { user ->
        val latest = users.firstOrNull { it.path == user.path } ?: user
        UserControlDialog(
            user = latest,
            isMutating = isMutating,
            onDismiss = { selectedUser = null },
            onToggleBlock = {
                onToggleUserBlocked(latest)
            },
            onInspectRaw = {
                selectedUser = null
                onInspectRawDocument(latest.path)
            }
        )
    }
}

@Composable
private fun HeroStatTile(
    count: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickStatusCard(
    title: String,
    statusText: String,
    isActive: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .border(
                1.dp,
                if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun UserSummaryCard(
    user: AppUserSummary,
    onClick: () -> Unit
) {
    val initial = user.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    val (badgeBg, badgeFg, badgeText) = when {
        user.isBlocked -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "ব্লকড"
        )
        user.isOnline -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "অনলাইন"
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "অফলাইন"
        )
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (user.isOnline) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (user.isOnline) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = user.contactText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.activityText} · শেষ দেখা: ${user.lastSeenLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.deviceSummary} · জয়েন: ${user.joinedLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = badgeBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AddUserDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAdd: (name: String, phone: String, email: String, pin: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ইউজার যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ইউজারের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("ইমেইল (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("পিন / কোড (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, phone, email, pin) },
                enabled = !isSaving && name.trim().isNotEmpty()
            ) {
                Text("যোগ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun UserControlDialog(
    user: AppUserSummary,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onToggleBlock: () -> Unit,
    onInspectRaw: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(user.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("যোগাযোগ: ${user.contactText}", style = MaterialTheme.typography.bodyMedium)
                Text("অবস্থা: ${if (user.isBlocked) "ব্লক করা" else if (user.isOnline) "অনলাইন" else "অফলাইন"}", style = MaterialTheme.typography.bodyMedium)
                Text("অ্যাক্টিভিটি: ${user.activityText}", style = MaterialTheme.typography.bodyMedium)
                Text("ডিভাইস: ${user.deviceSummary}", style = MaterialTheme.typography.bodySmall)
                Text("শেষ দেখা: ${user.lastSeenLabel} · জয়েন: ${user.joinedLabel}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Button(
                    onClick = onToggleBlock,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        contentColor = if (user.isBlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (user.isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (user.isBlocked) "ইউজার আনব্লক করুন" else "ইউজার ব্লক করুন")
                }
                OutlinedButton(
                    onClick = onInspectRaw,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("বিস্তারিত সব ফিল্ড দেখুন / এডিট")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}
