package com.suho.kmmonnx.supertonic

class TextProcessor(private val indexer: IntArray) {

    companion object {
        private val HANGUL_SYLLABLE_RANGE = 0xAC00..0xD7A3

        private val EMOJI_RANGES = listOf(
            0x1F600..0x1F64F, 0x1F300..0x1F5FF, 0x1F680..0x1F6FF,
            0x1F700..0x1F77F, 0x1F780..0x1F7FF, 0x1F800..0x1F8FF,
            0x1F900..0x1F9FF, 0x1FA00..0x1FA6F, 0x1FA70..0x1FAFF,
            0x2600..0x26FF, 0x2700..0x27BF, 0x1F1E6..0x1F1FF,
        )

        private val SYMBOL_REPLACEMENTS = mapOf(
            '\u2013' to "-", '\u2011' to "-", '\u2014' to "-",
            '\u00AF' to " ", '_' to " ",
            '\u201C' to "\"", '\u201D' to "\"",
            '\u2018' to "'", '\u2019' to "'",
            '\u00B4' to "'", '`' to "'",
            '[' to " ", ']' to " ", '|' to " ", '/' to " ",
            '#' to " ", '\u2192' to " ", '\u2190' to " ",
        )

        private val ABBREVIATION_REPLACEMENTS = mapOf(
            "@" to " at ",
            "e.g.," to "for example, ",
            "i.e.," to "that is, ",
        )

        private val DIACRITICS = setOf(
            '\u0302', '\u0303', '\u0304', '\u0305', '\u0306', '\u0307', '\u0308',
            '\u030A', '\u030B', '\u030C', '\u0327', '\u0328', '\u0329', '\u032A',
            '\u032B', '\u032C', '\u032D', '\u032E', '\u032F',
        )

        private val SPECIAL_SYMBOLS = setOf('\u2665', '\u2606', '\u2661', '\u00A9', '\\')

        private val ENDING_PUNCTUATION = setOf(
            '.', '!', '?', ';', ':', ',', '\'', '"', '\'', ')', ']', '}',
            '\u2026', '\u3002', '\u300D', '\u300F', '\u3011', '\u3009',
            '\u300B', '\u203A', '\u00BB',
        )

        fun fromJson(json: String): TextProcessor {
            val indexer = parseIntArray(json)
            return TextProcessor(indexer)
        }

        private fun parseIntArray(json: String): IntArray {
            val numbers = mutableListOf<Int>()
            var i = 0
            val len = json.length
            while (i < len) {
                val c = json[i]
                if (c == '-' || c.isDigit()) {
                    val start = i
                    i++
                    while (i < len && json[i].isDigit()) i++
                    numbers.add(json.substring(start, i).toInt())
                } else {
                    i++
                }
            }
            return numbers.toIntArray()
        }
    }

    fun processText(text: String, lang: String): Pair<LongArray, FloatArray> {
        val preprocessed = preprocessText(text, lang)
        val ids = mutableListOf<Long>()
        for (ch in preprocessed) {
            val cp = ch.code
            val mapped = if (cp in indexer.indices) indexer[cp] else -1
            if (mapped >= 0) ids.add(mapped.toLong())
        }
        val textIds = ids.toLongArray()
        val textMask = FloatArray(textIds.size) { 1.0f }
        return textIds to textMask
    }

    private fun preprocessText(text: String, lang: String?): String {
        var t = text
        t = removeEmojis(t)
        t = normalizeSymbols(t)
        t = removeDiacriticsAndSpecialChars(t)
        t = expandAbbreviations(t)
        t = fixPunctuationSpacing(t)
        t = removeDuplicateQuotes(t)
        t = cleanWhitespace(t)
        t = addPeriodIfNeeded(t)
        t = decomposeHangul(t)
        if (lang != null) t = "<$lang>$t</$lang>"
        return t
    }

    private fun removeEmojis(text: String): String {
        val sb = StringBuilder()
        for (char in text) {
            val cp = char.code
            val isEmoji = EMOJI_RANGES.any { cp in it }
            if (!isEmoji) sb.append(char)
        }
        return sb.toString()
    }

    private fun normalizeSymbols(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            val replacement = SYMBOL_REPLACEMENTS[c]
            if (replacement != null) sb.append(replacement) else sb.append(c)
        }
        return sb.toString()
    }

    private fun removeDiacriticsAndSpecialChars(text: String): String {
        val sb = StringBuilder()
        for (c in text) {
            if (c !in DIACRITICS && c !in SPECIAL_SYMBOLS) sb.append(c)
        }
        return sb.toString()
    }

    private fun expandAbbreviations(text: String): String {
        var t = text
        for ((k, v) in ABBREVIATION_REPLACEMENTS) t = t.replace(k, v)
        return t
    }

    private fun fixPunctuationSpacing(text: String): String {
        var t = text
        t = t.replace(" ,", ",")
        t = t.replace(" .", ".")
        t = t.replace(" !", "!")
        t = t.replace(" ?", "?")
        t = t.replace(" ;", ";")
        t = t.replace(" :", ":")
        t = t.replace(" '", "'")
        return t
    }

    private fun removeDuplicateQuotes(text: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            sb.append(c)
            if (c == '"' || c == '\'' || c == '`') {
                while (i + 1 < text.length && text[i + 1] == c) i++
            }
            i++
        }
        return sb.toString()
    }

    private fun cleanWhitespace(text: String): String {
        return text.trim().replace(Regex("\\s+"), " ")
    }

    private fun addPeriodIfNeeded(text: String): String {
        if (text.isEmpty()) return text
        return if (text.last() in ENDING_PUNCTUATION) text else "$text."
    }

    private fun decomposeHangul(text: String): String {
        val sb = StringBuilder(text.length * 3)
        for (ch in text) {
            val cp = ch.code
            if (cp in HANGUL_SYLLABLE_RANGE) {
                val si = cp - 0xAC00
                sb.append((0x1100 + si / (21 * 28)).toChar())
                sb.append((0x1161 + (si % (21 * 28)) / 28).toChar())
                val trailing = si % 28
                if (trailing > 0) sb.append((0x11A7 + trailing).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
