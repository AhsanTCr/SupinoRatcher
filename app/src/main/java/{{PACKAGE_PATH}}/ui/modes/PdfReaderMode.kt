package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Mode 5: PDF_READER
 * Native android.graphics.pdf.PdfRenderer viewer with a built-in sample guide PDF,
 * OpenDocument picker, pinch/button zoom, page counter, and Night-Mode inversion.
 */
@Composable
fun PdfReaderMode(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var docTitle by remember { mutableStateOf("Quick Guide.pdf") }
    var activeFileDescriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var nightMode by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            docTitle = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Document.pdf" } ?: "Document.pdf"
        }
    }

    // Open either the picked PDF or the built-in generated sample guide PDF
    LaunchedEffect(selectedUri) {
        isLoading = true
        errorText = null
        renderedBitmap = null
        pdfRenderer?.close()
        pdfRenderer = null
        activeFileDescriptor?.close()
        activeFileDescriptor = null

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = if (selectedUri != null) {
                    context.contentResolver.openFileDescriptor(selectedUri!!, "r")
                        ?: error("Could not open selected PDF.")
                } else {
                    val sample = ensureSampleGuidePdf(context)
                    ParcelFileDescriptor.open(sample, ParcelFileDescriptor.MODE_READ_ONLY)
                }
                val renderer = PdfRenderer(pfd)
                pfd to renderer
            }
        }

        result.onSuccess { (pfd, renderer) ->
            activeFileDescriptor = pfd
            pdfRenderer = renderer
            pageCount = renderer.pageCount
            currentPageIndex = 0
            scale = 1f
            offsetX = 0f
            offsetY = 0f
        }.onFailure { err ->
            errorText = err.message ?: "Unable to read PDF file."
            pageCount = 0
        }
        isLoading = false
    }

    // Render active page to bitmap whenever page index or renderer changes
    LaunchedEffect(pdfRenderer, currentPageIndex) {
        val renderer = pdfRenderer ?: return@LaunchedEffect
        if (currentPageIndex !in 0 until renderer.pageCount) return@LaunchedEffect
        isLoading = true
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                renderer.openPage(currentPageIndex).use { page ->
                    val renderScale = 2
                    val bitmap = Bitmap.createBitmap(
                        (page.width * renderScale).coerceAtMost(2000),
                        (page.height * renderScale).coerceAtMost(2800),
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }.getOrNull()
        }
        renderedBitmap = bmp
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { pdfRenderer?.close() }
            runCatching { activeFileDescriptor?.close() }
        }
    }

    val invertColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header toolbar
        ThemedSurfaceCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = docTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pageCount > 0) "Page ${currentPageIndex + 1} / $pageCount" else "No pages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { nightMode = !nightMode }) {
                    Icon(
                        imageVector = if (nightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle night mode"
                    )
                }
                Button(
                    onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp)
                    )
                    Text(text = "Open")
                }
            }
        }

        // PDF viewport with pinch zoom & pan
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = AppFeatureConfig.cardShape,
            color = if (nightMode) Color(0xFF121212) else MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(renderedBitmap) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> CircularProgressIndicator()
                    errorText != null -> Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                    renderedBitmap != null -> Image(
                        bitmap = renderedBitmap!!.asImageBitmap(),
                        contentDescription = "PDF page ${currentPageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (nightMode) invertColorFilter else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                }
            }
        }

        // Bottom controls: Prev / Zoom / Next
        ThemedSurfaceCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (currentPageIndex > 0) currentPageIndex -= 1 },
                    enabled = currentPageIndex > 0
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        scale = (scale - 0.5f).coerceAtLeast(1f)
                        if (scale == 1f) {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                    }
                    Text(
                        text = "${(scale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                    }
                }

                IconButton(
                    onClick = { if (currentPageIndex + 1 < pageCount) currentPageIndex += 1 },
                    enabled = currentPageIndex + 1 < pageCount
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                }
            }
        }
    }
}

private fun ensureSampleGuidePdf(context: Context): File {
    val file = File(context.cacheDir, "sample_guide.pdf")
    if (file.exists() && file.length() > 0L) return file

    val document = PdfDocument()
    val pages = listOf(
        "Welcome to {{APP_NAME}}" to listOf(
            "This built-in sample guide demonstrates native",
            "offline PDF rendering using Android PdfRenderer.",
            "",
            "• Tap Open to browse any PDF on your device.",
            "• Pinch or use the zoom buttons to inspect details.",
            "• Toggle the moon icon for comfortable Night Mode."
        ),
        "Reading Tips" to listOf(
            "Smooth Page Navigation:",
            "Use the Previous and Next arrows at the bottom",
            "to jump between pages effortlessly.",
            "",
            "Zero Cloud Required:",
            "All documents stay private and render 100% locally",
            "with no external PDF viewer or internet needed."
        ),
        "Night Mode & Zoom" to listOf(
            "Low-Light Comfort:",
            "Night Mode applies a crisp color inversion matrix",
            "so white pages become dark and easy on your eyes.",
            "",
            "Ready to read your own ebooks, notes, or invoices?",
            "Tap the Open button in the top bar anytime."
        )
    )

    val titlePaint = Paint().apply {
        color = AndroidColor.rgb(33, 33, 33)
        textSize = 24f
        isFakeBoldText = true
        isAntiAlias = true
    }
    val bodyPaint = Paint().apply {
        color = AndroidColor.rgb(66, 66, 66)
        textSize = 15f
        isAntiAlias = true
    }
    val footerPaint = Paint().apply {
        color = AndroidColor.rgb(130, 130, 130)
        textSize = 11f
        isAntiAlias = true
    }

    pages.forEachIndexed { index, (heading, lines) ->
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        canvas.drawColor(AndroidColor.WHITE)

        val accentPaint = Paint().apply { color = AndroidColor.rgb(98, 0, 238) }
        canvas.drawRect(0f, 0f, 595f, 16f, accentPaint)

        canvas.drawText(heading, 48f, 96f, titlePaint)
        var y = 148f
        lines.forEach { line ->
            canvas.drawText(line, 48f, y, bodyPaint)
            y += 28f
        }
        canvas.drawText("Page ${index + 1} of ${pages.size}  ·  {{APP_NAME}}", 48f, 796f, footerPaint)
        document.finishPage(page)
    }

    FileOutputStream(file).use { document.writeTo(it) }
    document.close()
    return file
}
