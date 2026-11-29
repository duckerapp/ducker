package com.github.kr328.clash.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.github.kr328.clash.common.util.formatBytes
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

/** Одно форматирование на приложение и службу — лежит в `common`. */
@Composable
fun formatBytes(value: Long): String = LocalContext.current.formatBytes(value)

/**
 * Дата без хвоста «г.»: русский длинный формат дописывает его литералом, и в карточке
 * подписки он занимает место, ничего не сообщая. Шаблон правим, а не строку: в других
 * языках этого литерала просто нет, и формат остаётся системным.
 */
@Composable
fun formatDate(millis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = DateFormat.getDateInstance(DateFormat.LONG, locale)

    val trimmed = (format as? SimpleDateFormat)
        ?.takeIf { "'г'." in it.toPattern() }
        ?.let { SimpleDateFormat(it.toPattern().replace("'г'.", "").trim(), locale) }

    return (trimmed ?: format).format(Date(millis))
}

@Composable
fun formatPercent(fraction: Float): String = NumberFormat.getPercentInstance(
    LocalConfiguration.current.locales[0],
).format(fraction.toDouble())

/** A count in the app's language: Persian and Arabic have their own digits. A bare `"$n"` is always Latin. */
@Composable
fun formatCount(value: Int): String = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(value)

/**
 * A name from the provider or the person, kept in its own direction inside the line by invisible isolate marks. In a
 * right-to-left language «[VLESS] Germany» showed as «Germany [VLESS]» and «US-1 (fast)!» as «!US-1 (fast)»; a
 * Persian name in a left-to-right one ran from the wrong end. For display only: searches and choices use the bare name.
 */
fun String.isolated(): String = if (isEmpty()) this else "\u2068$this\u2069"

/**
 * A name that opens with an emoji, split into the emoji and the rest: «🦆 Утка в инвизе» to «🦆» and «Утка в инвизе».
 * Null when it opens with anything else, or is the emoji alone. The emoji is one whole cluster: a flag's two letters,
 * a skin tone, a variation selector or a joined family stay with it.
 */
internal fun leadingEmoji(name: String): Pair<String, String>? {
    val text = name.trimStart()
    if (text.isEmpty() || !isEmojiBase(text.codePointAt(0))) return null
    var end = Character.charCount(text.codePointAt(0))
    // A flag is two regional indicators.
    if (isRegionalIndicator(text.codePointAt(0)) && end < text.length && isRegionalIndicator(text.codePointAt(end))) {
        end += Character.charCount(text.codePointAt(end))
    }
    while (end < text.length) {
        val next = text.codePointAt(end)
        end += when {
            next == 0xFE0F || next == 0x20E3 || next in 0x1F3FB..0x1F3FF || next in 0xE0020..0xE007F -> Character.charCount(next)
            next == 0x200D && end + 1 < text.length -> 1 + Character.charCount(text.codePointAt(end + 1))
            else -> break
        }
    }
    val rest = text.substring(end).trimStart()
    return if (rest.isEmpty()) null else text.substring(0, end) to rest
}

private fun isRegionalIndicator(cp: Int) = cp in 0x1F1E6..0x1F1FF

/** Pictographs that draw as emoji by default; digits, # and * do only with a keycap, and are left as text. */
private fun isEmojiBase(cp: Int) = cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
    cp == 0x231A || cp == 0x231B || cp in 0x23E9..0x23FA
