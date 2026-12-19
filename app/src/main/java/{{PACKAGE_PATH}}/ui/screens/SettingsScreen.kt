package {{PACKAGE_NAME}}.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.BuildConfig
import {{PACKAGE_NAME}}.ui.components.AppIconBadge
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.updater.AppUpdateManager
import {{PACKAGE_NAME}}.updater.AppUpdateStage
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.CrashHandler
import {{PACKAGE_NAME}}.utils.ThemeManager
import {{PACKAGE_NAME}}.utils.copyToClipboard
import {{PACKAGE_NAME}}.utils.openExternalUriSafely
import {{PACKAGE_NAME}}.utils.openUrlSafely
import {{PACKAGE_NAME}}.utils.shareText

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

    val tagline = AppFeatureConfig.BRAND_TAGLINE
    val socialUrl = AppFeatureConfig.SOCIAL_URL
    val contactEmail = AppFeatureConfig.CONTACT_EMAIL
    val privacyUrl = AppFeatureConfig.PRIVACY_URL
    val developerName = AppFeatureConfig.DEVELOPER_NAME

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bespoke white-label "About {{APP_NAME}}" brand & legal card
        ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconBadge(size = 52.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "About {{APP_NAME}}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!tagline.isNullOrBlank()) {
                            Text(
                                text = tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Developed by $developerName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (socialUrl != null || contactEmail != null || privacyUrl != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (socialUrl != null) {
                            OutlinedButton(
                                onClick = { context.openUrlSafely(socialUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(18.dp)
                                )
                                Text(text = "Website / Social")
                            }
                        }
                        if (contactEmail != null) {
                            OutlinedButton(
                                onClick = { context.openExternalUriSafely("mailto:$contactEmail") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(18.dp)
                                )
                                Text(text = "Contact Support")
                            }
                        }
                        if (privacyUrl != null) {
                            OutlinedButton(
                                onClick = { context.openUrlSafely(privacyUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PrivacyTip,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(18.dp)
                                )
                                Text(text = "Privacy Policy")
                            }
                        }
                    }
                }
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
                val shareBody = when {
                    socialUrl != null -> "Check out {{APP_NAME}} v${BuildConfig.VERSION_NAME}: $socialUrl"
                    repoSlug.contains('/') -> "Check out {{APP_NAME}} v${BuildConfig.VERSION_NAME}: https://github.com/$repoSlug/releases/latest"
                    else -> "Check out {{APP_NAME}} v${BuildConfig.VERSION_NAME}!"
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
