package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminCollection
import com.example.data.CollectionCategory
import com.example.data.FieldValueType
import com.example.data.TargetDocument
import com.example.data.UiState
import com.example.data.formatTimestamp
import com.google.firebase.firestore.FieldValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerTab(
    selectedCollectionPath: String,
    documentsState: UiState<List<TargetDocument>>,
    savedCollections: List<AdminCollection>,
    isMutating: Boolean,
    onBack: (() -> Unit)? = null,
    onSelectCollection: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onCreateDocument: (collectionPath: String, customId: String?, fields: Map<String, Any?>) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onPinCollection: (String, String, CollectionCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var pathInput by remember(selectedCollectionPath) { mutableStateOf(selectedCollectionPath) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var documentToDelete by remember { mutableStateOf<TargetDocument?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("ডেটাবেজ ব্রাউজার") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "পিছনে যান"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_document_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "নতুন ডকুমেন্ট তৈরি করুন"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = pathInput,
                    onValueChange = { pathInput = it },
                    label = { Text("কালেকশন পাথ") },
                    placeholder = { Text("users, notices, ads") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("collection_path_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = { onSelectCollection(pathInput) },
                            modifier = Modifier.testTag("load_collection_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "খুলুন"
                            )
                        }
                    }
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "রিফ্রেশ করুন"
                    )
                }
                IconButton(onClick = { showPinDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "বুকমার্ক করুন",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            val quickPaths = remember(savedCollections) {
                val base = listOf("users", "notices", "ads", "app_config", "duas", "hadiths")
                (savedCollections.map { it.path } + base).distinct()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPaths.forEach { path ->
                    FilterChip(
                        selected = path == selectedCollectionPath,
                        onClick = { onSelectCollection(path) },
                        label = { Text(path, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("আইডি বা তথ্য দিয়ে খুঁজুন...") },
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
                modifier = Modifier.fillMaxWidth()
            )

            when (documentsState) {
                UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "/$selectedCollectionPath লোড হচ্ছে...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "/$selectedCollectionPath পড়া যায়নি",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = documentsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val docs = documentsState.data
                    val filtered = remember(docs, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) docs
                        else docs.filter { doc ->
                            doc.id.lowercase().contains(q) ||
                                doc.summaryTitle.lowercase().contains(q) ||
                                doc.summarySubtitle.lowercase().contains(q) ||
                                doc.fields.entries.any { (k, v) ->
                                    k.lowercase().contains(q) || (v?.toString()?.lowercase()?.contains(q) == true)
                                }
                        }
                    }

                    Text(
                        text = "/$selectedCollectionPath-এ ${filtered.size}টি ডকুমেন্ট",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (docs.isEmpty()) "এই কালেকশনে কোনো তথ্য নেই" else "কিছু পাওয়া যায়নি",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "নতুন ডকুমেন্ট যোগ করতে + বাটনে ট্যাপ করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.path }) { doc ->
                                DocumentCard(
                                    doc = doc,
                                    onClick = { onOpenDocument(doc.path) },
                                    onDelete = { documentToDelete = doc }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateDocumentDialog(
            collectionPath = selectedCollectionPath,
            isSaving = isMutating,
            onDismiss = { showCreateDialog = false },
            onCreate = { customId, fields ->
                onCreateDocument(selectedCollectionPath, customId, fields)
                showCreateDialog = false
            }
        )
    }

    if (showPinDialog) {
        PinCollectionDialog(
            initialPath = selectedCollectionPath,
            onDismiss = { showPinDialog = false },
            onConfirm = { path, label, category ->
                onPinCollection(path, label, category)
                showPinDialog = false
            }
        )
    }

    documentToDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { documentToDelete = null },
            title = { Text("ডকুমেন্ট ডিলিট করবেন?") },
            text = { Text("'${doc.path}' স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDocument(doc.path)
                        documentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { documentToDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun DocumentCard(
    doc: TargetDocument,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("doc_card_${doc.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = doc.id,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${doc.fields.size}টি ফিল্ড",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = doc.summaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = doc.summarySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val ts = doc.updatedAt ?: doc.createdAt
                if (ts != null) {
                    Text(
                        text = formatTimestamp(ts),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "ডিলিট করুন",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private data class DraftField(
    val key: String,
    val type: FieldValueType,
    val rawValue: String,
    val boolValue: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateDocumentDialog(
    collectionPath: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (customId: String?, fields: Map<String, Any?>) -> Unit
) {
    var customId by remember { mutableStateOf("") }
    val draftFields = remember {
        mutableStateListOf(
            DraftField("title", FieldValueType.STRING, ""),
            DraftField("active", FieldValueType.BOOLEAN, "", true),
            DraftField("createdAt", FieldValueType.TIMESTAMP, "")
        )
    }

    var newFieldKey by remember { mutableStateOf("") }
    var newFieldType by remember { mutableStateOf(FieldValueType.STRING) }
    var newFieldValue by remember { mutableStateOf("") }
    var newFieldBool by remember { mutableStateOf(true) }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("নতুন ডকুমেন্ট")
                Text(
                    text = "/$collectionPath",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customId,
                    onValueChange = { customId = it },
                    label = { Text("ডকুমেন্ট আইডি (ঐচ্ছিক)") },
                    placeholder = { Text("ফাঁকা রাখলে নিজে থেকেই আইডি হবে") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "ফিল্ডসমূহ (${draftFields.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                draftFields.forEachIndexed { index, field ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${field.key} (${field.type.label})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { draftFields.removeAt(index) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "বাদ দিন",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            when (field.type) {
                                FieldValueType.BOOLEAN -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (field.boolValue) "হ্যাঁ (true)" else "না (false)")
                                        Switch(
                                            checked = field.boolValue,
                                            onCheckedChange = {
                                                draftFields[index] = field.copy(boolValue = it)
                                            }
                                        )
                                    }
                                }
                                FieldValueType.TIMESTAMP -> {
                                    Text(
                                        text = "সার্ভারের বর্তমান সময় সেভ হবে",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FieldValueType.NULL -> {
                                    Text(
                                        text = "null",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = field.rawValue,
                                        onValueChange = {
                                            draftFields[index] = field.copy(rawValue = it)
                                        },
                                        placeholder = { Text("মান লিখুন") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "নতুন ফিল্ড যোগ করুন", style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = newFieldKey,
                            onValueChange = { newFieldKey = it },
                            label = { Text("ফিল্ডের নাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ExposedDropdownMenuBox(
                            expanded = typeMenuExpanded,
                            onExpandedChange = { typeMenuExpanded = !typeMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = newFieldType.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("ধরন") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = typeMenuExpanded,
                                onDismissRequest = { typeMenuExpanded = false }
                            ) {
                                FieldValueType.entries.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t.label) },
                                        onClick = {
                                            newFieldType = t
                                            typeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        if (newFieldType == FieldValueType.BOOLEAN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (newFieldBool) "হ্যাঁ (true)" else "না (false)")
                                Switch(checked = newFieldBool, onCheckedChange = { newFieldBool = it })
                            }
                        } else if (newFieldType != FieldValueType.TIMESTAMP && newFieldType != FieldValueType.NULL) {
                            OutlinedTextField(
                                value = newFieldValue,
                                onValueChange = { newFieldValue = it },
                                label = { Text("মান") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AssistChip(
                            onClick = {
                                val k = newFieldKey.trim()
                                if (k.isNotEmpty()) {
                                    draftFields.add(DraftField(k, newFieldType, newFieldValue, newFieldBool))
                                    newFieldKey = ""
                                    newFieldValue = ""
                                }
                            },
                            label = { Text("ফিল্ড যুক্ত করুন") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val payload = linkedMapOf<String, Any?>()
                    draftFields.forEach { f ->
                        val k = f.key.trim()
                        if (k.isNotEmpty()) {
                            payload[k] = convertDraftFieldValue(f.type, f.rawValue, f.boolValue)
                        }
                    }
                    onCreate(customId.trim().ifBlank { null }, payload)
                },
                enabled = !isSaving && draftFields.isNotEmpty()
            ) {
                Text("তৈরি করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinCollectionDialog(
    initialPath: String = "",
    onDismiss: () -> Unit,
    onConfirm: (path: String, label: String, category: CollectionCategory) -> Unit
) {
    var path by remember { mutableStateOf(initialPath) }
    var label by remember {
        mutableStateOf(initialPath.split('/').lastOrNull()?.replaceFirstChar { it.uppercase() } ?: "")
    }
    var category by remember { mutableStateOf(CollectionCategory.CONTENT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("কালেকশন বুকমার্ক করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = { Text("কালেকশন পাথ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CollectionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPath = path.trim()
                    val cleanLabel = label.trim().ifBlank { cleanPath }
                    onConfirm(cleanPath, cleanLabel, category)
                },
                enabled = path.trim().isNotEmpty()
            ) {
                Text("সেভ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

fun convertDraftFieldValue(type: FieldValueType, raw: String, boolVal: Boolean): Any? = when (type) {
    FieldValueType.STRING -> raw
    FieldValueType.INTEGER -> raw.trim().toLongOrNull() ?: 0L
    FieldValueType.DOUBLE -> raw.trim().toDoubleOrNull() ?: 0.0
    FieldValueType.BOOLEAN -> boolVal
    FieldValueType.TIMESTAMP -> FieldValue.serverTimestamp()
    FieldValueType.STRING_LIST -> raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    FieldValueType.NULL -> null
}
