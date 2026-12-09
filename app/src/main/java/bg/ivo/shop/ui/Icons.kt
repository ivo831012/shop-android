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

/** Иконките на сайта (24×24, линия 1.7, заоблени краища). */
object Ic {
    private val cache = HashMap<String, ImageVector>()
    val CAT_ICONS = listOf("cup", "glass", "bottle", "wine", "bread", "cake", "pizza", "bowl", "leaf", "set", "box", "tag")

    private val paths: Map<String, String> = mapOf(
        "cup" to "M4 9h12v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V9ZM16 10.5h1.5a2.5 2.5 0 0 1 0 5H16M8 3.5v2.5M12 3.5v2.5",
        "glass" to "M6 3.5h12l-1.6 15.2a2 2 0 0 1-2 1.8H9.6a2 2 0 0 1-2-1.8L6 3.5ZM6.6 9h10.8",
        "bread" to "M4 15c0-5 3.6-9 8-9s8 4 8 9v2.5H4V15ZM9 7.5 10 17.5M15 7.5 14 17.5",
        "cake" to "M3.5 19.5h17v-7l-17-5v12ZM3.5 13.5h17M12 4.5v3",
        "set" to "M5.5 6h13a2 2 0 0 1 2 2v9a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-9a2 2 0 0 1 2 -2zM3.5 12h17M12 6v13",
        "box" to "M3.5 7.5 12 3.5l8.5 4v9L12 20.5l-8.5-4v-9ZM3.5 7.5 12 11.5l8.5-4M12 11.5v9",
        "bottle" to "M10 2.5h4M10.5 2.5v4L8 10v9.5a1.5 1.5 0 0 0 1.5 1.5h5a1.5 1.5 0 0 0 1.5-1.5V10l-2.5-3.5v-4M8 13h8",
        "wine" to "M7.5 3.5h9l-.5 5a4 4 0 0 1-8 0l-.5-5ZM12 12.5v8M8.5 20.5h7",
        "pizza" to "M12 21 3.5 5.5a17 17 0 0 1 17 0L12 21ZM9 9.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0M13 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "bowl" to "M3.5 11h17a8.5 8.5 0 0 1-17 0ZM8 20.5h8M9 7c0-1.5 1-1.5 1-3M14 7c0-1.5 1-1.5 1-3",
        "leaf" to "M5 19c0-9 5-14 15-14 0 10-5 15-14 15M5 19 13 11",
        "tag" to "M3.5 12.5V4.5a1 1 0 0 1 1-1h8l8 8-9 9-8-8ZM6.7 8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0",
        "pos" to "M4 7h16l-1.4 10.2a2 2 0 0 1-2 1.8H7.4a2 2 0 0 1-2-1.8L4 7ZM8.5 7V5.5a3.5 3.5 0 0 1 7 0V7",
        "stock" to "M3 9 12 4l9 5v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9ZM7 20v-7h10v7M7 16h10",
        "items" to "M5 3.5h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5zM15 3.5h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5zM5 13.5h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5zM15 13.5h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z",
        "chart" to "M4 20V10M10 20V4M16 20v-7M22 20H2",
        "users" to "M5.5 8a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0M2.5 20a6.5 6.5 0 0 1 13 0M16 4.5a3.5 3.5 0 0 1 0 7M18.5 20a6.5 6.5 0 0 0-2.5-5.1",
        "settings" to "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3h.1a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8v.1a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z",
        "barcode" to "M3 7V5a2 2 0 0 1 2-2h2M17 3h2a2 2 0 0 1 2 2v2M21 17v2a2 2 0 0 1-2 2h-2M7 21H5a2 2 0 0 1-2-2v-2M7 8v8M10 8v8M13 8v8M16 8v8",
        "search" to "M4.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0M20 20l-4.2-4.2",
        "plus" to "M12 5v14M5 12h14",
        "minus" to "M5 12h14",
        "x" to "M6 6l12 12M18 6 6 18",
        "check" to "M4.5 12.5l5 5 10-11",
        "trash" to "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3",
        "cash" to "M4.5 6h15a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-15a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2zM9.4 12a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0M6 9.5v5M18 9.5v5",
        "card" to "M5 5h14a2.5 2.5 0 0 1 2.5 2.5v9a2.5 2.5 0 0 1 -2.5 2.5h-14a2.5 2.5 0 0 1 -2.5 -2.5v-9a2.5 2.5 0 0 1 2.5 -2.5zM2.5 10h19M6.5 15h4",
        "table" to "M3 8h18M5 8v11M19 8v11M3 8l2-3h14l2 3",
        "doc" to "M6 3h9l3 3v15H6zM9 10h6M9 14h6M9 18h3",
        "logout" to "M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3M10 16l-4-4 4-4M6 12h11",
        "image" to "M5.5 4.5h13a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2zM7.2 10a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0M4 18l5-5 4 4 2.5-2.5L20 19",
        "clock" to "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M12 7.5V12l3 2",
        "alert" to "M12 4 2.5 20h19L12 4ZM12 10v4.5M12 17.2v.3",
        "park" to "M6 4h12v16l-6-4-6 4V4Z",
        "back" to "M15 5l-7 7 7 7",
        "printer" to "M7 8V3.5h10V8M7 17H4.5V9.5a1.5 1.5 0 0 1 1.5-1.5h12a1.5 1.5 0 0 1 1.5 1.5V17H17M7 14h10v6.5H7z",
        "undo" to "M9 14 4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11",
        "wifioff" to "M2 2l20 20M8.5 16.5a5 5 0 0 1 7 0M5 12.9a10 10 0 0 1 5.2-2.8M19 12.9a10 10 0 0 0-2.3-1.6M2 8.8a15 15 0 0 1 4.2-2.7M22 8.8A15 15 0 0 0 11 5M12 20h.01",
        "qr" to "M4 4h6v6H4zM1 4l 4h6v6h-6zM4 1l4h6v6H4zM14 1l4h2v2h-2zM18 1l4h2M14 1l8h2v2M18 1l8h2v2h-2",
        "download" to "M1 2l 4v11M7 1l0l5 5 5-5M5 2l0h14",
        "sync" to "M20 1l2a8 8 0 0 1-14 5.3M4 1l2a8 8 0 0 1 14-5.3M1 8l 3v4h-4M6 2l1v-4h4",
        "key" to "M4 1l4a4 4 0 1 0 8 0a4 4 0 1 0-8 0M11 1l1l9-9M1 7l 5l2 2M1 5l 7l2 2",
        "link" to "M10 1l4a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 1l0a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1",
        "camera" to "M4 8h3l2-3h6l2 3h3a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1zM8.5 1l3a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0",
        "chev" to "M9 5l7 7-7 7",
        "cloud" to "M7 1l8a5 5 0 0 1-.6-10A6 6 0 0 1 18 9a4.5 4.5 0 0 1-1 9z",
        "calendar" to "M5 5h14a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zM4 1l0h16M8 3v4M1 6l 3v4",
        "send" to "M21 3 3 10.5l7 2.5 2.5 7zM21 3 10 13",
        "up" to "M5 1l5l7-7 7 7",
        "down" to "M5 9l7 7 7-7",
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

    fun vector(name: String, stroke: Float = 1.7f): ImageVector = cache.getOrPut("$name/$stroke") {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(normalize(paths[name] ?: paths.getValue("box"))),
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()
    }
}

@Composable
fun Icon(name: String, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier, stroke: Float = 1.7f) {
    Image(Ic.vector(name, stroke), contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = modifier.size(size))
}
