package {{PACKAGE_NAME}}.ui.modes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.RemoteDataHelper
import {{PACKAGE_NAME}}.utils.loadStringSet
import {{PACKAGE_NAME}}.utils.openUrlSafely
import {{PACKAGE_NAME}}.utils.saveStringSet
import {{PACKAGE_NAME}}.utils.shareText

private const val KEY_NEWS_BOOKMARKS = "news_blog_bookmarks"

data class ArticleItem(
    val id: String,
    val title: String,
    val summary: String,
    val content: String,
    val category: String,
    val date: String,
    val imageUrl: String = "",
    val link: String = ""
)

/**
 * Mode 13: NEWS_BLOG
 * Magazine-style News & Articles reader supporting both JSON and RSS/XML feeds
 * from {{APP_DATA_URL}}, category tabs, article reader modal with font-size slider,
 * and persistent Bookmarks tab.
 */
@Composable
fun NewsBlogMode(
    dataUrl: String = "",
    showBookmarksOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var articles by remember { mutableStateOf(starterArticles()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var bookmarkedIds by remember { mutableStateOf(loadStringSet(context, KEY_NEWS_BOOKMARKS)) }
    var activeArticle by remember { mutableStateOf<ArticleItem?>(null) }
    var readerFontSize by remember { mutableFloatStateOf(16f) }

    LaunchedEffect(dataUrl) {
        if (RemoteDataHelper.sanitizeRemoteDataUrl(dataUrl) == null) return@LaunchedEffect
        isLoading = true
        val remote = fetchRemoteArticles(dataUrl)
        if (remote.isNotEmpty()) {
            articles = remote
        }
        isLoading = false
    }

    val categories = remember(articles) {
        listOf("All") + articles.map { it.category }.distinct().sorted()
    }

    val visibleArticles = remember(articles, selectedCategory, bookmarkedIds, showBookmarksOnly) {
        articles.filter { item ->
            val matchesBookmark = !showBookmarksOnly || item.id in bookmarkedIds
            val matchesCat = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            matchesBookmark && matchesCat
        }
    }

    fun toggleBookmark(id: String) {
        val updated = if (id in bookmarkedIds) bookmarkedIds - id else bookmarkedIds + id
        bookmarkedIds = updated
        saveStringSet(context, KEY_NEWS_BOOKMARKS, updated)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!showBookmarksOnly) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(text = cat) }
                    )
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (visibleArticles.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = if (showBookmarksOnly) "No bookmarked articles yet" else "No articles found",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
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
                items(visibleArticles, key = { it.id }) { article ->
                    val isBookmarked = article.id in bookmarkedIds
                    ThemedSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeArticle = article }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (article.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = article.imageUrl,
                                    contentDescription = article.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                            text = article.category,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(onClick = { toggleBookmark(article.id) }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = article.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (article.date.isNotBlank()) {
                                    Text(
                                        text = article.date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val openArticle = activeArticle
    if (openArticle != null) {
        val isBookmarked = openArticle.id in bookmarkedIds
        Dialog(
            onDismissRequest = { activeArticle = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeArticle = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                        Text(
                            text = openArticle.category,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row {
                            IconButton(onClick = { toggleBookmark(openArticle.id) }) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark"
                                )
                            }
                            IconButton(onClick = {
                                val text = if (openArticle.link.isNotBlank()) {
                                    "${openArticle.title}\n${openArticle.link}"
                                } else {
                                    "${openArticle.title}\n\n${openArticle.summary}"
                                }
                                context.shareText(text = text, title = "Share Article")
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share")
                            }
                        }
                    }

                    // Font size slider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "A−", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = readerFontSize,
                            onValueChange = { readerFontSize = it },
                            valueRange = 13f..24f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = "A+", style = MaterialTheme.typography.titleMedium)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (openArticle.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = openArticle.imageUrl,
                                contentDescription = openArticle.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(AppFeatureConfig.cardShape)
                            )
                        }
                        Text(
                            text = openArticle.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (openArticle.date.isNotBlank()) {
                            Text(
                                text = openArticle.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = openArticle.content.ifBlank { openArticle.summary },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = readerFontSize.sp,
                                lineHeight = (readerFontSize * 1.5f).sp
                            )
                        )
                        if (openArticle.link.startsWith("http", ignoreCase = true)) {
                            Button(
                                onClick = { context.openUrlSafely(openArticle.link) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(18.dp)
                                )
                                Text(text = "Read Full Article Online")
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchRemoteArticles(url: String): List<ArticleItem> {
    val body = RemoteDataHelper.fetchText(url)?.trim() ?: return emptyList()
    // Support both standard RSS/XML feeds and JSON feeds
    if (body.startsWith("<")) {
        return RemoteDataHelper.parseRssItems(body).map { rss ->
            ArticleItem(
                id = rss.id,
                title = rss.title,
                summary = rss.summary,
                content = rss.summary,
                category = rss.category,
                date = rss.pubDate,
                imageUrl = rss.imageUrl,
                link = rss.link
            )
        }
    }
    val array = RemoteDataHelper.extractJsonArray(body, "articles", "news", "items", "data") ?: return emptyList()
    val result = mutableListOf<ArticleItem>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val title = o.optString("title").trim()
        if (title.isEmpty()) continue
        val summary = o.optString("summary").ifBlank { o.optString("description") }.trim()
        val content = o.optString("content").ifBlank { summary }.trim()
        result.add(
            ArticleItem(
                id = o.optString("id").ifBlank { "art_$i" },
                title = title,
                summary = summary,
                content = content,
                category = o.optString("category").trim().ifBlank { "News" },
                date = o.optString("date").ifBlank { o.optString("pubDate") }.trim(),
                imageUrl = o.optString("imageUrl").ifBlank { o.optString("image") }.trim(),
                link = o.optString("link").ifBlank { o.optString("url") }.trim()
            )
        )
    }
    return result
}

private fun starterArticles(): List<ArticleItem> = listOf(
    ArticleItem(
        id = "n1",
        title = "How Modern Mobile Apps Stay Fast Offline",
        summary = "Caching feeds, local storage, and lightweight native views keep apps responsive anywhere.",
        content = "Fast mobile experiences start by assuming the network can disappear at any second. By pairing compact local storage with graceful background refreshes, apps feel instantaneous on both flagship phones and budget devices.\n\nUsers appreciate readable typography, clean spacing, and zero blocking spinners when catching up on daily reading.",
        category = "Tech",
        date = "Today",
        imageUrl = "https://picsum.photos/id/180/900/500"
    ),
    ArticleItem(
        id = "n2",
        title = "Simple Morning Habits That Boost Daily Focus",
        summary = "Three practical steps to reclaim calm attention before checking notifications.",
        content = "Starting your day with ten quiet minutes, a glass of water, and one clear priority helps reduce digital overwhelm. Rather than reacting to every alert immediately, batching messages lets you complete deep work before noon.",
        category = "Lifestyle",
        date = "Yesterday",
        imageUrl = "https://picsum.photos/id/1062/900/500"
    ),
    ArticleItem(
        id = "n3",
        title = "Clean Renewable Energy Milestones Around the World",
        summary = "Solar and wind installations continue reaching record efficiency and lower costs.",
        content = "Communities worldwide are adopting decentralized solar microgrids paired with improved battery storage. Lower manufacturing costs and smarter distribution networks make clean power more accessible than ever before.",
        category = "World",
        date = "2 days ago",
        imageUrl = "https://picsum.photos/id/1018/900/500"
    )
)
