package bg.ivo.shop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text as M3Text

val R10 = RoundedCornerShape(10.dp)
val R14 = RoundedCornerShape(14.dp)
val R18 = RoundedCornerShape(18.dp)
val R22 = RoundedCornerShape(22.dp)
val R28 = RoundedCornerShape(28.dp)
val Pill = RoundedCornerShape(50)

@Composable
fun T(text: String, style: TextStyle = Type.body, color: Color = LocalPalette.current.ink, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, align: androidx.compose.ui.text.style.TextAlign? = null) {
    M3Text(text, style = style, color = color, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align)
}

/** Натискане: свиване до 97% с пружина. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, scaleTo: Float = 0.97f): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scaleTo else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun Card(modifier: Modifier = Modifier, padding: Dp = 16.dp, shape: Shape = R22, color: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.shadow(10.dp, shape, ambientColor = p.shadow, spotColor = p.shadow).clip(shape).background(color ?: p.surface).padding(padding),
        content = content,
    )
}

enum class BtnKind { Primary, Soft, Ghost, Danger, Surface }

@Composable
fun Btn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: BtnKind = BtnKind.Primary, icon: String? = null, enabled: Boolean = true, height: Dp = 52.dp) {
    val p = LocalPalette.current
    val (bg, fg) = when (kind) {
        BtnKind.Primary -> p.primary to p.onPrimary
        BtnKind.Soft -> p.primarySoft to p.onPrimarySoft
        BtnKind.Ghost -> Color.Transparent to p.primaryText
        BtnKind.Danger -> p.dangerSoft to p.danger
        BtnKind.Surface -> p.surface to p.ink
    }
    Row(
        modifier.height(height).clip(Pill).background(if (enabled) bg else p.surfaceSoft).pressable(onClick, enabled).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, if (enabled) fg else p.inkMuted, 20.dp); Spacer(Modifier.width(8.dp)) }
        T(text, Type.button, if (enabled) fg else p.inkMuted, maxLines = 1)
    }
}

@Composable
fun IconBtn(icon: String, onClick: () -> Unit, bg: Color, fg: Color, size: Dp = 44.dp, iconSize: Dp = 20.dp, shape: Shape = CircleShape, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(shape).background(bg).pressable(onClick, scaleTo = 0.9f), contentAlignment = Alignment.Center) { Icon(icon, fg, iconSize) }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val bg by androidx.compose.animation.animateColorAsState(if (selected) p.primary else p.surface, label = "chipBg")
    val fg by androidx.compose.animation.animateColorAsState(if (selected) p.onPrimary else p.ink, label = "chipFg")
    val bd by androidx.compose.animation.animateColorAsState(if (selected) p.primary else p.line, label = "chipBd")
    Box(
        modifier.pressable(onClick).heightIn(min = 40.dp).clip(Pill).background(bg).border(1.dp, bd, Pill).padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { T(text, Type.label, fg, maxLines = 1) }
}

@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(Pill).background(p.accent).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        T(text, Type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(800)), p.onAccent, maxLines = 1)
    }
}

@Composable
fun Field(
    label: String?, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false, trailing: (@Composable () -> Unit)? = null, singleLine: Boolean = true,
) {
    val p = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) T(label, Type.label, p.inkMuted, Modifier.padding(start = 4.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(R18).background(p.surface)
                .border(1.5.dp, if (focused) p.primary else p.line, R18).padding(start = 16.dp, end = if (trailing != null) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) T(placeholder, Type.body, p.inkMuted, maxLines = 1)
                BasicTextField(
                    value, onChange, singleLine = singleLine, textStyle = Type.body.copy(color = p.ink), cursorBrush = SolidColor(p.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                    visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
            }
            trailing?.invoke()
        }
    }
}

/** Горната шапка със заоблено дъно. */
@Composable
fun Header(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, bottomPad: Dp = 46.dp, actions: @Composable RowScope.() -> Unit = {}) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(p.header)
            .statusBarsPadding().padding(start = if (onBack != null) 8.dp else 20.dp, end = 16.dp, top = 14.dp, bottom = bottomPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) { IconBtn("back", onBack, Color.Transparent, p.onHeader); Spacer(Modifier.width(4.dp)) }
        Column(Modifier.weight(1f)) {
            if (subtitle != null) T(subtitle, Type.label, p.onHeader.copy(alpha = 0.85f), maxLines = 1)
            T(title, Type.title, p.onHeader, maxLines = 1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    T(text, Type.heading, LocalPalette.current.ink, modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp))
}

/** Ред от списък: плочка с иконка, заглавие, подзаглавие, нещо отдясно. */
@Composable
fun ListRow(
    title: String, subtitle: String? = null, icon: String? = null, tileBg: Color? = null, tileFg: Color? = null,
    onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().shadow(4.dp, R18, ambientColor = p.shadow, spotColor = p.shadow).clip(R18).background(p.surface)
            .then(if (onClick != null) Modifier.pressable(onClick, scaleTo = 0.985f) else Modifier).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(42.dp).clip(R14).background(tileBg ?: p.primarySoft), contentAlignment = Alignment.Center) { Icon(icon, tileFg ?: p.onPrimarySoft, 20.dp) }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            T(title, Type.button, p.ink, maxLines = 1)
            if (subtitle != null) T(subtitle, Type.caption, p.inkMuted, maxLines = 2)
        }
        trailing()
    }
}

/** Появяване: издигане с 8px и избледняване, едно след друго. */
@Composable
fun Rise(index: Int = 0, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(!Motion.on) }
    LaunchedEffect(Unit) { shown = true }
    AnimatedVisibility(shown, enter = fadeIn(tween(260, delayMillis = (index.coerceAtMost(10)) * 40)) + slideInVertically(tween(260, delayMillis = index.coerceAtMost(10) * 40)) { it / 8 }) {
        content()
    }
}

@Composable
fun Empty(icon: String, title: String, text: String) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(p.primarySoft), contentAlignment = Alignment.Center) { Icon(icon, p.onPrimarySoft, 28.dp) }
        T(title, Type.heading, p.ink, align = androidx.compose.ui.text.style.TextAlign.Center)
        T(text, Type.body, p.inkMuted, align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

val ScreenPad = PaddingValues(horizontal = 16.dp)

fun eur(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.2f", v).replace('.', ',')
    val (a, b) = s.split(',').let { it[0] to it[1] }
    val neg = a.startsWith("-")
    val digits = a.removePrefix("-").reversed().chunked(3).joinToString(" ").reversed()
    return (if (neg) "-" else "") + digits + "," + b + " €"
}

fun qtyStr(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else String.format(java.util.Locale.US, "%.3f", v).trimEnd('0').trimEnd('.').replace('.', ',')
