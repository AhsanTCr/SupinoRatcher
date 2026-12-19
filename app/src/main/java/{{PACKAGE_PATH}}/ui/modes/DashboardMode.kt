package {{PACKAGE_NAME}}.ui.modes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import {{PACKAGE_NAME}}.ui.screens.DashboardScreen
import {{PACKAGE_NAME}}.ui.screens.ScreenType
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.LocalStore
import {{PACKAGE_NAME}}.utils.NoteItem

/**
 * Mode 20: DASHBOARD
 * Clean Material 3 Business/Portfolio Dashboard with Hero card, 2x2 quick-action cards,
 * interactive Notes/Checklist manager, and CustomFeatureSlot().
 */
@Composable
fun DashboardMode(
    onQuickAction: (ScreenType) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (LocalStore.getNotes(context).isEmpty()) {
            val seedArray = AppFeatureConfig.parseInitialJsonArray("notes", "items", "data")
            if (seedArray != null && seedArray.length() > 0) {
                val seeded = mutableListOf<NoteItem>()
                for (i in 0 until seedArray.length()) {
                    val o = seedArray.optJSONObject(i) ?: continue
                    val text = o.optString("text")
                        .ifBlank { o.optString("title") }
                        .trim()
                    if (text.isEmpty()) continue
                    seeded.add(
                        NoteItem(
                            id = o.optString("id").ifBlank { "seed_note_$i" },
                            text = text,
                            done = o.optBoolean("done", false)
                        )
                    )
                }
                if (seeded.isNotEmpty()) {
                    LocalStore.saveNotes(context, notes = seeded)
                }
            }
        }
    }

    DashboardScreen(
        title = "{{APP_NAME}}",
        subtitle = AppFeatureConfig.BRAND_TAGLINE ?: "Your dashboard and local notes are ready.",
        onQuickAction = onQuickAction,
        modifier = modifier
    )
}
