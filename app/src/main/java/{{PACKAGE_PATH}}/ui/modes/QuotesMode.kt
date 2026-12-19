package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.LocalStore
import {{PACKAGE_NAME}}.utils.RemoteDataHelper
import {{PACKAGE_NAME}}.utils.copyToClipboard
import {{PACKAGE_NAME}}.utils.loadStringSet
import {{PACKAGE_NAME}}.utils.saveStringSet
import {{PACKAGE_NAME}}.utils.shareToWhatsAppOrSheet
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val KEY_FAVORITE_QUOTES = "favorite_quote_ids"
private const val KEY_CUSTOM_QUOTES = "user_custom_quotes"

data class QuoteItem(
    val id: String,
    val text: String,
    val author: String = "",
    val category: String = "Motivational"
)

/**
 * Mode 2: QUOTES
 * Driven by AppFeatureConfig: INITIAL_ITEMS_JSON seeding, GRID_COLUMNS,
 * CARD_CORNER_DP + UI_SKIN (ThemedSurfaceCard), SHOW_SEARCH_BAR, and ALLOW_USER_ADD_ITEMS.
 */
@Composable
fun QuotesMode(
    dataUrl: String = "",
    showFavoritesOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialSeed = remember { parseInitialQuotes() ?: starterQuotes() }
    var userQuotes by remember { mutableStateOf(loadUserQuotes(context)) }
    var remoteQuotes by remember { mutableStateOf<List<QuoteItem>>(emptyList()) }
    var isLoadingRemote by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var favoriteIds by remember { mutableStateOf(loadStringSet(context, KEY_FAVORITE_QUOTES)) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(dataUrl) {
        if (RemoteDataHelper.sanitizeRemoteDataUrl(dataUrl) == null) return@LaunchedEffect
        isLoadingRemote = true
        val remote = fetchRemoteQuotes(dataUrl)
        if (remote.isNotEmpty()) {
            remoteQuotes = remote
        }
        isLoadingRemote = false
    }

    val quotes = remember(userQuotes, remoteQuotes, initialSeed) {
        userQuotes + (if (remoteQuotes.isNotEmpty()) remoteQuotes else initialSeed)
    }

    val categories = remember(quotes) {
        val preferred = listOf("Motivational", "Islamic", "Love", "Sad", "Funny")
        val extras = quotes.map { it.category }.distinct().filterNot { it in preferred }.sorted()
        val activePreferred = preferred.filter { cat -> quotes.any { it.category.equals(cat, ignoreCase = true) } }
        listOf("All") + activePreferred + extras
    }

    val visibleQuotes = remember(quotes, selectedCategory, searchQuery, favoriteIds, showFavoritesOnly) {
        val needle = if (AppFeatureConfig.SHOW_SEARCH_BAR) searchQuery.trim() else ""
        quotes.filter { item ->
            val matchesFav = !showFavoritesOnly || item.id in favoriteIds
            val matchesCat = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = needle.isEmpty() ||
                item.text.contains(needle, ignoreCase = true) ||
                item.author.contains(needle, ignoreCase = true) ||
                item.category.contains(needle, ignoreCase = true)
            matchesFav && matchesCat && matchesSearch
        }
    }

    fun toggleFavorite(id: String) {
        val updated = if (id in favoriteIds) favoriteIds - id else favoriteIds + id
        favoriteIds = updated
        saveStringSet(context, KEY_FAVORITE_QUOTES, updated)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (!showFavoritesOnly && AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add quote")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (AppFeatureConfig.SHOW_SEARCH_BAR) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(text = if (showFavoritesOnly) "Search favorites..." else "Search quotes & shayari...")
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!showFavoritesOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(text = category) }
                        )
                    }
                }
            }

            if (isLoadingRemote) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (visibleQuotes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (showFavoritesOnly) Icons.Rounded.FavoriteBorder else Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (showFavoritesOnly) "No favorite quotes yet" else "No matching quotes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(AppFeatureConfig.GRID_COLUMNS),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(visibleQuotes, key = { it.id }) { quote ->
                        val isFav = quote.id in favoriteIds
                        val sharePayload = if (quote.author.isNotBlank()) {
                            "\"${quote.text}\"\n— ${quote.author}"
                        } else {
                            quote.text
                        }
                        ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = quote.category,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { toggleFavorite(quote.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isFav) "Remove favorite" else "Add favorite",
                                            tint = if (isFav) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = quote.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (quote.author.isNotBlank()) {
                                    Text(
                                        text = "— ${quote.author}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                                ) {
                                    IconButton(
                                        onClick = { context.copyToClipboard(label = "Quote", text = sharePayload) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { context.shareToWhatsAppOrSheet(sharePayload) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var text by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Motivational") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(text = "Add Quote") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(text = "Quote / Shayari") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(text = "Author (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Motivational", "Islamic", "Love", "Sad", "Funny").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(text = cat) }
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(text = "Cancel") }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = text.trim()
                    if (clean.isEmpty()) return@Button
                    val item = QuoteItem(
                        id = "user_q_${UUID.randomUUID()}",
                        text = clean,
                        author = author.trim(),
                        category = category
                    )
                    val updated = listOf(item) + userQuotes
                    userQuotes = updated
                    saveUserQuotes(context, updated)
                    showAddDialog = false
                }) {
                    Text(text = "Save")
                }
            }
        )
    }
}

private fun parseInitialQuotes(): List<QuoteItem>? {
    val array = AppFeatureConfig.parseInitialJsonArray("quotes", "items", "data") ?: return null
    val parsed = parseQuoteJsonArray(array, "seed_q")
    return parsed.takeIf { it.isNotEmpty() }
}

private suspend fun fetchRemoteQuotes(url: String): List<QuoteItem> {
    val body = RemoteDataHelper.fetchText(url) ?: return emptyList()
    val array = RemoteDataHelper.extractJsonArray(body, "quotes", "items", "data") ?: return emptyList()
    return parseQuoteJsonArray(array, "remote_q")
}

private fun parseQuoteJsonArray(array: JSONArray, prefix: String): List<QuoteItem> {
    val result = mutableListOf<QuoteItem>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val text = o.optString("text").trim()
        if (text.isEmpty()) continue
        result.add(
            QuoteItem(
                id = o.optString("id").ifBlank { "${prefix}_$i" },
                text = text,
                author = o.optString("author").trim(),
                category = o.optString("category").trim().ifBlank { "Motivational" }
            )
        )
    }
    return result
}

private fun loadUserQuotes(context: Context): List<QuoteItem> =
    parseQuoteJsonArray(LocalStore.getJsonArray(context, KEY_CUSTOM_QUOTES), "user_q")

private fun saveUserQuotes(context: Context, quotes: List<QuoteItem>) {
    val array = JSONArray()
    quotes.forEach { q ->
        array.put(
            JSONObject().apply {
                put("id", q.id)
                put("text", q.text)
                put("author", q.author)
                put("category", q.category)
            }
        )
    }
    LocalStore.putJsonArray(context, KEY_CUSTOM_QUOTES, array)
}

private fun starterQuotes(): List<QuoteItem> = listOf(
    QuoteItem("q1", "Small steps repeated every day turn into unstoppable momentum.", "Daily Mindset", "Motivational"),
    QuoteItem("q2", "Discipline is choosing between what you want now and what you want most.", "Classic", "Motivational"),
    QuoteItem("q3", "Verily, with every hardship comes ease. (Quran 94:6)", "Surah Ash-Sharh", "Islamic"),
    QuoteItem("q4", "Speak good or remain silent, for kindness leaves a lasting mark.", "Wisdom", "Islamic"),
    QuoteItem("q5", "True love is quiet patience, gentle honesty, and standing together in storms.", "Heart Notes", "Love"),
    QuoteItem("q6", "Tumhara naam jab bhi dil mein aata hai, chehre par muskurahat aa jaati hai.", "Shayari", "Love"),
    QuoteItem("q7", "Some nights teach us more about strength than a hundred easy mornings.", "Reflection", "Sad"),
    QuoteItem("q8", "Waqt guzar jaata hai, bas yaadein dil ke kisi kone mein reh jaati hain.", "Shayari", "Sad"),
    QuoteItem("q9", "I put my phone on airplane mode, yet my thoughts still haven't landed.", "Light Humor", "Funny"),
    QuoteItem("q10", "My wallet is like an onion—opening it makes me cry.", "Everyday Joke", "Funny")
)
