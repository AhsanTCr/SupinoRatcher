package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.LocalStore
import {{PACKAGE_NAME}}.utils.QrEncoder
import {{PACKAGE_NAME}}.utils.openExternalUriSafely
import {{PACKAGE_NAME}}.utils.saveBitmapToPictures
import {{PACKAGE_NAME}}.utils.shareFileViaProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val KEY_QR_HISTORY = "qr_tools_history"

data class QrHistoryEntry(
    val id: String,
    val type: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Mode 10: QR_SCANNER
 * Pure-Kotlin scannable QR Code Generator rendered directly on Compose Canvas,
 * supporting Text, URL, Phone, and Wi-Fi payloads, PNG export, FileProvider share,
 * history persistence, and external scanner launcher.
 */
@Composable
fun QrToolsMode(
    showHistoryOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf(loadQrHistory(context)) }

    var inputType by remember { mutableStateOf("Text") }
    var primaryInput by remember { mutableStateOf("https://example.com") }
    var wifiPassword by remember { mutableStateOf("") }
    var payload by remember { mutableStateOf("https://example.com") }

    val qrMatrix = remember(payload) {
        if (payload.isNotBlank()) QrEncoder.encode(payload) else null
    }

    fun updateHistory(list: List<QrHistoryEntry>) {
        history = list.take(50)
        saveQrHistory(context, history)
    }

    if (showHistoryOnly) {
        if (history.isEmpty()) {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "No QR history yet",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(history, key = { it.id }) { entry ->
                    ThemedSurfaceCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.type,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val matrix = QrEncoder.encode(entry.content) ?: return@launch
                                        val bmp = QrEncoder.renderBitmap(matrix)
                                        shareQrBitmap(context, bmp)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share QR")
                            }
                            IconButton(
                                onClick = { updateHistory(history.filterNot { it.id == entry.id }) }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Payload type selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Text", "URL", "Phone", "Wi-Fi").forEach { type ->
                FilterChip(
                    selected = inputType == type,
                    onClick = {
                        inputType = type
                        primaryInput = when (type) {
                            "URL" -> "https://"
                            "Phone" -> "+1234567890"
                            "Wi-Fi" -> ""
                            else -> ""
                        }
                        wifiPassword = ""
                    },
                    label = { Text(text = type) }
                )
            }
        }

        OutlinedTextField(
            value = primaryInput,
            onValueChange = { primaryInput = it },
            label = {
                Text(
                    text = when (inputType) {
                        "URL" -> "Website URL"
                        "Phone" -> "Phone Number"
                        "Wi-Fi" -> "Wi-Fi Network Name (SSID)"
                        else -> "Text Content"
                    }
                )
            },
            singleLine = inputType != "Text",
            modifier = Modifier.fillMaxWidth()
        )

        if (inputType == "Wi-Fi") {
            OutlinedTextField(
                value = wifiPassword,
                onValueChange = { wifiPassword = it },
                label = { Text(text = "Wi-Fi Password") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val trimmed = primaryInput.trim()
                    if (trimmed.isEmpty()) {
                        Toast.makeText(context, "Enter content to generate QR.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val formatted = when (inputType) {
                        "URL" -> if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
                        "Phone" -> "tel:$trimmed"
                        "Wi-Fi" -> "WIFI:T:WPA;S:$trimmed;P:$wifiPassword;;"
                        else -> trimmed
                    }
                    if (QrEncoder.encode(formatted) == null) {
                        Toast.makeText(context, "Content too long for QR (max ~270 chars).", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    payload = formatted
                    updateHistory(
                        listOf(
                            QrHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                type = inputType,
                                content = formatted
                            )
                        ) + history
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(text = "Generate QR")
            }

            OutlinedButton(
                onClick = {
                    val launched = context.openExternalUriSafely("zxing://scan/") ||
                        context.openExternalUriSafely("https://zxing.appspot.com/scan")
                    if (!launched) {
                        Toast.makeText(context, "No external QR scanner installed.", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(text = "Scan")
            }
        }

        // Pure-Kotlin QR Matrix rendered on Compose Canvas
        ThemedSurfaceCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (qrMatrix != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .aspectRatio(1f)
                            .background(Color.White, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val count = qrMatrix.size
                            val cellSize = size.width / count.toFloat()
                            for (row in 0 until count) {
                                for (col in 0 until count) {
                                    if (qrMatrix[row][col]) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(col * cellSize, row * cellSize),
                                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = payload,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val bmp = QrEncoder.renderBitmap(qrMatrix)
                                    val saved = saveBitmapToPictures(context, bmp, "qr_code")
                                    Toast.makeText(
                                        context,
                                        if (saved) "QR saved to Pictures!" else "Could not save QR PNG.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp)
                            )
                            Text(text = "Save PNG")
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val bmp = QrEncoder.renderBitmap(qrMatrix)
                                    shareQrBitmap(context, bmp)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp)
                            )
                            Text(text = "Share QR")
                        }
                    }
                } else {
                    Text(
                        text = "Enter text above and tap Generate QR.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private suspend fun shareQrBitmap(context: Context, bitmap: Bitmap) {
    val file = withContext(Dispatchers.IO) {
        runCatching {
            val out = File(context.cacheDir, "shared_qr_${System.currentTimeMillis()}.png")
            FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            out
        }.getOrNull()
    }
    if (file != null) {
        context.shareFileViaProvider(file, "image/png", "Share QR Code")
    }
}

private fun loadQrHistory(context: Context): List<QrHistoryEntry> {
    val array = LocalStore.getJsonArray(context, KEY_QR_HISTORY)
    val result = mutableListOf<QrHistoryEntry>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val content = o.optString("content").trim()
        if (content.isEmpty()) continue
        result.add(
            QrHistoryEntry(
                id = o.optString("id").ifBlank { "qr_$i" },
                type = o.optString("type").ifBlank { "Text" },
                content = content,
                timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        )
    }
    return result
}

private fun saveQrHistory(context: Context, entries: List<QrHistoryEntry>) {
    val array = JSONArray()
    entries.forEach { e ->
        array.put(
            JSONObject().apply {
                put("id", e.id)
                put("type", e.type)
                put("content", e.content)
                put("timestamp", e.timestamp)
            }
        )
    }
    LocalStore.putJsonArray(context, KEY_QR_HISTORY, array)
}
