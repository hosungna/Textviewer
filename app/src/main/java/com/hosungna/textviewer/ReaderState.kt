package com.hosungna.textviewer

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** A bookmark saved at a character offset in the cleaned book text. */
data class BookmarkEntry(var offset: Int = 0, var label: String = "")

/** One book on the Recent shelf, with its saved reading position and settings. */
class BookRecord(
    var uri: String = "",
    var title: String = "",
    var position: Int = 0,
    var progress: Double = 0.0,
    var codePage: Int = 0,
    var joinMode: Int = 0,
    var lastRead: Long = 0L,
    val bookmarks: MutableList<BookmarkEntry> = ArrayList()
)

/**
 * Settings and reading positions (port of BookReader's State.cs), persisted as JSON inside
 * SharedPreferences so no extra dependencies are needed.
 */
class ReaderState {
    var theme: String = "Paper"
    var font: String = "Serif"
    var fontSize: Float = 18f
    var spacing: Float = 1.55f
    var twoPages: Boolean = true
    var animate: Boolean = true
    var language: String = "system"
    val books: MutableList<BookRecord> = ArrayList()

    fun record(uri: String): BookRecord {
        val existing = books.firstOrNull { it.uri.equals(uri, ignoreCase = true) }
        if (existing != null) return existing
        val r = BookRecord(uri = uri)
        books.add(r)
        return r
    }

    fun toJson(): JSONObject {
        val root = JSONObject()
        root.put("theme", theme)
        root.put("font", font)
        root.put("fontSize", fontSize.toDouble())
        root.put("spacing", spacing.toDouble())
        root.put("twoPages", twoPages)
        root.put("animate", animate)
        root.put("language", language)
        val arr = JSONArray()
        for (b in books) {
            val o = JSONObject()
            o.put("uri", b.uri)
            o.put("title", b.title)
            o.put("position", b.position)
            o.put("progress", b.progress)
            o.put("codePage", b.codePage)
            o.put("joinMode", b.joinMode)
            o.put("lastRead", b.lastRead)
            val bm = JSONArray()
            for (k in b.bookmarks) {
                bm.put(JSONObject().put("offset", k.offset).put("label", k.label))
            }
            o.put("bookmarks", bm)
            arr.put(o)
        }
        root.put("books", arr)
        return root
    }

    companion object {
        private val THEMES = setOf("Paper", "Sepia", "Green", "Night")
        private val FONTS = setOf("Serif", "Sans", "Monospace")
        private val LANGUAGES = setOf("system", "en", "ko")
        private val CODE_PAGES = setOf(0, 65001, 1200, 1201, 949, 932, 936)

        fun fromJson(root: JSONObject): ReaderState {
            val s = ReaderState()
            val th = root.optString("theme", "Paper")
            s.theme = if (th in THEMES) th else "Paper"
            val f = root.optString("font", "Serif")
            s.font = when {
                f in FONTS -> f
                f.equals("Georgia", ignoreCase = true) || f.equals("serif", ignoreCase = true) -> "Serif"
                f.equals("sans", ignoreCase = true) || f.equals("Segoe UI", ignoreCase = true) -> "Sans"
                f.equals("mono", ignoreCase = true) || f.equals("Consolas", ignoreCase = true) -> "Monospace"
                else -> "Serif"
            }
            s.fontSize = root.optDouble("fontSize", 18.0).toFloat().let { if (it.isNaN()) 18f else it }.coerceIn(10f, 40f)
            s.spacing = root.optDouble("spacing", 1.55).toFloat().let { if (it.isNaN()) 1.55f else it }.coerceIn(1.1f, 2.5f)
            s.twoPages = root.optBoolean("twoPages", true)
            s.animate = root.optBoolean("animate", true)
            val lang = root.optString("language", "system")
            s.language = if (lang in LANGUAGES) lang else "system"

            val arr = root.optJSONArray("books") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uri = o.optString("uri", "")
                if (uri.isEmpty()) continue
                val r = BookRecord(
                    uri = uri,
                    title = o.optString("title", ""),
                    position = o.optInt("position", 0).coerceAtLeast(0),
                    progress = o.optDouble("progress", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 1.0),
                    codePage = o.optInt("codePage", 0).let { if (it in CODE_PAGES) it else 0 },
                    joinMode = o.optInt("joinMode", 0).coerceIn(0, 2),
                    lastRead = o.optLong("lastRead", 0L)
                )
                val bm = o.optJSONArray("bookmarks") ?: JSONArray()
                for (j in 0 until bm.length()) {
                    val k = bm.optJSONObject(j) ?: continue
                    r.bookmarks.add(BookmarkEntry(k.optInt("offset", 0).coerceAtLeast(0), k.optString("label", "")))
                }
                r.bookmarks.sortBy { it.offset }
                s.books.add(r)
            }
            return s
        }
    }
}

/** Loads and saves [ReaderState] in SharedPreferences and keeps cached copies of opened books. */
object ReaderStore {
    private const val PREFS = "textviewer_state"
    private const val KEY_JSON = "state_json"
    private const val KEY_BAD = "state_json_bad"

    fun load(context: Context): ReaderState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
        if (raw != null) {
            try {
                return ReaderState.fromJson(JSONObject(raw))
            } catch (_: Exception) {
                // Unreadable settings: keep a copy rather than silently overwriting them.
                try {
                    prefs.edit().putString(KEY_BAD, raw).apply()
                } catch (_: Exception) {
                }
            }
        }
        return ReaderState()
    }

    fun save(context: Context, state: ReaderState) {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_JSON, state.toJson().toString()).apply()
        } catch (_: Exception) {
            // ignore storage failures, like State.Save() swallowing IO errors
        }
    }

    fun sha1(text: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }

    /** Cached copy of a picked book, so it always reopens even if the URI grant expires. */
    fun cacheFile(context: Context, uri: String): File {
        val dir = File(context.filesDir, "books")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, sha1(uri) + ".txt")
    }
}
