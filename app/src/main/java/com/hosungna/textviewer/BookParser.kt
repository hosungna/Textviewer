package com.hosungna.textviewer

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

/** One chapter heading found in the text. */
data class Heading(val offset: Int, val title: String)

/** A loaded text file: decoded, cleaned up, with chapter headings found. */
class ParsedBook(
    val title: String,
    val text: String,
    val encodingName: String,
    val joined: Boolean,
    val headings: List<Heading>,
    val headingOffsets: Set<Int>
)

/**
 * Port of BookReader's Book.cs: encoding auto-detection (UTF-8 / UTF-16 / Korean CP949 /
 * Japanese Shift-JIS / Chinese GBK), text clean-up, line splitting, hard-wrap detection and
 * joining, and chapter heading detection (Latin and Asian chapter titles).
 */
object BookParser {

    class Line(val start: Int, val length: Int, val blank: Boolean, val indented: Boolean)

    private fun findCharset(vararg names: String): Charset? {
        for (n in names) {
            try {
                return Charset.forName(n)
            } catch (_: Exception) {
                // try the next alias
            }
        }
        return null
    }

    val cp949: Charset? by lazy { findCharset("x-windows-949", "MS949", "windows-949", "EUC-KR") }
    val shiftJis: Charset? by lazy { findCharset("Shift_JIS", "windows-31j", "MS932", "SJIS") }
    val gbk: Charset? by lazy { findCharset("GBK", "GB18030", "GB2312") }

    /** Manual encoding override menu (0 = detect automatically). */
    fun charsetForCodePage(codePage: Int): Charset? = when (codePage) {
        65001 -> Charsets.UTF_8
        1200 -> Charsets.UTF_16LE
        1201 -> Charsets.UTF_16BE
        949 -> cp949
        932 -> shiftJis
        936 -> gbk
        else -> null
    }

    fun parse(bytes: ByteArray, title: String, codePage: Int, joinMode: Int): ParsedBook {
        val (raw, encodingName) = decode(bytes, codePage)
        val text = clean(raw).toCharArray()
        val lines = splitLines(text)
        val (isHeading, looksLike) = findHeadingLines(text, lines)
        val joined = joinMode == 1 || (joinMode == 0 && looksHardWrapped(lines))
        if (joined) joinLines(text, lines, looksLike)
        val finalText = String(text)

        val headings = ArrayList<Heading>()
        val offsets = HashSet<Int>()
        for (i in lines.indices) {
            if (!isHeading[i]) continue
            val ln = lines[i]
            val headingTitle = finalText.substring(ln.start, ln.start + ln.length).trim()
            headings.add(Heading(ln.start, headingTitle))
            offsets.add(ln.start)
        }
        return ParsedBook(title, finalText, encodingName, joined, headings, offsets)
    }

    // ---------- clean-up ----------

    /** Normalizes line breaks and control characters exactly like Book.cs Clean(). */
    fun clean(s: String): String {
        val r = s.replace("\r\n", "\n")
        val sb = StringBuilder(r.length)
        for (c in r) {
            when {
                c == '\r' || c == '\u000C' || c == '\u000B' || c == '\u2028' || c == '\u2029' || c == '\u0085' -> sb.append('\n')
                c == '\uFEFF' -> { /* dropped */ }
                c < ' ' && c != '\n' && c != '\t' -> sb.append(' ')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun isWs(c: Char): Boolean = Character.isWhitespace(c) || Character.isSpaceChar(c)

    /** True when the range contains only whitespace (or zero-width spaces). */
    fun isBlank(t: String, from: Int, to: Int): Boolean {
        for (i in from until to) {
            val c = t[i]
            if (!isWs(c) && c != '\u200B') return false
        }
        return true
    }

    /** Moves past empty lines. Returns the text length when nothing is left. */
    fun skipBlank(t: String, start: Int): Int {
        var pos = start
        while (pos < t.length) {
            var end = t.indexOf('\n', pos)
            if (end < 0) end = t.length
            if (!isBlank(t, pos, end)) return pos
            pos = minOf(end + 1, t.length)
        }
        return t.length
    }

    // ---------- lines and paragraphs ----------

    private fun splitLines(t: CharArray): List<Line> {
        val list = ArrayList<Line>()
        var start = 0
        var i = 0
        while (i <= t.size) {
            if (i < t.size && t[i] != '\n') {
                i++
                continue
            }
            var end = i
            while (end > start && isWs(t[end - 1])) end--
            list.add(Line(start, end - start, end == start, end > start && isWs(t[start])))
            start = i + 1
            i++
        }
        return list
    }

    private fun wrapWidth(lines: List<Line>): Int {
        val lens = lines.filter { !it.blank }.map { it.length }.sorted()
        return if (lens.isEmpty()) 0 else lens[((lens.size - 1) * 0.95).toInt()]
    }

    /** True when the file was saved with a line break every ~70 characters. */
    private fun looksHardWrapped(lines: List<Line>): Boolean {
        val width = wrapWidth(lines)
        if (width < 30 || width > 100) return false
        var followed = 0
        var full = 0
        var tooLong = 0
        var count = 0
        for (i in lines.indices) {
            val l = lines[i]
            if (l.blank) continue
            count++
            if (l.length > width * 1.4) tooLong++
            if (i + 1 < lines.size && !lines[i + 1].blank) {
                followed++
                if (l.length >= width * 0.7) full++
            }
        }
        return count >= 12 && followed >= 6 && full > followed * 0.6 && tooLong < count * 0.02
    }

    private fun joinLines(t: CharArray, lines: List<Line>, heading: BooleanArray) {
        val width = minOf(wrapWidth(lines), 100)
        for (i in 0 until lines.size - 1) {
            val a = lines[i]
            val b = lines[i + 1]
            if (a.blank || b.blank || b.indented || heading[i] || heading[i + 1]) continue
            if (a.length < width * 0.55) continue
            val cjk = isHanOrKana(t[a.start + a.length - 1]) && isHanOrKana(t[b.start])
            t[b.start - 1] = if (cjk) '\u200B' else ' '
        }
    }

    private fun isHanOrKana(c: Char): Boolean {
        return (c in '\u3001'..'\u30FF') || (c in '\u3400'..'\u9FFF') || (c in '\uFF00'..'\uFF60')
    }

    // ---------- chapter headings ----------

    private const val NUMBER_RX =
        "(?:\\d+|[IVXLCDMivxlcdm]+|(?i:one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen|twenty|thirty|forty|fifty|first|second|third|last)(?:[- ](?i:one|two|three|four|five|six|seven|eight|nine))?)"

    private val LATIN_RX = Regex(
        "^(?:(?:CHAPTER|Chapter|PART|Part|BOOK|Book|VOLUME|Volume|SECTION|Section|ACT|Act|SCENE|Scene)\\s+" + NUMBER_RX +
            "(?:\\s*\$|\\s*[.:\\-–—].*\$|\\s+[A-Z\"'“‘].*\$)" +
            "|(?:PROLOGUE|Prologue|EPILOGUE|Epilogue|INTRODUCTION|Introduction|PREFACE|Preface|FOREWORD|Foreword|AFTERWORD|Afterword|APPENDIX|Appendix)(?:\\s*\$|\\s*[.:\\-–—].*\$))"
    )

    private val ASIAN_RX = Regex(
        "^(?:제\\s*\\d+\\s*[장화부편권절회](?:\$|[\\s.:\\-\\[(<].*\$)|\\d+\\s*[장화](?:\$|[\\s.:\\-\\[(<].*\$)" +
            "|第\\s*[0-9０-９一二三四五六七八九十百千零〇两]+\\s*[章回节節卷部話话](?:\$|[\\s\\u3000.:：\\-].*\$)" +
            "|(?:프롤로그|에필로그|서장|종장|序章|終章|终章|プロローグ|エピローグ)(?:\$|[\\s.:\\-].*\$))"
    )

    private val WS_DOT_RX = Regex("[\\s.]+")

    /** Returns mark[] (real headings) together with looksLike[] (any heading-looking line). */
    private fun findHeadingLines(t: CharArray, lines: List<Line>): Pair<BooleanArray, BooleanArray> {
        val mark = BooleanArray(lines.size)
        val looksLike = BooleanArray(lines.size)
        for (i in lines.indices) {
            val ln = lines[i]
            if (ln.blank || ln.length > 90) continue
            val s = String(t, ln.start, ln.length).trim()
            if (s.length > 70 || s.endsWith(",") || s.endsWith(";")) continue
            val blankBefore = i == 0 || lines[i - 1].blank
            val asian = ASIAN_RX.matches(s)
            looksLike[i] = asian || LATIN_RX.matches(s)
            mark[i] = asian || (blankBefore && looksLike[i])
        }

        // Three or more headings in a row with no text between them is a printed
        // table of contents, not real chapters.
        val members = ArrayList<Int>()
        for (i in 0..lines.size) {
            if (i < lines.size && lines[i].blank) continue
            if (i < lines.size && looksLike[i]) {
                members.add(i)
                continue
            }
            if (members.size >= 3) {
                val last = members[members.size - 1]
                val key = key(t, lines[last])
                var lastIsReal = false
                for (m in 0 until members.size - 1) {
                    if (key(t, lines[members[m]]).startsWith(key)) {
                        lastIsReal = true
                        break
                    }
                }
                for (m in members) {
                    if (m != last || !lastIsReal) mark[m] = false
                }
            }
            members.clear()
        }
        return mark to looksLike
    }

    private fun key(t: CharArray, l: Line): String {
        return WS_DOT_RX.replace(String(t, l.start, l.length), "").uppercase(Locale.ROOT)
    }

    // ---------- encoding ----------

    private fun tryDecode(b: ByteArray, cs: Charset, max: Int): String? {
        val dec = cs.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val len = minOf(b.size, max)
        val out = CharBuffer.allocate(len + 32)
        return try {
            // flush only when the whole file is included, so a character cut at the sample edge is no error
            val whole = len >= b.size
            var cr = dec.decode(ByteBuffer.wrap(b, 0, len), out, whole)
            if (cr.isError) return null
            if (whole) {
                cr = dec.flush(out)
                if (cr.isError) return null
            }
            out.flip()
            out.toString()
        } catch (_: CharacterCodingException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun detectEncoding(b: ByteArray): Charset {
        if (b.size >= 3 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte() && b[2] == 0xBF.toByte()) return Charsets.UTF_8
        if (b.size >= 2 && b[0] == 0xFF.toByte() && b[1] == 0xFE.toByte()) return Charsets.UTF_16LE
        if (b.size >= 2 && b[0] == 0xFE.toByte() && b[1] == 0xFF.toByte()) return Charsets.UTF_16BE

        val sample = minOf(b.size, 200000)
        var zeroEven = 0
        var zeroOdd = 0
        var high = 0
        var highPaired = 0
        for (i in 0 until sample) {
            val v = b[i].toInt() and 0xFF
            if (v == 0) {
                if (i % 2 == 0) zeroEven++ else zeroOdd++
            }
            if (v >= 0x80) {
                high++
                val prevHigh = i > 0 && (b[i - 1].toInt() and 0xFF) >= 0x80
                val nextHigh = i + 1 < sample && (b[i + 1].toInt() and 0xFF) >= 0x80
                if (prevHigh || nextHigh) highPaired++
            }
        }
        if (zeroOdd > sample / 20 && zeroOdd > zeroEven * 4) return Charsets.UTF_16LE
        if (zeroEven > sample / 20 && zeroEven > zeroOdd * 4) return Charsets.UTF_16BE

        if (tryDecode(b, Charsets.UTF_8, Int.MAX_VALUE) != null) return Charsets.UTF_8

        if (highPaired > high * 0.8) {
            val sjis = shiftJis
            if (sjis != null) {
                val jp = tryDecode(b, sjis, sample)
                if (jp != null && share(jp) { it in '\u3041'..'\u30FE' } > 0.3) return sjis
            }
            val kr = cp949
            if (kr != null) {
                val korean = tryDecode(b, kr, sample)
                if (korean != null && share(korean) { it in '가'..'힣' } > 0.75) return kr
            }
            val cn = gbk
            if (cn != null) {
                val chinese = tryDecode(b, cn, sample)
                if (chinese != null && share(chinese) { it in '\u4E00'..'\u9FFF' } > 0.5) return cn
            }
        }
        // Fallback: UTF-8, with replacement characters for invalid bytes.
        return Charsets.UTF_8
    }

    private inline fun share(s: String, test: (Char) -> Boolean): Double {
        var total = 0
        var hit = 0
        for (c in s) {
            if (c.code < 0x80) continue
            total++
            if (test(c)) hit++
        }
        return if (total == 0) 0.0 else hit.toDouble() / total
    }

    private fun displayName(cs: Charset): String {
        return when {
            cs == Charsets.UTF_8 -> "UTF-8"
            cs == Charsets.UTF_16LE -> "UTF-16LE"
            cs == Charsets.UTF_16BE -> "UTF-16BE"
            cs == cp949 || cs.name().contains("949", ignoreCase = true) || cs.name().contains("EUC-KR", ignoreCase = true) -> "CP949"
            cs == shiftJis -> "SHIFT_JIS"
            cs == gbk || cs.name().contains("GB", ignoreCase = true) -> "GBK"
            else -> cs.name().uppercase(Locale.ROOT)
        }
    }

    private fun decode(bytes: ByteArray, codePage: Int): Pair<String, String> {
        if (codePage != 0) {
            val chosen = charsetForCodePage(codePage)
            if (chosen != null) return String(bytes, chosen) to displayName(chosen)
        }
        val cs = detectEncoding(bytes)
        return String(bytes, cs) to displayName(cs)
    }
}
