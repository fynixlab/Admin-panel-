package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FieldValueType
import com.example.data.TargetDocument
import com.example.data.UiState
import com.example.data.describeFieldType
import com.example.data.formatPreviewValue
import com.google.firebase.Timestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentInspectorScreen(
    documentPath: String,
    documentState: UiState<TargetDocument?>,
    isMutating: Boolean,
    onBack: () -> Unit,
    onOpenSubcollection: (String) -> Unit,
    onUpsertField: (documentPath: String, fieldName: String, value: Any?) -> Unit,
    onDeleteField: (documentPath: String, fieldName: String) -> Unit,
    onDeleteDocument: (documentPath: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var subcollectionInput by remember { mutableStateOf("") }
    var editingField by remember { mutableStateOf<Triple<String, FieldValueType, Any?>?>(null) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var showDeleteDocDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = documentPath.substringAfterLast('/'),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "/$documentPath",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inspector_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "পিছনে যান"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDeleteDocDialog = true },
                        modifier = Modifier.testTag("inspector_delete_doc_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "ডকুমেন্ট ডিলিট করুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddFieldDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_field_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "নতুন ফিল্ড যোগ করুন"
                )
            }
        }
    ) { innerPadding ->
        when (documentState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = documentState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val doc = documentState.data
                if (doc == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ডকুমেন্টটি আর পাওয়া যাচ্ছে না।",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val entries = remember(doc.fields) { doc.fields.entries.toList() }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = subcollectionInput,
                                        onValueChange = { subcollectionInput = it },
                                        label = { Text("সাব-কালেকশন খুলুন") },
                                        placeholder = { Text("যেমন: items, notes") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val sub = subcollectionInput.trim().trim('/')
                                            if (sub.isNotEmpty()) {
                                                onOpenSubcollection("$documentPath/$sub")
                                            }
                                        },
                                        enabled = subcollectionInput.trim().isNotEmpty(),
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("খুলুন")
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "ফিল্ডসমূহ (${entries.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        items(entries, key = { it.key }) { (key, value) ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        MaterialTheme.shapes.medium
                                    )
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
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = describeFieldType(value),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatPreviewValue(value),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Row {
                                        IconButton(
                                            onClick = {
                                                val inferredType = inferFieldType(value)
                                                editingField = Triple(key, inferredType, value)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "$key এডিট করুন",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteField(documentPath, key) },
                                            enabled = !isMutating
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "$key মুছুন",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingField?.let { (fieldKey, fieldType, existingValue) ->
        FieldEditorDialog(
            title = "'$fieldKey' পরিবর্তন করুন",
            initialKey = fieldKey,
            keyEditable = false,
            initialType = fieldType,
            initialValue = existingValue,
            isSaving = isMutating,
            onDismiss = { editingField = null },
            onSave = { key, value ->
                onUpsertField(documentPath, key, value)
                editingField = null
            }
        )
    }

    if (showAddFieldDialog) {
        FieldEditorDialog(
            title = "নতুন ফিল্ড যোগ করুন",
            initialKey = "",
            keyEditable = true,
            initialType = FieldValueType.STRING,
            initialValue = "",
            isSaving = isMutating,
            onDismiss = { showAddFieldDialog = false },
            onSave = { key, value ->
                onUpsertField(documentPath, key, value)
                showAddFieldDialog = false
            }
        )
    }

    if (showDeleteDocDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDocDialog = false },
            title = { Text("ডকুমেন্ট ডিলিট করবেন?") },
            text = { Text("'/$documentPath' স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDocument(documentPath)
                        showDeleteDocDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("ডিলিট")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDocDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

private fun inferFieldType(value: Any?): FieldValueType = when (value) {
    null -> FieldValueType.NULL
    is Boolean -> FieldValueType.BOOLEAN
    is Long, is Int -> FieldValueType.INTEGER
    is Double, is Float -> FieldValueType.DOUBLE
    is Timestamp -> FieldValueType.TIMESTAMP
    is List<*> -> FieldValueType.STRING_LIST
    else -> FieldValueType.STRING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldEditorDialog(
    title: String,
    initialKey: String,
    keyEditable: Boolean,
    initialType: FieldValueType,
    initialValue: Any?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (key: String, value: Any?) -> Unit
) {
    var key by remember { mutableStateOf(initialKey) }
    var selectedType by remember { mutableStateOf(initialType) }
    var textValue by remember {
        mutableStateOf(
            when (initialValue) {
                is List<*> -> initialValue.joinToString(", ") { it?.toString() ?: "" }
                is Timestamp, is Boolean, null -> ""
                else -> initialValue.toString()
            }
        )
    }
    var boolValue by remember { mutableStateOf((initialValue as? Boolean) ?: false) }
    var menuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    enabled = keyEditable,
                    label = { Text("ফিল্ডের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = !menuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("মানের ধরন") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        FieldValueType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    selectedType = type
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }

                when (selectedType) {
                    FieldValueType.BOOLEAN -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (boolValue) "হ্যাঁ (true)" else "না (false)")
                            Switch(checked = boolValue, onCheckedChange = { boolValue = it })
                        }
                    }

                    FieldValueType.TIMESTAMP -> {
                        Text(
                            text = "বর্তমান সার্ভার সময় সেভ হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FieldValueType.NULL -> {
                        Text(
                            text = "খালি মান (null) সেভ হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it },
                            label = {
                                Text(
                                    if (selectedType == FieldValueType.STRING_LIST) "কমা দিয়ে আলাদা করে লিখুন"
                                    else "মান লিখুন"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val converted = convertDraftFieldValue(selectedType, textValue, boolValue)
                    onSave(key.trim(), converted)
                },
                enabled = !isSaving && key.trim().isNotEmpty()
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
