package fr.myonlynotes.ui.editor

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.myonlynotes.R
import fr.myonlynotes.ui.MainViewModel
import fr.myonlynotes.ui.components.EmptyState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: Long,
    initialCategory: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var originalTitle by rememberSaveable { mutableStateOf("") }
    var originalBody by rememberSaveable { mutableStateOf("") }
    var originalCategory by rememberSaveable { mutableStateOf(initialCategory) }
    var initialized by rememberSaveable { mutableStateOf(noteId == 0L) }
    var missing by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId != 0L && !initialized) {
            val existing = viewModel.loadNote(noteId)
            if (existing == null) {
                missing = true
            } else {
                title = existing.title
                body = existing.body
                category = existing.category
                originalTitle = existing.title
                originalBody = existing.body
                originalCategory = existing.category
            }
            initialized = true
        }
    }

    val dirty = initialized && !missing && (
        title != originalTitle ||
            body != originalBody ||
            category != originalCategory
        )

    fun requestBack() {
        if (saving) return
        if (dirty) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    fun save() {
        if (saving) return
        if (title.isBlank() && body.isBlank()) {
            Toast.makeText(context, R.string.empty_note_error, Toast.LENGTH_LONG).show()
            return
        }

        saving = true
        scope.launch {
            val success = runCatching {
                viewModel.saveNote(
                    noteId = noteId,
                    title = title,
                    body = body,
                    category = category,
                )
            }.isSuccess

            if (success) {
                Toast.makeText(context, R.string.note_saved, Toast.LENGTH_SHORT).show()
                onBack()
            } else {
                saving = false
                Toast.makeText(context, R.string.save_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = dirty || saving) {
        if (!saving) {
            showDiscardDialog = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { requestBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                title = {
                    Text(
                        stringResource(
                            if (noteId == 0L) {
                                R.string.editor_new_title
                            } else {
                                R.string.editor_edit_title
                            },
                        ),
                    )
                },
                actions = {
                    IconButton(
                        onClick = { save() },
                        enabled = initialized && !missing && !saving,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.save_note),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            !initialized -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            missing -> {
                Column(modifier = Modifier.padding(innerPadding)) {
                    EmptyState(
                        icon = Icons.Default.Edit,
                        title = stringResource(R.string.note_not_found),
                        message = stringResource(R.string.note_not_found_message),
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .padding(horizontal = 16.dp),
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.title_label)) },
                        placeholder = { Text(stringResource(R.string.title_hint)) },
                        singleLine = true,
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.category_label)) },
                        placeholder = { Text(stringResource(R.string.category_hint)) },
                        singleLine = true,
                    )

                    if (categories.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(categories, key = { it.name }) { item ->
                                FilterChip(
                                    selected = category.trim() == item.name,
                                    onClick = { category = item.name },
                                    label = { Text(item.name) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = { Text(stringResource(R.string.body_label)) },
                        placeholder = { Text(stringResource(R.string.body_hint)) },
                        minLines = 6,
                    )

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.discard_changes_title)) },
            text = { Text(stringResource(R.string.discard_changes_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.keep_editing))
                }
            },
        )
    }
}
