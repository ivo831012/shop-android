package bg.ivo.shop.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import bg.ivo.shop.R

/** Цветовете на уеб версията (визия „Приглушен“): каменна основа, земни категории, тъмносин акцент. */
object C {
    val bg = Color(0xFFF6F6F3)
    val panel = Color(0xFFECEBE6)
    val card = Color(0xFFFBFBF9)
    val ink = Color(0xFF1C1E23)
    val mute = Color(0xFF6A6D74)
    val faint = Color(0xFF9A9CA2)
    val line = Color(0xFFDDDCD5)
    val soft = Color(0xFFE4E3DC)
    val acc = Color(0xFF1E3554)
    val accInk = Color.White
    val accSoft = Color(0xFFDBE3EE)
    val ok = Color(0xFF2F7A55)
    val okSoft = Color(0xFFDCEBE1)
    val warn = Color(0xFFB8561F)
    val warnSoft = Color(0xFFF3E1D3)
    val bad = Color(0xFFB73A3A)
    val badSoft = Color(0xFFF3DCDC)
    val scrim = Color(0x521C1E23)
    val pop = Color(0x471C1E23)

    val cats = linkedMapOf(
        "latte" to Color(0xFFD8C9B5), "sage" to Color(0xFFC6D3C0), "wheat" to Color(0xFFE0D2A9), "rose" to Color(0xFFDFC3BE),
        "slate" to Color(0xFFC2CEDB), "stone" to Color(0xFFD6D4CC), "clay" to Color(0xFFE1BFA4), "moss" to Color(0xFFB9C6A2),
        "plum" to Color(0xFFD2C1D3), "sky" to Color(0xFFBFD6D9),
    )
    fun cat(name: String?) = cats[name] ?: cats.getValue("stone")
}

// Статични шрифтове (изрязани от променливите в билда), както на сайта: Onest, Golos Text, IBM Plex Mono.
val Disp = FontFamily(Font(R.font.onest_600, FontWeight(600)), Font(R.font.onest_700, FontWeight(700)))
val Body = FontFamily(Font(R.font.golos_400, FontWeight(400)), Font(R.font.golos_500, FontWeight(500)), Font(R.font.golos_600, FontWeight(600)), Font(R.font.golos_700, FontWeight(700)))
val Mono = FontFamily(Font(R.font.plex_400, FontWeight(400)), Font(R.font.plex_500, FontWeight(500)), Font(R.font.plex_600, FontWeight(600)))

object Type {
    val h1 = TextStyle(fontFamily = Disp, fontWeight = FontWeight(600), fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.24).sp)
    val h2 = TextStyle(fontFamily = Disp, fontWeight = FontWeight(600), fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.19).sp)
    val h3 = TextStyle(fontFamily = Disp, fontWeight = FontWeight(600), fontSize = 15.sp, lineHeight = 20.sp)
    val tile = TextStyle(fontFamily = Disp, fontWeight = FontWeight(600), fontSize = 14.5.sp, lineHeight = 18.sp)
    val body = TextStyle(fontFamily = Body, fontWeight = FontWeight(400), fontSize = 14.sp, lineHeight = 20.sp)
    val bodyB = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 14.sp, lineHeight = 20.sp)
    val sub = TextStyle(fontFamily = Body, fontWeight = FontWeight(400), fontSize = 13.sp, lineHeight = 18.sp)
    val small = TextStyle(fontFamily = Body, fontWeight = FontWeight(400), fontSize = 12.sp, lineHeight = 16.sp)
    val label = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 11.5.sp, lineHeight = 15.sp, letterSpacing = 0.6.sp)
    val btn = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 14.sp, lineHeight = 18.sp)
    val num = TextStyle(fontFamily = Mono, fontWeight = FontWeight(500), fontSize = 14.sp, lineHeight = 18.sp)
    val numB = TextStyle(fontFamily = Mono, fontWeight = FontWeight(600), fontSize = 14.sp, lineHeight = 18.sp)
    val kpi = TextStyle(fontFamily = Mono, fontWeight = FontWeight(500), fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.48).sp)
    val big = TextStyle(fontFamily = Mono, fontWeight = FontWeight(500), fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.8).sp)
}

/** Изключва анимациите на появяване (за снимките на екраните). */
object Motion { var on = true }
