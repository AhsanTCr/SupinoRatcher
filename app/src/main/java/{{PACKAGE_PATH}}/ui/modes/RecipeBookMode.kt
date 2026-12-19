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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.formatDurationMs
import {{PACKAGE_NAME}}.utils.loadStringSet
import {{PACKAGE_NAME}}.utils.saveStringSet
import kotlinx.coroutines.delay

private const val KEY_RECIPE_CHECKS = "recipe_checked_ingredients"

data class RecipeItem(
    val id: String,
    val title: String,
    val category: String,
    val prepMinutes: Int,
    val calories: Int,
    val imageUrl: String,
    val ingredients: List<String>,
    val steps: List<String>
)

/**
 * Mode 16: RECIPE_BOOK
 * Cooking & Health Guide with category filters, prep-time/calorie badges,
 * persistent ingredients checklist, and built-in cooking countdown timer.
 */
@Composable
fun RecipeBookMode(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recipes = remember { starterRecipes() }
    var selectedCategory by remember { mutableStateOf("All") }
    var checkedIngredients by remember { mutableStateOf(loadStringSet(context, KEY_RECIPE_CHECKS)) }
    var activeRecipe by remember { mutableStateOf<RecipeItem?>(null) }

    val categories = remember(recipes) {
        listOf("All") + recipes.map { it.category }.distinct().sorted()
    }

    val visibleRecipes = remember(recipes, selectedCategory) {
        if (selectedCategory == "All") recipes
        else recipes.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    fun toggleIngredient(recipeId: String, ingredient: String) {
        val key = "$recipeId::$ingredient"
        val updated = if (key in checkedIngredients) checkedIngredients - key else checkedIngredients + key
        checkedIngredients = updated
        saveStringSet(context, KEY_RECIPE_CHECKS, updated)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(visibleRecipes, key = { it.id }) { recipe ->
                ThemedSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeRecipe = recipe }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = recipe.imageUrl,
                            contentDescription = recipe.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(155.dp)
                        )
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = recipe.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                BadgeChip(icon = Icons.Rounded.Schedule, text = "${recipe.prepMinutes} min")
                                BadgeChip(icon = Icons.Rounded.LocalFireDepartment, text = "${recipe.calories} kcal")
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = recipe.category,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val openRecipe = activeRecipe
    if (openRecipe != null) {
        var timerSeconds by remember(openRecipe.id) { mutableIntStateOf(openRecipe.prepMinutes * 60) }
        var timerRunning by remember(openRecipe.id) { mutableStateOf(false) }

        LaunchedEffect(timerRunning, openRecipe.id) {
            while (timerRunning && timerSeconds > 0) {
                delay(1000L)
                timerSeconds -= 1
                if (timerSeconds == 0) timerRunning = false
            }
        }

        Dialog(
            onDismissRequest = { activeRecipe = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeRecipe = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                        Text(
                            text = openRecipe.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Built-in Cooking Countdown Timer
                        ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = "Cooking Timer", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = formatDurationMs(timerSeconds * 1000L),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        timerRunning = false
                                        timerSeconds = openRecipe.prepMinutes * 60
                                    }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                                    }
                                    Button(onClick = { timerRunning = !timerRunning }) {
                                        Icon(
                                            imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(18.dp)
                                        )
                                        Text(text = if (timerRunning) "Pause" else "Start")
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Ingredients Checklist",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        openRecipe.ingredients.forEach { ing ->
                            val isChecked = "${openRecipe.id}::$ing" in checkedIngredients
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleIngredient(openRecipe.id, ing) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { toggleIngredient(openRecipe.id, ing) }
                                )
                                Text(
                                    text = ing,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                            }
                        }

                        Text(
                            text = "Preparation Steps",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        openRecipe.steps.forEachIndexed { idx, step ->
                            ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${idx + 1}. $step",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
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
private fun BadgeChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun starterRecipes(): List<RecipeItem> = listOf(
    RecipeItem(
        id = "r1",
        title = "Garlic Herb Grilled Chicken",
        category = "Dinner",
        prepMinutes = 25,
        calories = 420,
        imageUrl = "https://picsum.photos/id/1080/800/500",
        ingredients = listOf("2 Chicken breasts", "2 tbsp olive oil", "3 garlic cloves, minced", "1 tsp paprika", "Salt & black pepper"),
        steps = listOf(
            "Pat chicken dry and brush evenly with olive oil, garlic, paprika, salt, and pepper.",
            "Preheat grill pan over medium-high heat for 3 minutes.",
            "Cook chicken 6–7 minutes per side until golden and cooked through.",
            "Rest for 5 minutes before slicing and serving."
        )
    ),
    RecipeItem(
        id = "r2",
        title = "Fresh Berry Oat Bowl",
        category = "Breakfast",
        prepMinutes = 10,
        calories = 310,
        imageUrl = "https://picsum.photos/id/429/800/500",
        ingredients = listOf("1/2 cup rolled oats", "1 cup milk or water", "1/2 cup mixed berries", "1 tbsp honey", "Handful of almonds"),
        steps = listOf(
            "Simmer oats in milk over medium heat for 5–6 minutes until creamy.",
            "Transfer to a bowl and top with fresh berries and toasted almonds.",
            "Drizzle honey on top and enjoy warm."
        )
    ),
    RecipeItem(
        id = "r3",
        title = "Mediterranean Chickpea Salad",
        category = "Healthy",
        prepMinutes = 12,
        calories = 280,
        imageUrl = "https://picsum.photos/id/292/800/500",
        ingredients = listOf("1 cup cooked chickpeas", "1 cucumber, diced", "10 cherry tomatoes", "2 tbsp lemon juice", "Fresh parsley"),
        steps = listOf(
            "Combine rinsed chickpeas, diced cucumber, halved tomatoes, and chopped parsley.",
            "Whisk lemon juice, olive oil, salt, and pepper together.",
            "Toss dressing over salad and chill for 5 minutes before serving."
        )
    )
)
