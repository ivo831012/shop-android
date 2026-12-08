@file:OptIn(ExperimentalTextApi::class)

package bg.ivo.shop.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import bg.ivo.shop.R

@Immutable
data class Palette(
    val id: String,
    val title: String,
    val bg: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryText: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,
    val header: Color,
    val onHeader: Color,
    val accent: Color,
    val onAccent: Color,
    val fab: Color,
    val onFab: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val shadow: Color,
    /** Пастелните цветове на категориите (както в уеб версията), или null — тогава плочките са в primarySoft. */
    val categoryTint: Boolean,
)

object Palettes {
    /** Оригиналните цветове на „Каса и склад“: тъмносиньо върху топло бяло. */
    val original = Palette(
        id = "original", title = "Оригинална",
        bg = Color(0xFFF6F6F3), surface = Color(0xFFFFFFFF), surfaceSoft = Color(0xFFECEBE6),
        ink = Color(0xFF1C1E23), inkMuted = Color(0xFF6A6D74), line = Color(0xFFDDDCD5),
        primary = Color(0xFF1E3554), onPrimary = Color.White, primaryText = Color(0xFF1E3554),
        primarySoft = Color(0xFFDBE3EE), onPrimarySoft = Color(0xFF1E3554),
        header = Color(0xFF1E3554), onHeader = Color.White,
        accent = Color(0xFFB8561F), onAccent = Color.White,
        fab = Color(0xFF1E3554), onFab = Color.White,
        success = Color(0xFF2F7A55), successSoft = Color(0xFFDCEBE1),
        danger = Color(0xFFB73A3A), dangerSoft = Color(0xFFF3DCDC),
        shadow = Color(0x1F1C1E23), categoryTint = true,
    )

    /** Мента — от „Стилът на Иво“ (вариант Б). */
    val mint = Palette(
        id = "mint", title = "Мента",
        bg = Color(0xFFF7FBF9), surface = Color(0xFFFFFFFF), surfaceSoft = Color(0xFFEEF6F3),
        ink = Color(0xFF173B35), inkMuted = Color(0xFF4F6E68), line = Color(0xFFDDEBE6),
        primary = Color(0xFF1B8069), onPrimary = Color.White, primaryText = Color(0xFF177060),
        primarySoft = Color(0xFFDDF3EC), onPrimarySoft = Color(0xFF145F4F),
        header = Color(0xFFCDEDE5), onHeader = Color(0xFF173B35),
        accent = Color(0xFFF08A6E), onAccent = Color(0xFF4A1A0C),
        fab = Color(0xFFF08A6E), onFab = Color(0xFF4A1A0C),
        success = Color(0xFF17784B), successSoft = Color(0xFFDDF3EC),
        danger = Color(0xFFCC3640), dangerSoft = Color(0xFFFBE3E4),
        shadow = Color(0x17173B35), categoryTint = false,
    )

    val all = listOf(original, mint)
    fun of(id: String) = all.firstOrNull { it.id == id } ?: original
}

/** Пастелните цветове на категориите от уеб версията. */
val CategoryColors = mapOf(
    "latte" to Color(0xFFD8C9B5), "sage" to Color(0xFFC6D3C0), "wheat" to Color(0xFFE0D2A9), "rose" to Color(0xFFDFC3BE),
    "slate" to Color(0xFFC2CEDB), "stone" to Color(0xFFD6D4CC), "clay" to Color(0xFFE1BFA4), "moss" to Color(0xFFB9C6A2),
    "plum" to Color(0xFFD2C1D3), "sky" to Color(0xFFBFD6D9),
)

val LocalPalette = staticCompositionLocalOf { Palettes.original }

// Статични шрифтове (изрязани от променливите в билда), за да е всяко тегло точно.
val Display = FontFamily(Font(R.font.onest_600, FontWeight(600)), Font(R.font.onest_700, FontWeight(700)), Font(R.font.onest_800, FontWeight(800)))
val Body = FontFamily(Font(R.font.golos_400, FontWeight(400)), Font(R.font.golos_500, FontWeight(500)), Font(R.font.golos_600, FontWeight(600)), Font(R.font.golos_700, FontWeight(700)))

/** Изключва анимациите на появяване (за снимките на екраните). */
object Motion { var on = true }

object Type {
    val display = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp)
    val title = TextStyle(fontFamily = Display, fontWeight = FontWeight(700), fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp)
    val number = TextStyle(fontFamily = Display, fontWeight = FontWeight(700), fontSize = 24.sp, lineHeight = 28.sp)
    val heading = TextStyle(fontFamily = Display, fontWeight = FontWeight(600), fontSize = 17.sp, lineHeight = 23.sp)
    val body = TextStyle(fontFamily = Body, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 21.sp)
    val button = TextStyle(fontFamily = Body, fontWeight = FontWeight(700), fontSize = 15.sp, lineHeight = 20.sp)
    val label = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 13.sp, lineHeight = 18.sp)
    val caption = TextStyle(fontFamily = Body, fontWeight = FontWeight(500), fontSize = 12.sp, lineHeight = 16.sp)
}
