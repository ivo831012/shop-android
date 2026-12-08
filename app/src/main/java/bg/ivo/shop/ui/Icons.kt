package bg.ivo.shop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Линейни иконки (24×24, дебелина 2, заоблени краища). */
object Ic {
    private val cache = HashMap<String, ImageVector>()
    private fun c(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

    private val paths: Map<String, String> = mapOf(
        "pos" to "M7 3h10a3 3 0 013 3v12a3 3 0 01-3 3H7a3 3 0 01-3-3V6a3 3 0 013-3zM8 7h8M8 11h2M14 11h2M8 15h2M14 15h2",
        "box" to "M3 7.5L12 3l9 4.5v9L12 21l-9-4.5zM3 7.5l9 4.5 9-4.5M12 12v9",
        "chart" to "M4 20V4M4 20h16M8 16v-4M12 16V8M16 16v-6",
        "more" to c(5f, 12f, 1.3f) + c(12f, 12f, 1.3f) + c(19f, 12f, 1.3f),
        "scan" to "M4 8V5a1 1 0 011-1h3M16 4h3a1 1 0 011 1v3M20 16v3a1 1 0 01-1 1h-3M8 20H5a1 1 0 01-1-1v-3M8 8v8M11 8v8M14 8v8M17 8v8",
        "search" to c(11f, 11f, 7f) + "M20 20l-3.5-3.5",
        "user" to c(12f, 8f, 4f) + "M4 21c0-4 3.6-7 8-7s8 3 8 7",
        "users" to c(9f, 8f, 3.2f) + "M3 20c0-3.5 2.7-6 6-6s6 2.5 6 6M16 5a3 3 0 010 6M18 14c2 .6 3.5 2.8 3.5 6",
        "arrow" to "M5 12h14M13 6l6 6-6 6",
        "back" to "M19 12H5M11 6l-6 6 6 6",
        "sync" to "M20 12a8 8 0 01-14 5.3M4 12a8 8 0 0114-5.3M18 3v4h-4M6 21v-4h4",
        "plus" to "M12 5v14M5 12h14",
        "minus" to "M5 12h14",
        "close" to "M6 6l12 12M18 6L6 18",
        "check" to "M5 12.5l4.5 4.5L19 7",
        "trash" to "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6",
        "cash" to "M3 7h18v10H3zM6 7v10M18 7v10" + c(12f, 12f, 2.5f),
        "card" to "M5 5h14a2 2 0 012 2v10a2 2 0 01-2 2H5a2 2 0 01-2-2V7a2 2 0 012-2zM3 10h18M7 15h4",
        "cup" to "M5 8h11v6a5 5 0 01-5 5h-1a5 5 0 01-5-5zM16 10h1.5a2.5 2.5 0 010 5H16M8 3.5c0 1.5 1.5 1.5 1.5 3M12 3.5c0 1.5 1.5 1.5 1.5 3",
        "glass" to "M6 3h12l-1.5 17a1.5 1.5 0 01-1.5 1.3H9a1.5 1.5 0 01-1.5-1.3zM6.6 9h10.8",
        "bread" to "M5 19h14a2 2 0 002-2v-5a7 6 0 00-18 0v5a2 2 0 002 2zM9 10l1.5 3M13 9l1.5 3",
        "cake" to "M4 20h16v-7a2 2 0 00-2-2H6a2 2 0 00-2 2zM4 15c2 1.5 4 1.5 5.3 0 1.4 1.5 4 1.5 5.4 0 1.3 1.5 3.3 1.5 5.3 0M12 11V7M12 4.5v.5",
        "set" to "M4 6h16M4 12h16M4 18h10",
        "tag" to "M3 12V4h8l10 10-7 7zM7.5 8.5h.01",
        "truck" to "M3 6h11v10H3zM14 10h4l3 3v3h-7M7 19a2 2 0 100-4 2 2 0 000 4zM17 19a2 2 0 100-4 2 2 0 000 4z",
        "doc" to "M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6",
        "flame" to "M12 21c-4 0-6-3-6-6 0-4 4-6 4-10 3 2 6 5 6 9 1-1 1.5-2 1.5-3 1.5 1.5 2.5 3.5 2.5 5 0 3-3 5-8 5z",
        "warn" to "M12 3l10 18H2zM12 10v5M12 18h.01",
        "store" to "M4 9l1.5-5h13L20 9M4 9h16v11H4zM4 9a2.7 2.7 0 005.3 0 2.7 2.7 0 005.4 0 2.7 2.7 0 005.3 0M10 20v-5h4v5",
        "palette" to "M12 3a9 9 0 100 18c1 0 1.5-.8 1.5-1.6 0-1.3-1-1.6-1-2.6 0-1 .8-1.8 1.8-1.8H16a5 5 0 005-5c0-3.9-4-7-9-7z" + c(7.5f, 11.5f, 1f) + c(10.5f, 7.5f, 1f) + c(15f, 8f, 1f),
        "qr" to "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 14h2M14 18h2v2M18 18h2v2h-2",
        "download" to "M12 4v11M7 10l5 5 5-5M5 20h14",
        "logout" to "M15 4h3a2 2 0 012 2v12a2 2 0 01-2 2h-3M10 8l-4 4 4 4M6 12h10",
        "link" to "M10 14a4 4 0 005.7 0l3-3a4 4 0 00-5.7-5.7l-1 1M14 10a4 4 0 00-5.7 0l-3 3a4 4 0 005.7 5.7l1-1",
        "edit" to "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4",
        "chev" to "M9 6l6 6-6 6",
        "chevl" to "M15 6l-6 6 6 6",
        "receipt" to "M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6M9 16h3",
        "cloud" to "M7 18a5 5 0 01-.6-10A6 6 0 0118 9a4.5 4.5 0 01-1 9z",
        "cloudoff" to "M7 18a5 5 0 01-.6-10M9 6.4A6 6 0 0118 9a4.5 4.5 0 012.3 8M3 3l18 18",
        "key" to c(8f, 14f, 4f) + "M11 11l9-9M17 5l2 2M15 7l2 2",
        "bag" to "M5 8h14l-1.2 11a2 2 0 01-2 1.8H8.2a2 2 0 01-2-1.8zM9 8V7a3 3 0 016 0v1",
        "undo" to "M9 14L4 9l5-5M4 9h10a6 6 0 010 12h-3",
    )

    /** Разделя съкратения SVG запис (напр. „a3 3 0 013 3“) на ясни числа, за да го прочете Compose. */
    fun normalize(d: String): String {
        val out = StringBuilder()
        var i = 0
        var cmd = ' '
        var argIdx = 0
        fun readNumber(): String {
            val st = i
            if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
            var dot = false
            while (i < d.length) {
                val ch = d[i]
                if (ch.isDigit()) i++
                else if (ch == '.' && !dot) { dot = true; i++ }
                else if ((ch == 'e' || ch == 'E') && i + 1 < d.length && (d[i + 1].isDigit() || d[i + 1] == '-')) { i += 2; while (i < d.length && d[i].isDigit()) i++; break }
                else break
            }
            return d.substring(st, i)
        }
        while (i < d.length) {
            val ch = d[i]
            when {
                ch.isLetter() -> { cmd = ch; argIdx = 0; out.append(' ').append(ch); i++ }
                ch == ' ' || ch == ',' -> i++
                else -> {
                    val isFlag = (cmd == 'a' || cmd == 'A') && (argIdx % 7 == 3 || argIdx % 7 == 4)
                    val num = if (isFlag) { i++; ch.toString() } else readNumber()
                    if (num.isEmpty()) { i++; continue }
                    out.append(' ').append(num)
                    argIdx++
                }
            }
        }
        return out.toString().trim()
    }

    operator fun get(name: String): ImageVector = cache.getOrPut(name) {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(normalize(paths[name] ?: paths.getValue("box"))),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }

    /** Иконка за категория по името на иконата от уеб версията. */
    fun forCategory(icon: String?): String = when (icon) {
        "cup", "glass", "bread", "cake", "set", "box" -> icon
        else -> "tag"
    }
}

@Composable
fun Icon(name: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Image(Ic[name], contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = modifier.size(size))
}
