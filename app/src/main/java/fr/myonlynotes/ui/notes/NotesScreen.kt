package fr.myonlynotes.ui.notes

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.myonlynotes.R
import fr.myonlynotes.ui.MainViewModel
import fr.myonlynotes.ui.components.EmptyState
import fr.myonlynotes.ui.components.NoteCard
import fr.myonlynotes.util.NoteExporter
import fr.myonlynotes.util.readBytesFromUri
import fr.myonlynotes.util.writeBytesToUri
import fr.myonlynotes.util.writeTextToUri
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    viewModel: MainViewModel,
    onOpenNote: (Long) -> Unit,
    onNewNote: (String) -> Unit,
    onOpenCategories: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val uncategorizedCount by viewModel.uncategorizedCount.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    var showSearch by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    val markdownLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    val allNotes = viewModel.loadAllNotes()
                    writeTextToUri(context, uri, NoteExporter.toMarkdown(allNotes))
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) R.string.export_success else R.string.export_error,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    val allNotes = viewModel.loadAllNotes()
                    writeTextToUri(context, uri, NoteExporter.toJson(allNotes))
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) R.string.export_success else R.string.export_error,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val zipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    val allNotes = viewModel.loadAllNotes()
                    writeBytesToUri(context, uri, NoteExporter.toZip(allNotes))
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) R.string.export_success else R.string.export_error,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = runCatching {
                    val bytes = readBytesFromUri(context, uri)
                    val notes = when {
                        bytes.isZipArchive() -> NoteExporter.fromZip(bytes)
                        bytes.isJsonDocument() -> NoteExporter.fromJson(bytes.decodeToString())
                        else -> NoteExporter.fromMarkdown(bytes.decodeToString())
                    }
                    if (notes.isEmpty()) {
                        throw java.io.IOException("Aucune note dans la sauvegarde")
                    }
                    viewModel.importNotes(notes)
                }.isSuccess
                Toast.makeText(
                    context,
                    if (success) context.getString(R.string.import_success) else context.getString(R.string.import_error),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    LaunchedEffect(showSearch) {
        if (showSearch) {
            searchFocusRequester.requestFocus()
        }
    }

    fun closeSearch() {
        showSearch = false
        viewModel.setSearchQuery("")
        focusManager.clearFocus()
    }

    BackHandler(enabled = showSearch) {
        closeSearch()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notes_title)) },
                actions = {
                    IconButton(
                        onClick = {
                            if (showSearch) closeSearch() else showSearch = true
                        },
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(
                                if (showSearch) R.string.close_search else R.string.search_notes,
                            ),
                        )
                    }
                    IconButton(onClick = onOpenCategories) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(R.string.manage_categories),
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.more_actions),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_markdown)) },
                                onClick = {
                                    menuExpanded = false
                                    markdownLauncher.launch(
                                        "${NoteExporter.suggestedBaseName()}.md",
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_json)) },
                                onClick = {
                                    menuExpanded = false
                                    jsonLauncher.launch(
                                        "${NoteExporter.suggestedBaseName()}.json",
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_zip)) },
                                onClick = {
                                    menuExpanded = false
                                    zipLauncher.launch(
                                        "${NoteExporter.suggestedBaseName()}.zip",
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.import_backup)) },
                                onClick = {
                                    menuExpanded = false
                                    importLauncher.launch(
                                        arrayOf("text/markdown", "application/json", "application/zip"),
                                    )
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNewNote(selectedCategory ?: "") },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_note)) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (showSearch) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .focusRequester(searchFocusRequester),
                    placeholder = { Text(stringResource(R.string.search_notes_hint)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.close_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text(stringResource(R.string.all_categories)) },
                        leadingIcon = if (selectedCategory == null) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }

                items(categories, key = { it.name }) { category ->
                    val selected = selectedCategory == category.name
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCategory(category.name) },
                        label = { Text("${category.name} (${category.count})") },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }

                if (uncategorizedCount > 0 || selectedCategory == "") {
                    item {
                        FilterChip(
                            selected = selectedCategory == "",
                            onClick = { viewModel.selectCategory("") },
                            label = {
                                Text(
                                    if (uncategorizedCount > 0) {
                                        "${stringResource(R.string.uncategorized)} ($uncategorizedCount)"
                                    } else {
                                        stringResource(R.string.uncategorized)
                                    },
                                )
                            },
                            leadingIcon = if (selectedCategory == "") {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            val isFiltered = query.isNotBlank() || selectedCategory != null

            if (notes.isEmpty()) {
                EmptyState(
                    icon = if (isFiltered) Icons.Default.Search else Icons.Default.Edit,
                    title = stringResource(
                        if (isFiltered) R.string.empty_filter_title else R.string.empty_title,
                    ),
                    message = stringResource(
                        if (isFiltered) R.string.empty_filter_body else R.string.empty_body,
                    ),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = { onOpenNote(note.id) },
                        )
                    }
                }
            }
        }
    }
}

private fun ByteArray.isZipArchive(): Boolean =
    size >= 2 && this[0] == 0x50.toByte() && this[1] == 0x4B.toByte()

private fun ByteArray.isJsonDocument(): Boolean =
    decodeToString().trim().startsWith("{")
