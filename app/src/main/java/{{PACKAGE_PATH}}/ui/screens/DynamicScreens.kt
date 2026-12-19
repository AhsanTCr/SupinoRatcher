package {{PACKAGE_NAME}}.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.BuildConfig
import {{PACKAGE_NAME}}.updater.AppUpdateManager
import {{PACKAGE_NAME}}.updater.AppUpdateStage
import {{PACKAGE_NAME}}.utils.CrashHandler
import {{PACKAGE_NAME}}.utils.LocalStore
import {{PACKAGE_NAME}}.utils.NoteItem
import {{PACKAGE_NAME}}.utils.ThemeManager
import {{PACKAGE_NAME}}.utils.copyToClipboard
import {{PACKAGE_NAME}}.utils.rememberIsOnline
import {{PACKAGE_NAME}}.utils.shareText
import java.util.UUID

enum class ScreenType {
    DASHBOARD,
    WEBVIEW,
    NOTES_LIST,
    GALLERY_CARDS,
    SETTINGS
}

data class AppScreenConfig(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val type: ScreenType,
    val url: String = "",
    val subtitle: String = "",
    val storageKey: String = route
)

data class GalleryCardItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String = "",
    val copyText: String = title,
    val shareText: String = "$title\n$description"
)

/**
 * Extension point for generated apps to render custom widgets inside [DashboardScreen].
 */
@Composable
fun CustomFeatureSlot(modifier: Modifier = Modifier) {
    // Override or populate with custom feature UI in generated apps.
}

@Composable
fun DashboardScreen(
    title: String = "{{APP_NAME}}",
    subtitle: String = "Everything is ready to go.",
    onQuickAction: (ScreenType) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOnline by rememberIsOnline()
    val themeMode by ThemeManager.themeMode.collectAsState()
    val notesCount = remember(Unit) { LocalStore.getNotes(context).size }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = subtitle.ifBlank { "Welcome to {{APP_NAME}}." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        // 2x2 Quick-action stat grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatActionCard(
                icon = Icons.Rounded.CheckCircle,
                label = "Saved Notes",
                value = "$notesCount items",
                onClick = { onQuickAction(ScreenType.NOTES_LIST) },
                modifier = Modifier.weight(1f)
            )
            StatActionCard(
                icon = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                label = "Connection",
                value = if (isOnline) "Online" else "Offline",
                onClick = { onQuickAction(ScreenType.WEBVIEW) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatActionCard(
                icon = Icons.Rounded.Palette,
                label = "Appearance",
                value = ThemeManager.labelForMode(themeMode),
                onClick = { onQuickAction(ScreenType.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
            StatActionCard(
                icon = Icons.Rounded.Info,
                label = "Version",
                value = "v${BuildConfig.VERSION_NAME}",
                onClick = { onQuickAction(ScreenType.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }

        CustomFeatureSlot(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun StatActionCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotesListScreen(
    storageKey: String = "default_notes",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var notes by remember(storageKey) {
        mutableStateOf(LocalStore.getNotes(context, storageKey))
    }
    var draftText by remember { mutableStateOf("") }

    fun updateNotes(updated: List<NoteItem>) {
        notes = updated
        LocalStore.saveNotes(context, storageKey, updated)
    }

    fun addNote() {
        val clean = draftText.trim()
        if (clean.isEmpty()) return
        val newItem = NoteItem(
            id = UUID.randomUUID().toString(),
            text = clean
        )
        updateNotes(listOf(newItem) + notes)
        draftText = ""
    }

    val doneCount = notes.count { it.done }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = { Text(text = "Add a note or task...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addNote() }),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(
                onClick = { addNote() },
                enabled = draftText.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add item"
                )
            }
        }

        if (notes.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$doneCount of ${notes.size} completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (doneCount > 0) {
                    TextButton(
                        onClick = { updateNotes(notes.filterNot { it.done }) }
                    ) {
                        Text(text = "Clear Done")
                    }
                }
            }
        }

        if (notes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No notes yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Add items above to save them locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = note.done,
                                onCheckedChange = { checked ->
                                    updateNotes(
                                        notes.map {
                                            if (it.id == note.id) it.copy(done = checked) else it
                                        }
                                    )
                                }
                            )
                            Text(
                                text = note.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (note.done) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    }
                                ),
                                color = if (note.done) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    updateNotes(notes.filterNot { it.id == note.id })
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryCardsScreen(
    items: List<GalleryCardItem> = defaultGalleryItems(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(items, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            items
        } else {
            items.filter { item ->
                item.title.contains(needle, ignoreCase = true) ||
                    item.description.contains(needle, ignoreCase = true) ||
                    item.category.contains(needle, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(text = "Search cards...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No matching items",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { card ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (card.category.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = card.category,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = {
                                        context.copyToClipboard(
                                            label = card.title,
                                            text = card.copyText
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy"
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        context.shareText(
                                            text = card.shareText,
                                            title = card.title
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share"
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

private fun defaultGalleryItems(): List<GalleryCardItem> = listOf(
    GalleryCardItem(
        id = "welcome",
        title = "Welcome to {{APP_NAME}}",
        description = "Use this searchable feed to browse guides, snippets, links, or highlights.",
        category = "Featured"
    ),
    GalleryCardItem(
        id = "offline",
        title = "Offline Ready",
        description = "Notes and theme preferences persist locally with zero setup required.",
        category = "Core"
    ),
    GalleryCardItem(
        id = "updates",
        title = "Smart Updates",
        description = "Automatically checks GitHub Releases for newer builds when enabled.",
        category = "Releases"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    enableUpdater: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val updateState by AppUpdateManager.state.collectAsState()
    var lastCrashLog by remember { mutableStateOf(CrashHandler.getLastCrashLog(context)) }
    var showCrashDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Info card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "{{APP_NAME}}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Switcher
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            ThemeManager.ALL_MODES.forEachIndexed { index, mode ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ThemeManager.ALL_MODES.size
                    ),
                    selected = currentThemeMode == mode,
                    onClick = { ThemeManager.setThemeMode(context, mode) },
                    label = { Text(text = ThemeManager.labelForMode(mode)) }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Share App
        OutlinedButton(
            onClick = {
                val repoSlug = BuildConfig.GITHUB_REPO.trim()
                val shareBody = if (repoSlug.contains('/')) {
                    "Check out {{APP_NAME}} v${BuildConfig.VERSION_NAME}: https://github.com/$repoSlug/releases/latest"
                } else {
                    "Check out {{APP_NAME}} v${BuildConfig.VERSION_NAME}!"
                }
                context.shareText(text = shareBody, title = "Share {{APP_NAME}}")
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp)
            )
            Text(text = "Share App")
        }

        // Updates
        if (enableUpdater) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Updates",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { AppUpdateManager.checkForUpdates(context, force = true) },
                    enabled = updateState.stage != AppUpdateStage.CHECKING
                ) {
                    if (updateState.stage == AppUpdateStage.CHECKING) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp)
                        )
                    }
                    Text(
                        text = if (updateState.stage == AppUpdateStage.CHECKING) {
                            "Checking..."
                        } else {
                            "Check for Updates"
                        }
                    )
                }

                if (updateState.hasNewerRelease) {
                    TextButton(onClick = { AppUpdateManager.openUpdateDialog() }) {
                        Text(text = "View Update")
                    }
                }
            }

            if (updateState.showManualFeedback) {
                val feedbackText = updateState.errorMessage ?: updateState.statusMessage
                if (!feedbackText.isNullOrBlank()) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!updateState.errorMessage.isNullOrBlank()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Crash log viewer (only visible if a crash log exists)
        if (!lastCrashLog.isNullOrBlank()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TextButton(
                onClick = { showCrashDialog = true },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "View Last Crash Log",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }

    if (showCrashDialog && !lastCrashLog.isNullOrBlank()) {
        val logText = lastCrashLog.orEmpty()
        AlertDialog(
            onDismissRequest = { showCrashDialog = false },
            title = { Text(text = "Last Crash Log") },
            text = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    Text(
                        text = logText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        CrashHandler.clearLastCrashLog(context)
                        lastCrashLog = null
                        showCrashDialog = false
                    }
                ) {
                    Text(text = "Clear")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        context.copyToClipboard(
                            label = "Crash Log",
                            text = logText,
                            toastMessage = "Crash log copied"
                        )
                    }
                ) {
                    Text(text = "Copy")
                }
            }
        )
    }
}
