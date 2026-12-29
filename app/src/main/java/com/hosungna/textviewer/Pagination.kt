package com.hosungna.textviewer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** Everything that decides where page breaks fall (port of LayoutSpec in PageLayout.cs). */
class LayoutSpec(
    val text: String,
    val headings: Set<Int>,
    val pageWidthPx: Int,
    val pageHeightPx: Int,
    val marginX: Float,
    val marginTop: Float,
    val textWidthPx: Int,
    val textHeightPx: Int,
    val fontSizeSp: Float,
    val spacing: Float,
    val fontFamily: FontFamily,
    val bodyLineHeightPx: Float
)

/**
 * One paragraph's lines that appear on one page. The paragraph is always measured in full so
 * justification and line breaks match everywhere; only lines [firstLine, lineEnd) are drawn.
 */
data class PageFragment(
    val paraStart: Int,
    val paraEnd: Int,
    val heading: Boolean,
    val firstLine: Int,
    val lineEnd: Int,
    val top: Float
)

class BookPage(val start: Int, val fragments: List<PageFragment>)

class PagedBook(val spec: LayoutSpec, val pages: List<BookPage>)

fun paragraphStyle(spec: LayoutSpec, heading: Boolean, indentFirst: Boolean): TextStyle {
    return if (heading) {
        val headSize = spec.fontSizeSp * 1.35f
        val headLine = headSize * maxOf(1.35f, spec.spacing * 0.9f)
        TextStyle(
            fontSize = headSize.sp,
            fontFamily = spec.fontFamily,
            fontWeight = FontWeight.Bold,
            lineHeight = headLine.sp,
            textAlign = TextAlign.Center
        )
    } else {
        TextStyle(
            fontSize = spec.fontSizeSp.sp,
            fontFamily = spec.fontFamily,
            lineHeight = (spec.fontSizeSp * spec.spacing).sp,
            textAlign = TextAlign.Justify,
            textIndent = if (indentFirst) TextIndent(firstLine = (spec.fontSizeSp * 1.5f).sp) else TextIndent.None
        )
    }
}

/**
 * Lays out the whole book page by page, following PageLayout.Layout() from BookReader:
 * chapters open on a fresh page, blank lines add a 0.6 line gap, headings add a 0.8 line gap
 * below, and a line that does not fit starts the next page.
 */
suspend fun paginate(spec: LayoutSpec, measurer: TextMeasurer): PagedBook {
    val text = spec.text
    val end = text.length
    val pages = ArrayList<BookPage>()
    var curStart = BookParser.skipBlank(text, 0)
    if (curStart >= end) return PagedBook(spec, pages)

    var frags = ArrayList<PageFragment>()
    var lines = 0
    var y = 0f
    var gap = false
    var pos = curStart
    var work = 0
    val maxWidth = Constraints(maxWidth = spec.textWidthPx)

    while (pos < end) {
        if ((work++ and 31) == 0) coroutineContext.ensureActive()
        val paraStart = if (pos == 0) 0 else text.lastIndexOf('\n', pos - 1) + 1
        var paraEnd = text.indexOf('\n', pos)
        if (paraEnd < 0) paraEnd = end

        if (BookParser.isBlank(text, pos, paraEnd)) {
            if (lines > 0 && !gap) {
                y += spec.bodyLineHeightPx * 0.6f
                gap = true
            }
            pos = minOf(paraEnd + 1, end)
            continue
        }
        gap = false

        val heading = spec.headings.contains(paraStart)
        if (heading && pos == paraStart) {
            if (lines > 0) {
                // chapters open on a fresh page
                pages.add(BookPage(curStart, frags))
                curStart = paraStart
                frags = ArrayList()
                lines = 0
                y = 0f
                gap = false
            }
            y = spec.textHeightPx * 0.1f
        }

        val indentFirst = !heading && !BookParser.isWs(text[paraStart])
        val style = paragraphStyle(spec, heading, indentFirst)
        val paraText = text.substring(paraStart, paraEnd)
        val layout = measurer.measure(
            text = paraText,
            style = style,
            overflow = TextOverflow.Clip,
            softWrap = true,
            maxLines = Int.MAX_VALUE,
            constraints = maxWidth
        )

        val base = pos - paraStart
        var lineIdx = if (base <= 0) 0 else layout.getLineForOffset(base)
        var fragStart = -1
        var fragTop = 0f
        while (lineIdx < layout.lineCount) {
            val lineHeightPx = layout.getLineBottom(lineIdx) - layout.getLineTop(lineIdx)
            if (lines > 0 && y + lineHeightPx > spec.textHeightPx + 0.5f) {
                if (fragStart >= 0) {
                    frags.add(PageFragment(paraStart, paraEnd, heading, fragStart, lineIdx, fragTop))
                    fragStart = -1
                }
                pages.add(BookPage(curStart, frags))
                curStart = paraStart + layout.getLineStart(lineIdx)
                frags = ArrayList()
                lines = 0
                y = 0f
                gap = false
                continue
            }
            if (fragStart < 0) {
                fragStart = lineIdx
                fragTop = y
            }
            y += lineHeightPx
            lines++
            lineIdx++
        }
        if (fragStart >= 0) {
            frags.add(PageFragment(paraStart, paraEnd, heading, fragStart, lineIdx, fragTop))
        }

        if (heading) {
            y += spec.bodyLineHeightPx * 0.8f
            gap = true
        }
        pos = minOf(paraEnd + 1, end)
    }
    if (frags.isNotEmpty()) pages.add(BookPage(curStart, frags))
    return PagedBook(spec, pages)
}

/** Builds a paragraph's text with background highlights for search matches. */
fun buildParagraphText(
    spec: LayoutSpec,
    frag: PageFragment,
    matches: List<Int>,
    queryLength: Int,
    currentMatch: Int,
    matchColor: Color,
    currentColor: Color
): AnnotatedString {
    val raw = spec.text.substring(frag.paraStart, frag.paraEnd)
    if (queryLength <= 0 || matches.isEmpty()) return AnnotatedString(raw)

    // binary search for the first match that could touch this paragraph
    var lo = 0
    var hi = matches.size
    while (lo < hi) {
        val mid = (lo + hi) / 2
        if (matches[mid] + queryLength <= frag.paraStart) lo = mid + 1 else hi = mid
    }
    if (lo >= matches.size || matches[lo] >= frag.paraEnd) return AnnotatedString(raw)

    return buildAnnotatedString {
        append(raw)
        var i = lo
        while (i < matches.size && matches[i] < frag.paraEnd) {
            val m = matches[i]
            val a = maxOf(m, frag.paraStart) - frag.paraStart
            val b = minOf(m + queryLength, frag.paraEnd) - frag.paraStart
            if (b > a) {
                addStyle(
                    SpanStyle(background = if (i == currentMatch) currentColor else matchColor),
                    start = a,
                    end = b
                )
            }
            i++
        }
    }
}
