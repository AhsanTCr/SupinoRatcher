package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.LocalStore
import {{PACKAGE_NAME}}.utils.RemoteDataHelper
import {{PACKAGE_NAME}}.utils.shareToWhatsAppOrSheet
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val KEY_STORE_CART = "catalog_store_cart"
private const val KEY_CUSTOM_PRODUCTS = "user_custom_products"

data class ProductItem(
    val id: String,
    val name: String,
    val price: Double,
    val category: String,
    val imageUrl: String
)

/**
 * Mode 19: CATALOG_STORE
 * Driven by AppFeatureConfig: INITIAL_ITEMS_JSON seeding, GRID_COLUMNS,
 * CARD_CORNER_DP + UI_SKIN, SHOW_SEARCH_BAR, ALLOW_USER_ADD_ITEMS, and CURRENCY_SYMBOL.
 */
@Composable
fun CatalogStoreMode(
    dataUrl: String = "",
    whatsappNumber: String = "{{WHATSAPP_NUMBER}}",
    showCartOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialSeed = remember { parseInitialProducts() ?: starterProducts() }
    var userProducts by remember { mutableStateOf(loadUserProducts(context)) }
    var remoteProducts by remember { mutableStateOf<List<ProductItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf(loadCart(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(dataUrl) {
        if (RemoteDataHelper.sanitizeRemoteDataUrl(dataUrl) == null) return@LaunchedEffect
        isLoading = true
        val remote = fetchRemoteProducts(dataUrl)
        if (remote.isNotEmpty()) remoteProducts = remote
        isLoading = false
    }

    val products = remember(userProducts, remoteProducts, initialSeed) {
        userProducts + (if (remoteProducts.isNotEmpty()) remoteProducts else initialSeed)
    }

    fun setQuantity(productId: String, qty: Int) {
        val next = cart.toMutableMap()
        if (qty <= 0) next.remove(productId) else next[productId] = qty
        cart = next
        saveCart(context, next)
    }

    val cartItems = remember(products, cart) {
        products.mapNotNull { p ->
            val q = cart[p.id] ?: 0
            if (q > 0) p to q else null
        }
    }
    val cartTotal = remember(cartItems) { cartItems.sumOf { (p, q) -> p.price * q } }
    val totalQty = remember(cartItems) { cartItems.sumOf { it.second } }

    fun checkoutOnWhatsApp() {
        if (cartItems.isEmpty()) return
        val message = buildString {
            appendLine("Hello! I would like to place an order from {{APP_NAME}}:")
            appendLine()
            cartItems.forEach { (item, qty) ->
                appendLine("• ${item.name} × $qty = ${AppFeatureConfig.formatCurrency(item.price * qty)}")
            }
            appendLine()
            append("Total: ${AppFeatureConfig.formatCurrency(cartTotal)}")
        }
        val cleanPhone = if (whatsappNumber.contains("{{") || whatsappNumber.contains("}}")) "" else whatsappNumber
        context.shareToWhatsAppOrSheet(text = message, phoneDigits = cleanPhone)
    }

    if (showCartOnly) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cartItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Your cart is empty",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cartItems, key = { it.first.id }) { (product, qty) ->
                        ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = AppFeatureConfig.formatCurrency(product.price * qty),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { setQuantity(product.id, qty - 1) }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                                    }
                                    Text(text = "$qty", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = { setQuantity(product.id, qty + 1) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase")
                                    }
                                }
                            }
                        }
                    }
                }

                ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Total ($totalQty items)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = AppFeatureConfig.formatCurrency(cartTotal),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(onClick = { checkoutOnWhatsApp() }, modifier = Modifier.fillMaxWidth()) {
                            Text(text = "Order on WhatsApp")
                        }
                        TextButton(
                            onClick = {
                                cart = emptyMap()
                                saveCart(context, emptyMap())
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(text = "Clear Cart")
                        }
                    }
                }
            }
        }
        return
    }

    val filtered = remember(products, query) {
        val needle = if (AppFeatureConfig.SHOW_SEARCH_BAR) query.trim() else ""
        if (needle.isEmpty()) products
        else products.filter {
            it.name.contains(needle, ignoreCase = true) ||
                it.category.contains(needle, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add product")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (AppFeatureConfig.SHOW_SEARCH_BAR) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(text = "Search products...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            LazyVerticalGrid(
                columns = GridCells.Fixed(AppFeatureConfig.GRID_COLUMNS),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filtered, key = { it.id }) { product ->
                    val qty = cart[product.id] ?: 0
                    ThemedSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(125.dp)
                            )
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = AppFeatureConfig.formatCurrency(product.price),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (qty == 0) {
                                    Button(
                                        onClick = { setQuantity(product.id, 1) },
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) {
                                        Text(text = "Add")
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { setQuantity(product.id, qty - 1) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Remove")
                                        }
                                        Text(text = "$qty", style = MaterialTheme.typography.titleSmall)
                                        IconButton(onClick = { setQuantity(product.id, qty + 1) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Add")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (totalQty > 0) {
                Surface(
                    shape = AppFeatureConfig.cardShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "$totalQty item(s) in cart", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = AppFeatureConfig.formatCurrency(cartTotal),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Button(onClick = { checkoutOnWhatsApp() }) {
                            Text(text = "Order on WhatsApp")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var priceStr by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Shop") }
        var imageUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(text = "Add Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(text = "Product Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text(text = "Price (${AppFeatureConfig.CURRENCY_SYMBOL})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(text = "Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text(text = "Image URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(text = "Cancel") }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceStr.trim().toDoubleOrNull() ?: 0.0
                    if (name.isBlank() || price <= 0.0) return@Button
                    val product = ProductItem(
                        id = "user_prod_${UUID.randomUUID()}",
                        name = name.trim(),
                        price = price,
                        category = category.trim().ifBlank { "Shop" },
                        imageUrl = imageUrl.trim().ifBlank { "https://picsum.photos/id/30/600/450" }
                    )
                    val updated = listOf(product) + userProducts
                    userProducts = updated
                    saveUserProducts(context, updated)
                    showAddDialog = false
                }) {
                    Text(text = "Save")
                }
            }
        )
    }
}

private fun parseInitialProducts(): List<ProductItem>? {
    val array = AppFeatureConfig.parseInitialJsonArray("products", "catalog", "items", "data") ?: return null
    return parseProductJsonArray(array, "seed_p").takeIf { it.isNotEmpty() }
}

private suspend fun fetchRemoteProducts(url: String): List<ProductItem> {
    val body = RemoteDataHelper.fetchText(url) ?: return emptyList()
    val array = RemoteDataHelper.extractJsonArray(body, "products", "catalog", "items", "data") ?: return emptyList()
    return parseProductJsonArray(array, "remote_p")
}

private fun parseProductJsonArray(array: JSONArray, prefix: String): List<ProductItem> {
    val list = mutableListOf<ProductItem>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val name = o.optString("name").ifBlank { o.optString("title") }.trim()
        if (name.isEmpty()) continue
        list.add(
            ProductItem(
                id = o.optString("id").ifBlank { "${prefix}_$i" },
                name = name,
                price = o.optDouble("price", 0.0),
                category = o.optString("category").trim().ifBlank { "Shop" },
                imageUrl = o.optString("imageUrl").ifBlank { o.optString("image") }.trim()
                    .ifBlank { "https://picsum.photos/id/30/600/450" }
            )
        )
    }
    return list
}

private fun loadUserProducts(context: Context): List<ProductItem> =
    parseProductJsonArray(LocalStore.getJsonArray(context, KEY_CUSTOM_PRODUCTS), "user_p")

private fun saveUserProducts(context: Context, products: List<ProductItem>) {
    val array = JSONArray()
    products.forEach { p ->
        array.put(
            JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("price", p.price)
                put("category", p.category)
                put("imageUrl", p.imageUrl)
            }
        )
    }
    LocalStore.putJsonArray(context, KEY_CUSTOM_PRODUCTS, array)
}

private fun loadCart(context: Context): Map<String, Int> {
    val obj = LocalStore.getJsonObject(context, KEY_STORE_CART) ?: return emptyMap()
    val map = mutableMapOf<String, Int>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val q = obj.optInt(k, 0)
        if (q > 0) map[k] = q
    }
    return map
}

private fun saveCart(context: Context, cart: Map<String, Int>) {
    val obj = JSONObject()
    cart.forEach { (k, v) -> obj.put(k, v) }
    LocalStore.putJsonObject(context, KEY_STORE_CART, obj)
}

private fun starterProducts(): List<ProductItem> = listOf(
    ProductItem("p1", "Classic Sneakers", 4999.0, "Footwear", "https://picsum.photos/id/103/600/450"),
    ProductItem("p2", "Leather Backpack", 6450.0, "Bags", "https://picsum.photos/id/1060/600/450"),
    ProductItem("p3", "Minimal Watch", 8900.0, "Accessories", "https://picsum.photos/id/175/600/450"),
    ProductItem("p4", "Ceramic Coffee Mug", 1499.0, "Home", "https://picsum.photos/id/30/600/450")
)
