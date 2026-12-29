@file:OptIn(ExperimentalMaterial3Api::class)

package com.hosungna.textviewer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.floor
import kotlin.math.roundToInt

// ---------- themes (exact colours of BookReader.exe) ----------

data class ReaderTheme(
    val id: String,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val desk: Color,
    val bar: Color,
    val barText: Color,
    val accent: Color,
    val match: Color,
    val currentMatch: Color,
    val dark: Boolean = false
) {
    val cover: Color get() = mixColor(accent, Color.Black, if (dark) 0.72f else 0.45f)
    val pageEdge: Color get() = mixColor(paper, Color.Black, 0.18f)
}

fun mixColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

val READER_THEMES: List<ReaderTheme> = listOf(
    ReaderTheme(
        "Paper", Color(0xFFFBF8F1), Color(0xFF26221C), Color(0xFF81796B), Color(0xFF57483B),
        Color(0xFFF3EDE1), Color(0xFF3A332A), Color(0xFF9A3B2E), Color(0xFFF6E3A1), Color(0xFFF2B45C)
    ),
    ReaderTheme(
        "Sepia", Color(0xFFF1E3C6), Color(0xFF42301C), Color(0xFF836C4D), Color(0xFF3F2D20),
        Color(0xFFE6D4B1), Color(0xFF3A332A), Color(0xFF8C3A1F), Color(0xFFE8C976), Color(0xFFE09D4B)
    ),
    ReaderTheme(
        "Green", Color(0xFFDDE9D8), Color(0xFF22301F), Color(0xFF5F7359), Color(0xFF2F4031),
        Color(0xFFCFDFCA), Color(0xFF22301F), Color(0xFFA0412F), Color(0xFFEFE08E), Color(0xFFEDB45A)
    ),
    ReaderTheme(
        "Night", Color(0xFF1F1E1C), Color(0xFFC9C2B4), Color(0xFF8A8376), Color(0xFF0F0E0D),
        Color(0xFF191816), Color(0xFFC9C2B4), Color(0xFFD07A5E), Color(0xFF5A4A1E), Color(0xFF8A5A1C),
        dark = true
    )
)

fun themeFor(id: String): ReaderTheme = READER_THEMES.firstOrNull { it.id == id } ?: READER_THEMES[0]

fun fontFamilyFor(id: String): FontFamily = when (id) {
    "Sans" -> FontFamily.SansSerif
    "Monospace" -> FontFamily.Monospace
    else -> FontFamily.Serif
}

enum class PageSide { Left, Right, Single }

data class DialogInfo(val title: String, val message: String)

data class SideEntry(
    val label: String,
    val sub: String = "",
    val offset: Int = -1,
    val record: BookRecord? = null
)

// ---------- activity ----------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        setContent { TextviewerApp() }
    }
}

// ---------- AdMob banner (pinned under the bottom bar, above the system nav bar) ----------

@Composable
fun BannerAdView(backgroundColor: Color = Color.Transparent) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = "ca-app-pub-2947983745736162/5203111087"
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}

// ---------- small helpers ----------

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx) else null
            } else null
        }
    } catch (_: Exception) {
        null
    }
}

private fun titleFromName(name: String?, fallbackUri: String): String {
    val n = name?.takeIf { it.isNotBlank() }
        ?: fallbackUri.substringAfterLast('/').substringAfterLast(':').ifBlank { "Untitled" }
    val dot = n.lastIndexOf('.')
    return (if (dot > 0) n.substring(0, dot) else n).ifBlank { "Untitled" }
}

fun pageAt(pages: List<BookPage>, offset: Int): Int {
    var lo = 0
    var hi = pages.size - 1
    var ans = 0
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (pages[mid].start <= offset) {
            ans = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return ans
}

fun alignIndex(page: Int, spread: Boolean): Int = if (spread) page - page % 2 else page

fun recentEntries(books: List<BookRecord>, t: UiStrings): List<SideEntry> {
    return books.sortedByDescending { it.lastRead }.take(30).map { b ->
        SideEntry(
            label = b.title.ifBlank { "Untitled" },
            sub = t.recentProgress(floor(b.progress * 100.0).toInt()),
            record = b
        )
    }
}

fun formatSpacing(value: Float): String {
    val hundredths = Math.round(value * 100f)
    val whole = hundredths / 100
    val tenths = (hundredths % 100) / 10
    val hundredthsDigit = hundredths % 10
    return if (hundredthsDigit == 0) "$whole.$tenths" else "$whole.$tenths$hundredthsDigit"
}

// ---------- root app ----------

@Composable
fun TextviewerApp() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fontResolver = LocalFontFamilyResolver.current
    val layoutDirection = LocalLayoutDirection.current
    val uiMeasurer = rememberTextMeasurer()

    // ---- persisted settings ----
    val initial = remember { ReaderStore.load(context) }
    var themeName by remember { mutableStateOf(initial.theme) }
    var fontName by remember { mutableStateOf(initial.font) }
    var fontSize by remember { mutableFloatStateOf(initial.fontSize) }
    var spacing by remember { mutableFloatStateOf(initial.spacing) }
    var twoPagesPref by remember { mutableStateOf(initial.twoPages) }
    var animatePref by remember { mutableStateOf(initial.animate) }
    var languagePref by remember { mutableStateOf(initial.language) }
    val books = remember { mutableStateListOf<BookRecord>().also { it.addAll(initial.books) } }
    val theme = remember(themeName) { themeFor(themeName) }
    val t = remember(languagePref) { uiStrings(context, languagePref) }

    // ---- reading session ----
    var book by remember { mutableStateOf<ParsedBook?>(null) }
    var currentBytes by remember { mutableStateOf<ByteArray?>(null) }
    var recordUri by remember { mutableStateOf<String?>(null) }
    var bookVersion by remember { mutableIntStateOf(0) }
    var anchor by remember { mutableIntStateOf(0) }
    var paged by remember { mutableStateOf<PagedBook?>(null) }
    var paginating by remember { mutableStateOf(false) }
    var leftIndex by remember { mutableIntStateOf(0) }
    var hostW by remember { mutableIntStateOf(0) }
    var hostH by remember { mutableIntStateOf(0) }
    val pageCache = remember { mutableMapOf<String, PagedBook>() }
    var uiTick by remember { mutableIntStateOf(0) }
    var saveTick by remember { mutableIntStateOf(0) }

    // ---- panels and dialogs ----
    var sideOpen by remember { mutableStateOf(false) }
    var sideTab by remember { mutableIntStateOf(0) }
    var settingsOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentMatch by remember { mutableIntStateOf(-1) }
    var barsVisible by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf<DialogInfo?>(null) }

    // Reading uiTick here makes every record/bookmark/progress change recompose the UI.
    val tick = uiTick

    val record: BookRecord? = recordUri?.let { u -> books.firstOrNull { it.uri == u } }

    // ---- book area geometry (port of SizeBook / Relayout) ----
    val d = density.density
    val usableW = hostW - 56f * d
    val usableH = hostH - 44f * d
    val hasLayout = hostW > 0 && hostH > 0 && usableW >= 100f * d && usableH >= 100f * d
    val spread = twoPagesPref && usableW >= 760f * d
    val pageHpx = floor(usableH)
    val pageWpx = floor(
        if (spread) minOf(usableW / 2f, pageHpx * 0.82f)
        else minOf(usableW, maxOf(pageHpx * 0.86f, 420f * d))
    )
    val marginX = kotlin.math.round(maxOf(26f * d, minOf(80f * d, pageWpx * 0.115f)))
    val marginTop = kotlin.math.round(maxOf(38f * d, minOf(66f * d, pageHpx * 0.085f)))
    val textW = (pageWpx - 2f * marginX).toInt()
    val textH = (pageHpx - 2f * marginTop).toInt()
    val bodyLineHeightPx = with(density) { (fontSize * spacing).sp.toPx() }
    val readyToPaginate = book != null && hasLayout && textW > 0 && textH > 0

    // ---- persistence ----
    fun snapshotState(): ReaderState {
        val s = ReaderState()
        s.theme = themeName
        s.font = fontName
        s.fontSize = fontSize
        s.spacing = spacing
        s.twoPages = twoPagesPref
        s.animate = animatePref
        s.language = languagePref
        s.books.addAll(books)
        return s
    }

    fun persistNow() {
        ReaderStore.save(context, snapshotState())
    }

    fun queueSave() {
        saveTick++
    }

    // ---- reading actions ----
    fun showDialog(title: String, message: String) {
        dialog = DialogInfo(title, message)
    }

    fun applyPaged(result: PagedBook, spreadNow: Boolean) {
        paged = result
        paginating = false
        if (result.pages.isNotEmpty()) {
            val idx = alignIndex(pageAt(result.pages, anchor), spreadNow)
            leftIndex = idx
            anchor = result.pages[idx].start
            record?.position = anchor
            val stepNow = if (spreadNow) 2 else 1
            record?.progress = minOf(result.pages.size, idx + stepNow).toDouble() / result.pages.size
        } else {
            leftIndex = 0
        }
        uiTick++
        queueSave()
    }

    LaunchedEffect(bookVersion, textW, textH, fontSize, spacing, fontName, readyToPaginate, spread, pageWpx.toInt(), pageHpx.toInt(), marginX, marginTop) {
        val b = book
        if (b == null || !readyToPaginate) return@LaunchedEffect
        val key = "$bookVersion:$textW:$textH:${pageWpx.toInt()}:${pageHpx.toInt()}:$marginX:$marginTop:$fontSize:$spacing:$fontName:${if (spread) 2 else 1}"
        val cached = pageCache[key]
        if (cached != null) {
            applyPaged(cached, spread)
            return@LaunchedEffect
        }
        paginating = true
        paged = null
        val newSpec = LayoutSpec(
            text = b.text,
            headings = b.headingOffsets,
            pageWidthPx = pageWpx.toInt(),
            pageHeightPx = pageHpx.toInt(),
            marginX = marginX,
            marginTop = marginTop,
            textWidthPx = textW,
            textHeightPx = textH,
            fontSizeSp = fontSize,
            spacing = spacing,
            fontFamily = fontFamilyFor(fontName),
            bodyLineHeightPx = bodyLineHeightPx
        )
        val result = withContext(Dispatchers.Default) {
            val bgMeasurer = TextMeasurer(fontResolver, density, layoutDirection, cacheSize = 0)
            paginate(newSpec, bgMeasurer)
        }
        pageCache[key] = result
        applyPaged(result, spread)
    }

    LaunchedEffect(saveTick) {
        if (saveTick > 0) {
            delay(400)
            persistNow()
        }
    }

    DisposableEffect(Unit) {
        onDispose { persistNow() }
    }

    fun openWithBytes(uriString: String, title: String, bytes: ByteArray) {
        val existing = books.firstOrNull { it.uri == uriString }
        val codePage = existing?.codePage ?: 0
        val joinMode = existing?.joinMode ?: 0
        val parsed = try {
            BookParser.parse(bytes, title, codePage, joinMode)
        } catch (e: Exception) {
            showDialog(t.msgCantOpenTitle, t.msgCantOpen(e.message ?: e.javaClass.simpleName))
            return
        }
        if (BookParser.skipBlank(parsed.text, 0) >= parsed.text.length) {
            showDialog(t.msgEmptyTitle, t.msgEmpty)
            return
        }
        val rec = existing ?: BookRecord(uri = uriString, title = title).also { books.add(it) }
        rec.title = title
        rec.lastRead = System.currentTimeMillis()
        book = parsed
        currentBytes = bytes
        recordUri = uriString
        bookVersion++
        anchor = rec.position.coerceIn(0, (parsed.text.length - 1).coerceAtLeast(0))
        query = ""
        matches = emptyList()
        currentMatch = -1
        searchOpen = false
        sideOpen = false
        settingsOpen = false
        barsVisible = true
        pageCache.clear()
        paged = null
        uiTick++
        queueSave()
    }

    fun openUri(uri: Uri) {
        val uriString = uri.toString()
        val display = queryDisplayName(context, uri)
        val title = titleFromName(display, uriString)
        val cache = ReaderStore.cacheFile(context, uriString)
        try {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // The grant may already be persisted or the provider may not offer persistable grants.
            }
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("No input stream")
            input.use { ins -> cache.outputStream().use { outs -> ins.copyTo(outs) } }
            openWithBytes(uriString, title, cache.readBytes())
        } catch (e: Exception) {
            // The original URI may no longer be readable (expired grant): use the cached copy.
            val existing = books.firstOrNull { it.uri == uriString }
            if (cache.exists() && existing != null) {
                try {
                    openWithBytes(uriString, existing.title.ifBlank { title }, cache.readBytes())
                    return
                } catch (_: Exception) {
                }
            }
            showDialog(t.msgCantOpenTitle, t.msgCantOpen(e.message ?: e.javaClass.simpleName))
            uiTick++
        }
    }

    fun openRecord(rec: BookRecord) {
        val cache = ReaderStore.cacheFile(context, rec.uri)
        if (cache.exists()) {
            try {
                openWithBytes(rec.uri, rec.title, cache.readBytes())
                return
            } catch (_: Exception) {
            }
        }
        val uri = Uri.parse(rec.uri)
        if (uri.scheme == "content") openUri(uri)
        else showDialog(t.msgCantOpenTitle, t.msgCantOpen(rec.title))
    }

    fun reloadBook() {
        val rec = record ?: return
        val bytes = currentBytes ?: return
        rec.position = anchor
        try {
            val parsed = BookParser.parse(bytes, rec.title, rec.codePage, rec.joinMode)
            book = parsed
            bookVersion++
            anchor = rec.position.coerceIn(0, (parsed.text.length - 1).coerceAtLeast(0))
            pageCache.clear()
            paged = null
            uiTick++
            queueSave()
        } catch (e: Exception) {
            showDialog(t.msgCantOpenTitle, t.msgReadError(e.message ?: e.javaClass.simpleName))
        }
    }

    fun setPage(index: Int) {
        val pg = paged ?: return
        if (index < 0 || index >= pg.pages.size) return
        leftIndex = index
        anchor = pg.pages[index].start
        val stepNow = if (spread) 2 else 1
        val rec = record
        if (rec != null) {
            rec.position = anchor
            rec.progress = minOf(pg.pages.size, index + stepNow).toDouble() / pg.pages.size
        }
        uiTick++
        queueSave()
    }

    fun goToPage(page: Int) {
        val pg = paged ?: return
        if (pg.pages.isEmpty()) return
        val target = alignIndex(page.coerceIn(0, pg.pages.size - 1), spread)
        if (target != leftIndex) setPage(target)
    }

    fun goToOffset(offset: Int) {
        val pg = paged ?: return
        if (pg.pages.isEmpty()) return
        val target = alignIndex(pageAt(pg.pages, offset), spread)
        if (target != leftIndex) setPage(target)
    }

    fun turn(direction: Int) {
        val pg = paged ?: return
        if (pg.pages.isEmpty()) return
        val stepNow = if (spread) 2 else 1
        val target = leftIndex + direction * stepNow
        if (target < 0 || target >= pg.pages.size) return
        setPage(target)
    }

    fun toggleBookmark() {
        val rec = record ?: return
        val pg = paged ?: return
        val b = book ?: return
        if (pg.pages.isEmpty() || leftIndex >= pg.pages.size) return
        val stepNow = if (spread) 2 else 1
        val start = pg.pages[leftIndex].start
        val end = if (leftIndex + stepNow < pg.pages.size) pg.pages[leftIndex + stepNow].start else b.text.length
        val here = rec.bookmarks.filter { it.offset >= start && it.offset < end }
        if (here.isNotEmpty()) {
            rec.bookmarks.removeAll(here.toSet())
        } else {
            val at = pg.pages[leftIndex].start
            val label = b.text.substring(at, minOf(at + 90, b.text.length)).replace('\n', ' ').trim()
            rec.bookmarks.add(BookmarkEntry(at, label))
            rec.bookmarks.sortBy { it.offset }
        }
        uiTick++
        queueSave()
    }

    fun changeSize(by: Float) {
        fontSize = (fontSize + by).coerceIn(10f, 40f)
        queueSave()
    }

    fun changeSpacing(by: Float) {
        spacing = (Math.round((spacing + by) * 100f) / 100f).coerceIn(1.1f, 2.5f)
        queueSave()
    }

    fun cycleJoin() {
        val rec = record ?: return
        rec.joinMode = when (rec.joinMode) {
            0 -> 1
            1 -> 2
            else -> 0
        }
        uiTick++
        reloadBook()
    }

    fun setEncoding(cp: Int) {
        val rec = record ?: return
        if (rec.codePage == cp) return
        rec.codePage = cp
        uiTick++
        reloadBook()
    }

    fun stepMatch(dir: Int) {
        if (matches.isEmpty()) return
        currentMatch = (currentMatch + dir + matches.size) % matches.size
        goToOffset(matches[currentMatch])
    }

    fun closeSearch() {
        searchOpen = false
        query = ""
        matches = emptyList()
        currentMatch = -1
    }

    fun toggleSide() {
        if (sideOpen) {
            sideOpen = false
            return
        }
        settingsOpen = false
        if (book == null) sideTab = 2
        sideOpen = true
    }

    fun toggleSettings() {
        if (settingsOpen) {
            settingsOpen = false
            return
        }
        sideOpen = false
        settingsOpen = true
    }

    fun toggleSearch() {
        if (searchOpen) {
            closeSearch()
            return
        }
        if (book == null) return
        sideOpen = false
        settingsOpen = false
        query = ""
        matches = emptyList()
        currentMatch = -1
        searchOpen = true
    }

    // ---- search across the whole book (case-insensitive) ----
    LaunchedEffect(searchOpen, query, bookVersion, spread) {
        val b = book
        if (!searchOpen || b == null || query.trim().isEmpty()) {
            matches = emptyList()
            currentMatch = -1
            return@LaunchedEffect
        }
        delay(140)
        val q = query
        val text = b.text
        val found = withContext(Dispatchers.Default) {
            val list = ArrayList<Int>()
            var i = text.indexOf(q, 0, ignoreCase = true)
            while (i >= 0) {
                list.add(i)
                i = text.indexOf(q, i + q.length, ignoreCase = true)
            }
            list
        }
        matches = found
        if (found.isEmpty()) {
            currentMatch = -1
        } else {
            val from = anchor
            val idx = found.indexOfFirst { it >= from }
            currentMatch = if (idx < 0) 0 else idx
            goToOffset(found[currentMatch])
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openUri(uri)
    }

    fun chooseFile() {
        try {
            openDocLauncher.launch(arrayOf("*/*"))
        } catch (e: Exception) {
            showDialog(t.msgCantOpenTitle, t.msgCantOpen(e.message ?: e.javaClass.simpleName))
        }
    }

    // ---- derived values for the bars ----
    val pgNow = paged
    val pageCount = pgNow?.pages?.size ?: 0
    val stepNow = if (spread) 2 else 1
    val lastShown = minOf(pageCount, leftIndex + stepNow)
    val which = if (lastShown > leftIndex + 1) "${leftIndex + 1}–$lastShown" else "${leftIndex + 1}"
    val progressPct = if (pageCount > 0) floor(lastShown.toDouble() / pageCount * 100.0).toInt() else 0
    val pageLabel = if (pageCount > 0 && !paginating) t.pageOf(which, pageCount, progressPct) else ""

    val bookmarksHere: Boolean = run {
        val rec = record
        val pg = paged
        val b = book
        if (rec != null && pg != null && b != null && leftIndex < pg.pages.size) {
            val start = pg.pages[leftIndex].start
            val end = if (leftIndex + stepNow < pg.pages.size) pg.pages[leftIndex + stepNow].start else b.text.length
            rec.bookmarks.any { it.offset >= start && it.offset < end }
        } else false
    }

    val searchCountText = when {
        query.trim().isEmpty() -> ""
        matches.isEmpty() -> t.searchNoMatches
        else -> t.searchCount(currentMatch + 1, matches.size)
    }

    BackHandler(enabled = searchOpen) { closeSearch() }

    // ---- UI ----
    Box(Modifier.fillMaxSize().background(theme.desk)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val b = book
                if (b == null) {
                    WelcomeScreen(
                        theme = theme,
                        t = t,
                        recent = recentEntries(books, t),
                        onOpen = { chooseFile() },
                        onPick = { rec -> openRecord(rec) }
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        if (barsVisible) {
                            TopBar(
                                theme = theme,
                                t = t,
                                title = b.title,
                                bookmarked = bookmarksHere,
                                onOpen = { chooseFile() },
                                onContents = { toggleSide() },
                                onSearch = { toggleSearch() },
                                onToggleBookmark = { toggleBookmark() },
                                onSettings = { toggleSettings() }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onSizeChanged {
                                    hostW = it.width
                                    hostH = it.height
                                }
                                .pointerInput(paged, leftIndex, spread) {
                                    detectTapGestures { offset ->
                                        val w = size.width.toFloat()
                                        val x = offset.x
                                        when {
                                            x < w * 0.30f -> turn(-1)
                                            x > w * 0.70f -> turn(1)
                                            else -> barsVisible = !barsVisible
                                        }
                                    }
                                }
                                .pointerInput(paged, leftIndex, spread) {
                                    var total = 0f
                                    val threshold = 64.dp.toPx()
                                    detectHorizontalDragGestures(
                                        onDragStart = { total = 0f },
                                        onDragEnd = {
                                            if (total <= -threshold) turn(1) else if (total >= threshold) turn(-1)
                                        },
                                        onDragCancel = { total = 0f },
                                        onHorizontalDrag = { _, dragAmount -> total += dragAmount }
                                    )
                                }
                        ) {
                            val pg = paged
                            if (pg != null && !paginating) {
                                val sp = pg.spec
                                val bookmarksList = record?.bookmarks ?: emptyList()
                                if (animatePref) {
                                    AnimatedContent(
                                        targetState = leftIndex,
                                        transitionSpec = {
                                            val forward = targetState > initialState
                                            val dir = if (forward) 1 else -1
                                            (slideInHorizontally(animationSpec = tween(230)) { full -> dir * full / 4 } + fadeIn(animationSpec = tween(230))) togetherWith
                                                (slideOutHorizontally(animationSpec = tween(230)) { full -> -dir * full / 4 } + fadeOut(animationSpec = tween(150)))
                                        },
                                        label = "pageTurn"
                                    ) { idx ->
                                        SpreadView(
                                            index = idx,
                                            spread = spread,
                                            spec = sp,
                                            pages = pg.pages,
                                            textLength = b.text.length,
                                            bookmarks = bookmarksList,
                                            title = b.title,
                                            theme = theme,
                                            matches = matches,
                                            queryLength = query.length,
                                            currentMatch = currentMatch,
                                            measurer = uiMeasurer,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    SpreadView(
                                        index = leftIndex,
                                        spread = spread,
                                        spec = sp,
                                        pages = pg.pages,
                                        textLength = b.text.length,
                                        bookmarks = bookmarksList,
                                        title = b.title,
                                        theme = theme,
                                        matches = matches,
                                        queryLength = query.length,
                                        currentMatch = currentMatch,
                                        measurer = uiMeasurer,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                Text(
                                    text = t.layingOutPages,
                                    color = Color(0xFFEEE6D8),
                                    fontSize = 15.sp,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }

                            if (searchOpen) {
                                Box(Modifier.align(Alignment.TopCenter).padding(8.dp).fillMaxWidth()) {
                                    SearchPanel(
                                        theme = theme,
                                        t = t,
                                        query = query,
                                        onQuery = { query = it },
                                        countText = searchCountText,
                                        onPrev = { stepMatch(-1) },
                                        onNext = { stepMatch(1) },
                                        onClose = { closeSearch() }
                                    )
                                }
                            }
                        }
                        if (barsVisible) {
                            BottomBar(
                                theme = theme,
                                t = t,
                                label = pageLabel,
                                sliderValue = leftIndex.coerceAtMost((pageCount - 1).coerceAtLeast(0)).toFloat(),
                                sliderMax = (pageCount - 1).coerceAtLeast(0).toFloat(),
                                prevEnabled = leftIndex > 0,
                                nextEnabled = leftIndex + stepNow < pageCount,
                                onPrev = { turn(-1) },
                                onNext = { turn(1) },
                                onSliderChange = { v -> goToPage(v.roundToInt()) }
                            )
                        }
                    }
                }
            }
            BannerAdView(theme.bar)
        }

        // Contents / Bookmarks / Recent sheet
        if (sideOpen) {
            val tab = if (book == null) 2 else sideTab
            var entries: List<SideEntry> = emptyList()
            var emptyText: String = t.emptyNoBook
            var selectedOffset = -2
            when (tab) {
                2 -> {
                    entries = recentEntries(books, t)
                    emptyText = t.emptyRecent
                }
                1 -> {
                    val rec = record
                    if (book == null || rec == null) {
                        emptyText = t.emptyNoBook
                    } else {
                        entries = rec.bookmarks.map { bm ->
                            val sub = paged?.let { pg ->
                                if (pg.pages.isNotEmpty()) t.pageOnly(pageAt(pg.pages, bm.offset) + 1) else ""
                            } ?: ""
                            SideEntry(label = bm.label, sub = sub, offset = bm.offset)
                        }
                        emptyText = t.emptyBookmarks
                    }
                }
                else -> {
                    if (book == null) {
                        emptyText = t.emptyNoBook
                    } else {
                        entries = book!!.headings.map { h ->
                            val sub = paged?.let { pg ->
                                if (pg.pages.isNotEmpty()) t.pageOnly(pageAt(pg.pages, h.offset) + 1) else ""
                            } ?: ""
                            SideEntry(label = h.title, sub = sub, offset = h.offset)
                        }
                        emptyText = t.emptyContents
                        val pg = paged
                        if (pg != null && pg.pages.isNotEmpty() && leftIndex < pg.pages.size) {
                            val end = if (leftIndex + stepNow < pg.pages.size) pg.pages[leftIndex + stepNow].start - 1 else book!!.text.length
                            selectedOffset = entries.indexOfLast { it.offset <= end }
                        }
                    }
                }
            }
            SideSheet(
                theme = theme,
                t = t,
                tab = tab,
                onTab = { sideTab = it },
                entries = entries,
                emptyText = emptyText,
                selectedOffset = selectedOffset,
                onDismiss = { sideOpen = false },
                onEntry = { entry ->
                    sideOpen = false
                    val rec = entry.record
                    if (rec != null) openRecord(rec) else if (entry.offset >= 0) goToOffset(entry.offset)
                }
            )
        }

        // Settings sheet
        if (settingsOpen) {
            val rec = record
            val b = book
            val encName = if (rec != null && b != null) {
                if (rec.codePage == 0) b.encodingName else t.encodingLabel(rec.codePage)
            } else ""
            SettingsSheet(
                theme = theme,
                t = t,
                themeName = themeName,
                fontName = fontName,
                fontSize = fontSize,
                spacing = spacing,
                twoPages = twoPagesPref,
                animate = animatePref,
                joinMode = rec?.joinMode ?: 0,
                codePage = rec?.codePage ?: 0,
                encodingName = encName,
                languagePref = languagePref,
                hasBook = book != null,
                onTheme = {
                    themeName = it
                    queueSave()
                },
                onSize = { by -> changeSize(by) },
                onSpacing = { by -> changeSpacing(by) },
                onFont = {
                    fontName = it
                    queueSave()
                },
                onToggleTwoPages = {
                    twoPagesPref = !twoPagesPref
                    queueSave()
                },
                onToggleAnimate = {
                    animatePref = !animatePref
                    queueSave()
                },
                onCycleJoin = { cycleJoin() },
                onEncoding = { cp -> setEncoding(cp) },
                onLanguage = {
                    languagePref = it
                    queueSave()
                },
                onDismiss = { settingsOpen = false }
            )
        }

        // Message dialog
        dialog?.let { d ->
            AlertDialog(
                onDismissRequest = { dialog = null },
                confirmButton = {
                    TextButton(onClick = { dialog = null }) { Text(t.ok) }
                },
                title = { Text(d.title) },
                text = { Text(d.message) }
            )
        }
    }
}

// ---------- bars ----------

@Composable
fun BarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val semantic = if (label != null) Modifier.semantics { contentDescription = label } else Modifier
    Box(
        modifier = modifier
            .size(40.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(5.dp))
            .then(semantic)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun BookmarkGlyph(filled: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.10f)
            lineTo(w * 0.76f, h * 0.10f)
            lineTo(w * 0.76f, h * 0.90f)
            lineTo(w * 0.50f, h * 0.70f)
            lineTo(w * 0.24f, h * 0.90f)
            close()
        }
        if (filled) {
            drawPath(path, color = color)
        } else {
            drawPath(path, color = color, style = Stroke(width = w * 0.095f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun TopBar(
    theme: ReaderTheme,
    t: UiStrings,
    title: String,
    bookmarked: Boolean,
    onOpen: () -> Unit,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(theme.bar)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(5.dp))
                .clickable(onClick = onOpen)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(t.actionOpen, color = theme.barText, fontSize = 14.sp, maxLines = 1)
        }
        BarButton(onClick = onContents, label = t.cdContents) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = theme.barText)
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            color = theme.barText,
            fontFamily = FontFamily.Serif,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        BarButton(onClick = onSearch, label = t.cdSearch) {
            Icon(Icons.Default.Search, contentDescription = null, tint = theme.barText)
        }
        BarButton(onClick = onToggleBookmark, label = if (bookmarked) t.cdBookmarkRemove else t.cdBookmarkAdd) {
            BookmarkGlyph(filled = bookmarked, color = theme.barText, modifier = Modifier.size(22.dp))
        }
        BarButton(onClick = onSettings, label = t.cdSettings) {
            Text("Aa", color = theme.barText, fontFamily = FontFamily.Serif, fontSize = 17.sp)
        }
    }
}

@Composable
fun BottomBar(
    theme: ReaderTheme,
    t: UiStrings,
    label: String,
    sliderValue: Float,
    sliderMax: Float,
    prevEnabled: Boolean,
    nextEnabled: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSliderChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(theme.bar)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarButton(onClick = onPrev, enabled = prevEnabled, label = t.cdPrevPage) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = theme.barText)
        }
        Slider(
            value = sliderValue.coerceIn(0f, maxOf(sliderMax, 1f)),
            onValueChange = onSliderChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            enabled = sliderMax > 0f,
            valueRange = 0f..maxOf(sliderMax, 1f),
            colors = SliderDefaults.colors(
                thumbColor = theme.accent,
                activeTrackColor = theme.accent,
                inactiveTrackColor = theme.barText.copy(alpha = 0.22f)
            )
        )
        Text(
            text = label,
            color = theme.barText,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        BarButton(onClick = onNext, enabled = nextEnabled, label = t.cdNextPage) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = theme.barText)
        }
    }
}

// ---------- welcome screen ----------

@Composable
fun WelcomeScreen(
    theme: ReaderTheme,
    t: UiStrings,
    recent: List<SideEntry>,
    onOpen: () -> Unit,
    onPick: (BookRecord) -> Unit
) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(4.dp))
                .background(theme.paper, RoundedCornerShape(4.dp))
                .padding(horizontal = 28.dp, vertical = 32.dp)
        ) {
            Text(
                text = t.welcomeTitle,
                color = theme.ink,
                fontFamily = FontFamily.Serif,
                fontSize = 24.sp,
                lineHeight = 30.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = t.welcomeSubtitle,
                color = theme.ink.copy(alpha = 0.8f),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.paper),
                shape = RoundedCornerShape(5.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(t.welcomeOpen, fontSize = 14.sp)
            }
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(26.dp))
                Text(t.continueReading, color = theme.ink.copy(alpha = 0.75f), fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                recent.take(4).forEach { entry ->
                    val rec = entry.record
                    if (rec != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .clickable { onPick(rec) }
                                .padding(horizontal = 6.dp, vertical = 7.dp)
                        ) {
                            Text(
                                entry.label,
                                color = theme.ink,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                entry.sub,
                                color = theme.ink.copy(alpha = 0.7f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- search bar ----------

@Composable
fun SearchPanel(
    theme: ReaderTheme,
    t: UiStrings,
    query: String,
    onQuery: (String) -> Unit,
    countText: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = theme.bar,
        contentColor = theme.barText,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = theme.barText, fontSize = 14.sp),
                cursorBrush = SolidColor(theme.barText),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .background(theme.paper, RoundedCornerShape(4.dp))
                    .border(1.dp, theme.muted, RoundedCornerShape(4.dp)),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(t.searchHint, color = theme.muted, fontSize = 14.sp, maxLines = 1)
                        }
                        innerTextField()
                    }
                }
            )
            Text(
                text = countText,
                color = theme.barText,
                fontSize = 13.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp).padding(horizontal = 6.dp)
            )
            BarButton(onClick = onPrev, label = t.cdSearchPrev) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = theme.barText)
            }
            BarButton(onClick = onNext, label = t.cdSearchNext) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = theme.barText)
            }
            BarButton(onClick = onClose, label = t.cdSearchClose) {
                Icon(Icons.Default.Close, contentDescription = null, tint = theme.barText)
            }
        }
    }
}

// ---------- sheets ----------

@Composable
fun SheetHandle(theme: ReaderTheme) {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width(36.dp)
                .height(4.dp)
                .background(theme.muted.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun SideSheet(
    theme: ReaderTheme,
    t: UiStrings,
    tab: Int,
    onTab: (Int) -> Unit,
    entries: List<SideEntry>,
    emptyText: String,
    selectedOffset: Int,
    onDismiss: () -> Unit,
    onEntry: (SideEntry) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.bar,
        contentColor = theme.barText,
        dragHandle = { SheetHandle(theme) }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            val tabs = listOf(t.tabContents, t.tabBookmarks, t.tabRecent)
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                for (i in tabs.indices) {
                    val selected = i == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) theme.barText.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onTab(i) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabs[i],
                            color = theme.barText,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            if (entries.isEmpty()) {
                Text(
                    text = emptyText,
                    color = theme.barText.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(10.dp)
                )
                Spacer(Modifier.height(24.dp))
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                    items(entries) { e ->
                        val selected = tab == 0 && e.offset >= 0 && e.offset == selectedOffset
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (selected) theme.barText.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { onEntry(e) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = e.label,
                                color = theme.barText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (e.sub.isNotEmpty()) {
                                Text(
                                    text = e.sub,
                                    color = theme.barText.copy(alpha = 0.7f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
fun Caption(text: String, theme: ReaderTheme) {
    Text(
        text = text,
        color = theme.barText.copy(alpha = 0.75f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
    )
}

@Composable
fun BarTextButton(text: String, label: String?, theme: ReaderTheme, onClick: () -> Unit) {
    val semantic = if (label != null) Modifier.semantics { contentDescription = label } else Modifier
    Box(
        modifier = Modifier
            .height(34.dp)
            .widthIn(min = 40.dp)
            .clip(RoundedCornerShape(5.dp))
            .then(semantic)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = theme.barText, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
fun OptionButton(
    text: String,
    theme: ReaderTheme,
    hint: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(5.dp))
            .border(1.dp, theme.barText.copy(alpha = 0.18f), RoundedCornerShape(5.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Column {
            Text(text, color = theme.barText, fontSize = 14.sp)
            if (hint != null) {
                Text(hint, color = theme.barText.copy(alpha = 0.65f), fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
fun SettingsSheet(
    theme: ReaderTheme,
    t: UiStrings,
    themeName: String,
    fontName: String,
    fontSize: Float,
    spacing: Float,
    twoPages: Boolean,
    animate: Boolean,
    joinMode: Int,
    codePage: Int,
    encodingName: String,
    languagePref: String,
    hasBook: Boolean,
    onTheme: (String) -> Unit,
    onSize: (Float) -> Unit,
    onSpacing: (Float) -> Unit,
    onFont: (String) -> Unit,
    onToggleTwoPages: () -> Unit,
    onToggleAnimate: () -> Unit,
    onCycleJoin: () -> Unit,
    onEncoding: (Int) -> Unit,
    onLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var encMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.bar,
        contentColor = theme.barText,
        dragHandle = { SheetHandle(theme) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = t.settingsTitle,
                color = theme.barText,
                fontSize = 16.sp,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            Caption(t.pageColor, theme)
            Row(Modifier.fillMaxWidth()) {
                for (th in READER_THEMES) {
                    val selected = th.id == themeName
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(3.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(th.paper)
                            .border(
                                2.dp,
                                if (selected) theme.accent else mixColor(theme.bar, theme.barText, 0.2f),
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { onTheme(th.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(t.themeName(th.id), color = th.ink, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t.textSize, color = theme.barText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                BarTextButton("A−", t.cdSizeDown, theme) { onSize(-1f) }
                Text(
                    text = Math.round(fontSize).toString(),
                    color = theme.barText,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(44.dp)
                )
                BarTextButton("A+", t.cdSizeUp, theme) { onSize(1f) }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(t.lineSpacing, color = theme.barText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                BarTextButton("−", null, theme) { onSpacing(-0.1f) }
                Text(
                    text = formatSpacing(spacing),
                    color = theme.barText,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(44.dp)
                )
                BarTextButton("+", null, theme) { onSpacing(0.1f) }
            }

            Caption(t.font, theme)
            Row(Modifier.fillMaxWidth()) {
                val fonts = listOf("Serif", "Sans", "Monospace")
                for (id in fonts) {
                    val selected = id == fontName
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 3.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) theme.barText.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) theme.accent else theme.barText.copy(alpha = 0.2f),
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { onFont(id) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = t.fontName(id),
                            color = theme.barText,
                            fontFamily = fontFamilyFor(id),
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Caption(t.options, theme)
            OptionButton(if (twoPages) t.twoPagesOn else t.twoPagesOff, theme) { onToggleTwoPages() }
            OptionButton(if (animate) t.animateOn else t.animateOff, theme) { onToggleAnimate() }
            val joinLabel = when (joinMode) {
                1 -> t.joinOn
                2 -> t.joinOff
                else -> t.joinAuto
            }
            OptionButton(joinLabel, theme, hint = t.cdJoinHint, enabled = hasBook) { onCycleJoin() }

            Box(Modifier.fillMaxWidth()) {
                OptionButton(
                    text = t.encodingValue(encodingName),
                    theme = theme,
                    hint = t.cdEncodingHint,
                    enabled = hasBook,
                    onClick = { encMenu = true }
                )
                DropdownMenu(expanded = encMenu, onDismissRequest = { encMenu = false }) {
                    for ((cp, label) in t.encodingChoices) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = (if (cp == codePage) "✓ " else "") + label,
                                    fontSize = 14.sp
                                )
                            },
                            onClick = {
                                encMenu = false
                                onEncoding(cp)
                            }
                        )
                    }
                }
            }

            Caption(t.language, theme)
            Row(Modifier.fillMaxWidth()) {
                val langs = listOf("system", "en", "ko")
                for (id in langs) {
                    val selected = id == languagePref
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 3.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) theme.barText.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) theme.accent else theme.barText.copy(alpha = 0.2f),
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { onLanguage(id) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = t.languageLabel(id),
                            color = theme.barText,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---------- page spread and page drawing ----------

@Composable
fun SpreadView(
    index: Int,
    spread: Boolean,
    spec: LayoutSpec,
    pages: List<BookPage>,
    textLength: Int,
    bookmarks: List<BookmarkEntry>,
    title: String,
    theme: ReaderTheme,
    matches: List<Int>,
    queryLength: Int,
    currentMatch: Int,
    measurer: TextMeasurer,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pageW = with(density) { spec.pageWidthPx.toDp() }
    val pageH = with(density) { spec.pageHeightPx.toDp() }
    val coverH = 9.dp
    val coverV = 7.dp

    fun marked(i: Int): Boolean {
        if (i < 0 || i >= pages.size) return false
        val start = pages[i].start
        val end = if (i + 1 < pages.size) pages[i + 1].start else textLength
        return bookmarks.any { it.offset >= start && it.offset < end }
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .width(pageW * (if (spread) 2 else 1) + coverH * 2)
                .height(pageH + coverV * 2)
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(5.dp))
                    .background(theme.cover, RoundedCornerShape(5.dp))
            )
            Box(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = coverH - 4.dp, vertical = coverV - 1.dp)
                    .background(theme.pageEdge)
            )
            Row(Modifier.align(Alignment.Center)) {
                if (spread) {
                    val leftIdx = index
                    val rightIdx = index + 1
                    PageCanvas(
                        page = pages.getOrNull(leftIdx),
                        pageIndex = if (leftIdx in pages.indices) leftIdx else -1,
                        side = PageSide.Left,
                        spec = spec,
                        theme = theme,
                        title = title,
                        bookmarked = marked(leftIdx),
                        matches = matches,
                        queryLength = queryLength,
                        currentMatch = currentMatch,
                        measurer = measurer
                    )
                    PageCanvas(
                        page = pages.getOrNull(rightIdx),
                        pageIndex = if (rightIdx in pages.indices) rightIdx else -1,
                        side = PageSide.Right,
                        spec = spec,
                        theme = theme,
                        title = title,
                        bookmarked = marked(rightIdx),
                        matches = matches,
                        queryLength = queryLength,
                        currentMatch = currentMatch,
                        measurer = measurer
                    )
                } else {
                    PageCanvas(
                        page = pages.getOrNull(index),
                        pageIndex = if (index in pages.indices) index else -1,
                        side = PageSide.Single,
                        spec = spec,
                        theme = theme,
                        title = title,
                        bookmarked = marked(index),
                        matches = matches,
                        queryLength = queryLength,
                        currentMatch = currentMatch,
                        measurer = measurer
                    )
                }
            }
        }
    }
}

@Composable
fun PageCanvas(
    page: BookPage?,
    pageIndex: Int,
    side: PageSide,
    spec: LayoutSpec,
    theme: ReaderTheme,
    title: String,
    bookmarked: Boolean,
    matches: List<Int>,
    queryLength: Int,
    currentMatch: Int,
    measurer: TextMeasurer
) {
    val density = LocalDensity.current
    val pageW = with(density) { spec.pageWidthPx.toDp() }
    val pageH = with(density) { spec.pageHeightPx.toDp() }

    val ink = theme.ink
    val matchColor = theme.match
    val currentColor = theme.currentMatch
    val muted = theme.muted

    val layouts: List<Pair<PageFragment, TextLayoutResult>> = remember(
        page, spec, ink, matchColor, currentColor, matches, queryLength, currentMatch
    ) {
        val frags = page?.fragments ?: emptyList()
        frags.map { frag ->
            val indentFirst = !frag.heading && !BookParser.isWs(spec.text[frag.paraStart])
            val style = paragraphStyle(spec, frag.heading, indentFirst).copy(color = ink)
            val text = buildParagraphText(spec, frag, matches, queryLength, currentMatch, matchColor, currentColor)
            val layout = measurer.measure(
                text = text,
                style = style,
                overflow = TextOverflow.Clip,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                constraints = Constraints(maxWidth = spec.textWidthPx)
            )
            frag to layout
        }
    }

    val runsTitle = page != null && pageIndex >= 0 && !spec.headings.contains(page.start)
    val titleLayout: TextLayoutResult? = remember(runsTitle, title, spec, muted) {
        if (!runsTitle) null
        else measurer.measure(
            text = AnnotatedString(title),
            style = TextStyle(
                fontSize = 12.sp,
                color = muted,
                fontFamily = spec.fontFamily,
                textAlign = TextAlign.Center
            ),
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
            constraints = Constraints(maxWidth = maxOf(20, spec.textWidthPx - 30))
        )
    }
    val numberLayout: TextLayoutResult? = remember(pageIndex, spec, muted) {
        if (pageIndex < 0) null
        else measurer.measure(
            text = AnnotatedString((pageIndex + 1).toString()),
            style = TextStyle(
                fontSize = 12.sp,
                color = muted,
                fontFamily = spec.fontFamily,
                textAlign = TextAlign.Center
            ),
            softWrap = false,
            maxLines = 1,
            constraints = Constraints(maxWidth = spec.pageWidthPx)
        )
    }

    Canvas(Modifier.width(pageW).height(pageH)) {
        val w = size.width
        val h = size.height
        drawRect(color = theme.paper, topLeft = Offset.Zero, size = size)

        // Pages darken softly where they curve into the spine.
        val strong = if (theme.dark) 110 else 62
        val soft = if (theme.dark) 40 else 16
        var gw = minOf(70.dp.toPx(), w * 0.14f)
        if (side == PageSide.Single) gw *= 0.45f
        val atRight = side == PageSide.Left
        val gx = if (atRight) w - gw else 0f
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Black.copy(alpha = strong / 255f),
                    0.4f to Color.Black.copy(alpha = soft / 255f),
                    1f to Color.Transparent
                ),
                startX = gx,
                endX = gx + gw
            ),
            topLeft = Offset(gx, 0f),
            size = Size(gw, h)
        )

        if (page != null && pageIndex >= 0) {
            val mx = spec.marginX
            val mt = spec.marginTop
            for ((frag, layout) in layouts) {
                if (frag.lineEnd <= frag.firstLine) continue
                if (frag.lineEnd > layout.lineCount) continue
                val firstTop = layout.getLineTop(frag.firstLine)
                val lastBottom = layout.getLineBottom(frag.lineEnd - 1)
                val bandTop = mt + frag.top
                val bandBottom = bandTop + (lastBottom - firstTop)
                clipRect(left = 0f, top = bandTop, right = w, bottom = bandBottom) {
                    drawText(layout, topLeft = Offset(mx, bandTop - firstTop))
                }
            }
            titleLayout?.let { tl ->
                drawText(tl, topLeft = Offset(mx + 15f, mt * 0.42f))
            }
            numberLayout?.let { nl ->
                drawText(nl, topLeft = Offset(0f, h - mt * 0.62f))
            }
            if (bookmarked) {
                val x = if (side == PageSide.Left) 22.dp.toPx() else w - 38.dp.toPx()
                val rbW = 16.dp.toPx()
                val rbH = 44.dp.toPx()
                val notch = 36.dp.toPx()
                val half = 8.dp.toPx()
                val path = Path().apply {
                    moveTo(x, 0f)
                    lineTo(x + rbW, 0f)
                    lineTo(x + rbW, rbH)
                    lineTo(x + half, notch)
                    lineTo(x, rbH)
                    close()
                }
                drawPath(path = path, color = theme.accent)
            }
        }
    }
}
