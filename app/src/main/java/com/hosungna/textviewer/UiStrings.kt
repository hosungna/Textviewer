package com.hosungna.textviewer

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Every visible UI label, loaded from Android string resources once for the chosen language.
 * The in-app Language setting (System / English / 한국어) rebuilds this object immediately,
 * without restarting the activity, so labels switch with no flicker.
 */
class UiStrings(private val c: Context) {
    val appName = c.getString(R.string.app_name)
    val welcomeTitle = c.getString(R.string.welcome_title)
    val welcomeSubtitle = c.getString(R.string.welcome_subtitle)
    val welcomeOpen = c.getString(R.string.welcome_open)
    val continueReading = c.getString(R.string.continue_reading)

    val actionOpen = c.getString(R.string.action_open)
    val cdContents = c.getString(R.string.cd_contents)
    val cdSearch = c.getString(R.string.cd_search)
    val cdBookmarkAdd = c.getString(R.string.cd_bookmark_add)
    val cdBookmarkRemove = c.getString(R.string.cd_bookmark_remove)
    val cdSettings = c.getString(R.string.cd_settings)

    val cdPrevPage = c.getString(R.string.cd_prev_page)
    val cdNextPage = c.getString(R.string.cd_next_page)
    val layingOutPages = c.getString(R.string.laying_out_pages)

    val tabContents = c.getString(R.string.tab_contents)
    val tabBookmarks = c.getString(R.string.tab_bookmarks)
    val tabRecent = c.getString(R.string.tab_recent)
    val emptyRecent = c.getString(R.string.empty_recent)
    val emptyNoBook = c.getString(R.string.empty_no_book)
    val emptyBookmarks = c.getString(R.string.empty_bookmarks)
    val emptyContents = c.getString(R.string.empty_contents)

    val searchHint = c.getString(R.string.search_hint)
    val searchNoMatches = c.getString(R.string.search_no_matches)
    val cdSearchPrev = c.getString(R.string.cd_search_prev)
    val cdSearchNext = c.getString(R.string.cd_search_next)
    val cdSearchClose = c.getString(R.string.cd_search_close)

    val settingsTitle = c.getString(R.string.settings_title)
    val pageColor = c.getString(R.string.page_color)
    val themePaper = c.getString(R.string.theme_paper)
    val themeSepia = c.getString(R.string.theme_sepia)
    val themeGreen = c.getString(R.string.theme_green)
    val themeNight = c.getString(R.string.theme_night)
    val textSize = c.getString(R.string.text_size)
    val cdSizeDown = c.getString(R.string.cd_size_down)
    val cdSizeUp = c.getString(R.string.cd_size_up)
    val lineSpacing = c.getString(R.string.line_spacing)
    val font = c.getString(R.string.font)
    val fontSerif = c.getString(R.string.font_serif)
    val fontSans = c.getString(R.string.font_sans)
    val fontMono = c.getString(R.string.font_mono)
    val options = c.getString(R.string.options)
    val twoPagesOn = c.getString(R.string.two_pages_on)
    val twoPagesOff = c.getString(R.string.two_pages_off)
    val animateOn = c.getString(R.string.animate_on)
    val animateOff = c.getString(R.string.animate_off)
    val joinAuto = c.getString(R.string.join_auto)
    val joinOn = c.getString(R.string.join_on)
    val joinOff = c.getString(R.string.join_off)
    val cdJoinHint = c.getString(R.string.cd_join_hint)
    val cdEncodingHint = c.getString(R.string.cd_encoding_hint)
    val language = c.getString(R.string.language)
    val langSystem = c.getString(R.string.lang_system)
    val langEnglish = c.getString(R.string.lang_english)
    val langKorean = c.getString(R.string.lang_korean)

    val msgCantOpenTitle = c.getString(R.string.msg_cant_open_title)
    val msgEmptyTitle = c.getString(R.string.msg_empty_title)
    val msgEmpty = c.getString(R.string.msg_empty)
    val ok = c.getString(R.string.ok)

    fun pageOf(which: String, count: Int, pct: Int) = c.getString(R.string.page_of, which, count, pct)
    fun pageOfPending(which: String, count: Int) = c.getString(R.string.page_of_pending, which, count)
    fun pageOnly(page: Int) = c.getString(R.string.page_only, page)
    fun recentProgress(pct: Int) = c.getString(R.string.recent_progress, pct)
    fun searchCount(current: Int, total: Int) = c.getString(R.string.search_count, current, total)
    fun encodingValue(name: String) = c.getString(R.string.encoding_value, name)
    fun msgCantOpen(detail: String) = c.getString(R.string.msg_cant_open, detail)
    fun msgReadError(detail: String) = c.getString(R.string.msg_read_error, detail)

    fun themeName(id: String) = when (id) {
        "Sepia" -> themeSepia
        "Green" -> themeGreen
        "Night" -> themeNight
        else -> themePaper
    }

    fun fontName(id: String) = when (id) {
        "Sans" -> fontSans
        "Monospace" -> fontMono
        else -> fontSerif
    }

    fun encodingLabel(codePage: Int) = when (codePage) {
        65001 -> c.getString(R.string.enc_utf8)
        1200 -> c.getString(R.string.enc_utf16le)
        1201 -> c.getString(R.string.enc_utf16be)
        949 -> c.getString(R.string.enc_cp949)
        932 -> c.getString(R.string.enc_sjis)
        936 -> c.getString(R.string.enc_gbk)
        else -> c.getString(R.string.enc_auto)
    }

    val encodingChoices: List<Pair<Int, String>>
        get() = listOf(
            0 to c.getString(R.string.enc_auto),
            65001 to c.getString(R.string.enc_utf8),
            1200 to c.getString(R.string.enc_utf16le),
            1201 to c.getString(R.string.enc_utf16be),
            949 to c.getString(R.string.enc_cp949),
            932 to c.getString(R.string.enc_sjis),
            936 to c.getString(R.string.enc_gbk)
        )

    fun languageLabel(pref: String) = when (pref) {
        "en" -> langEnglish
        "ko" -> langKorean
        else -> langSystem
    }
}

/** Builds the label set for the chosen app language ("system", "en" or "ko"). */
fun uiStrings(context: Context, language: String): UiStrings {
    val locale = when (language) {
        "en" -> Locale.ENGLISH
        "ko" -> Locale.KOREAN
        else -> null
    }
    if (locale == null) return UiStrings(context)
    return try {
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        UiStrings(context.createConfigurationContext(config))
    } catch (_: Exception) {
        UiStrings(context)
    }
}
