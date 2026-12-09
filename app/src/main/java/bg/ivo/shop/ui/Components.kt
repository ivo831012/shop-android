package bg.ivo.shop.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.material3.Text as M3Text

val R6 = RoundedCornerShape(6.dp)
val R8 = RoundedCornerShape(8.dp)
val R10 = RoundedCornerShape(10.dp)
val R12 = RoundedCornerShape(12.dp)
val R16 = RoundedCornerShape(16.dp)
val Pill = RoundedCornerShape(50)
private val Ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

// ---------------- формати (като lib/format.js) ----------------
private fun group(intPart: String) = intPart.reversed().chunked(3).joinToString(" ").reversed()
fun money(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.2f", if (v.isNaN()) 0.0 else v)
    val neg = s.startsWith("-") && s != "-0.00"
    val parts = s.removePrefix("-").split('.')
    return (if (neg) "-" else "") + group(parts[0]) + "," + parts[1]
}
fun eur(v: Double) = money(v) + " €"
fun qtyStr(v: Double): String {
    if (v == Math.floor(v) && !v.isInfinite()) return (if (v < 0) "-" else "") + group(Math.abs(v.toLong()).toString())
    return String.format(java.util.Locale.US, "%.3f", v).trimEnd('0').trimEnd('.').replace('.', ',')
}
fun dec(v: Double) = if (v == Math.floor(v) && !v.isInfinite()) v.toLong().toString() else String.format(java.util.Locale.US, "%.4f", v).trimEnd('0').trimEnd('.').replace('.', ',')
fun parseNum(s: String) = s.replace(" ", "").replace(" ", "").replace(',', '.').toDoubleOrNull() ?: 0.0
fun initials(name: String) = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }

// ---------------- текст ----------------
@Composable
fun T(text: String, style: TextStyle = Type.body, color: Color = C.ink, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, align: TextAlign? = null) {
    M3Text(text, style = style, color = color, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align)
}

/** Етикет над поле: малки главни букви, както на сайта. */
@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = C.mute) = T(text.uppercase(), Type.label, color, modifier)

// ---------------- натискане ----------------
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, scaleTo: Float = 0.98f): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && enabled) scaleTo else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// ---------------- бутони ----------------
enum class BtnKind { Default, Pri, Ghost, Danger }

@Composable
fun Btn(
    text: String?, onClick: () -> Unit, modifier: Modifier = Modifier, kind: BtnKind = BtnKind.Default, icon: String? = null,
    enabled: Boolean = true, big: Boolean = false, small: Boolean = false, trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val (bg, fg) = when (kind) {
        BtnKind.Default -> C.soft to C.ink
        BtnKind.Pri -> C.acc to C.accInk
        BtnKind.Ghost -> Color.Transparent to C.ink
        BtnKind.Danger -> C.badSoft to C.bad
    }
    val h = when { big -> 54.dp; small -> 34.dp; else -> 42.dp }
    val style = when { big -> Type.btn.copy(fontSize = Type.btn.fontSize * 1.14f); small -> Type.btn.copy(fontSize = Type.btn.fontSize * 0.93f); else -> Type.btn }
    Row(
        modifier.heightIn(min = h).clip(if (big) R10 else R8).background(if (enabled) bg else bg.copy(alpha = bg.alpha * 0.4f)).pressable(onClick, enabled)
            .padding(horizontal = if (text == null) 10.dp else if (small) 12.dp else if (big) 20.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        val c = if (enabled) fg else fg.copy(alpha = 0.4f)
        if (icon != null) Icon(icon, c, if (small) 16.dp else 18.dp)
        if (icon != null && text != null) Spacer(Modifier.width(8.dp))
        if (text != null) T(text, style, c, maxLines = 1)
        trailing?.invoke(this)
    }
}

@Composable
fun IconBtn(icon: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = C.ink, bg: Color = Color.Transparent, size: Dp = 40.dp, iconSize: Dp = 20.dp, enabled: Boolean = true) {
    Box(modifier.size(size).clip(R8).background(bg).pressable(onClick, enabled, 0.92f), contentAlignment = Alignment.Center) {
        Icon(icon, if (enabled) tint else tint.copy(alpha = 0.35f), iconSize)
    }
}

// ---------------- повърхности ----------------
@Composable
fun Card(modifier: Modifier = Modifier, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(R12).background(C.card).border(1.dp, C.line, R12).padding(padding), content = content)
}

@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        T(text, Type.h3, C.ink, Modifier.weight(1f))
        trailing()
    }
}

/** Заглавие на страница: голямо заглавие, сиво подзаглавие, бутони под тях. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PageHead(title: String, sub: String? = null, onBack: (() -> Unit)? = null, actions: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) { IconBtn("back", onBack, size = 38.dp); Spacer(Modifier.width(6.dp)) }
            Column(Modifier.weight(1f)) {
                T(title, Type.h1)
                if (sub != null) T(sub, Type.sub, C.mute, Modifier.padding(top = 2.dp))
            }
        }
        if (actions != null) androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) { actions() }
    }
}

/** Цялата страница: скрол, отстъпи като на сайта. */
@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp), content = content)
}

@Composable
fun Kpi(label: String, value: String, modifier: Modifier = Modifier, note: String? = null, valueColor: Color = C.ink) {
    Column(modifier.clip(R12).background(C.card).border(1.dp, C.line, R12).padding(16.dp)) {
        Label(label)
        T(value, Type.kpi, valueColor, Modifier.padding(top = 6.dp), maxLines = 1)
        if (note != null) T(note, Type.sub, C.mute)
    }
}

/** Решетка от 2 колони с еднаква височина на реда. */
@Composable
fun Grid2(items: List<@Composable (Modifier) -> Unit>, modifier: Modifier = Modifier, gap: Dp = 12.dp) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ---------------- полета ----------------
@Composable
fun Input(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false, numeric: Boolean = false, enabled: Boolean = true, textStyle: TextStyle? = null, leading: String? = null,
    trailing: (@Composable () -> Unit)? = null, singleLine: Boolean = true, bg: Color = C.card, minHeight: Dp = 44.dp, border: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val bc by animateColorAsState(if (focused) C.acc else if (border) C.line else Color.Transparent, label = "in")
    val base = textStyle ?: if (numeric) Type.num.copy(fontSize = Type.body.fontSize) else Type.body
    val style = base.copy(color = if (enabled) C.ink else C.mute, textAlign = if (numeric) TextAlign.End else TextAlign.Start)
    Row(
        modifier.heightIn(min = minHeight).clip(R8).background(if (enabled) (if (focused) C.card else bg) else C.panel)
            .border(1.dp, bc, R8)
            .padding(start = if (leading != null) 12.dp else 12.dp, end = if (trailing != null) 4.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { Icon(leading, C.mute, 18.dp); Spacer(Modifier.width(10.dp)) }
        Box(Modifier.weight(1f).padding(vertical = 10.dp), contentAlignment = if (numeric) Alignment.CenterEnd else Alignment.CenterStart) {
            if (value.isEmpty() && placeholder.isNotEmpty()) T(placeholder, style.copy(color = C.faint), Modifier.fillMaxWidth(), maxLines = 1, align = if (numeric) TextAlign.End else TextAlign.Start)
            BasicTextField(
                value, onChange, enabled = enabled, singleLine = singleLine, textStyle = style, cursorBrush = SolidColor(C.acc),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun Field(label: String, modifier: Modifier = Modifier, hint: String? = null, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label(label)
        content()
        if (hint != null) T(hint, Type.small, C.faint)
    }
}

/** Падащо меню като <select> на сайта. */
@Composable
fun Select(value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(R8).background(if (enabled) C.card else C.panel).border(1.dp, C.line, R8)
                .pressable({ open = true }, enabled, 0.99f).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(options.firstOrNull { it.first == value }?.second ?: "", Type.body, if (enabled) C.ink else C.mute, Modifier.weight(1f), maxLines = 1)
            Icon("down", C.mute, 16.dp)
        }
        androidx.compose.material3.DropdownMenu(open, { open = false }, Modifier.background(C.card)) {
            options.forEach { (k, l) ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { T(l, if (k == value) Type.bodyB else Type.body, if (k == value) C.acc else C.ink) },
                    onClick = { onChange(k); open = false },
                )
            }
        }
    }
}

/** Сегментиран избор (seg на сайта). */
@Composable
fun Seg(options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, bg: Color = C.soft, disabled: Set<String> = emptySet()) {
    Row(modifier.fillMaxWidth().clip(R8).background(bg).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEach { (k, l) ->
            val on = k == value
            val c by animateColorAsState(if (on) C.acc else Color.Transparent, label = "seg")
            Box(
                Modifier.weight(1f).heightIn(min = 34.dp).clip(R6).background(c).pressable({ if (k !in disabled) onChange(k) }, k !in disabled, 0.97f)
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) { T(l, Type.btn.copy(fontSize = Type.btn.fontSize * 0.93f), if (on) C.accInk else if (k in disabled) C.faint else C.mute, maxLines = 1) }
        }
    }
}

/** Чип на категория (chip на сайта): точка с цвета и брой. */
@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dot: Color? = null, count: String? = null) {
    val bg by animateColorAsState(if (on) C.acc else C.panel, label = "chip")
    Row(
        modifier.clip(R8).background(bg).pressable(onClick, scaleTo = 0.96f).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (dot != null) Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(dot))
        T(text, Type.btn.copy(fontSize = Type.btn.fontSize * 0.965f), if (on) C.accInk else C.ink, maxLines = 1)
        if (count != null) T(count, Type.body.copy(fontWeight = FontWeight(500), fontSize = Type.body.fontSize * 0.965f), if (on) C.accInk.copy(alpha = 0.65f) else C.mute, maxLines = 1)
    }
}

enum class PillKind { Plain, Ok, Warn, Bad, Acc }

@Composable
fun PillTag(text: String, kind: PillKind = PillKind.Plain, modifier: Modifier = Modifier) {
    val (bg, fg) = when (kind) {
        PillKind.Plain -> C.soft to C.mute
        PillKind.Ok -> C.okSoft to C.ok
        PillKind.Warn -> C.warnSoft to C.warn
        PillKind.Bad -> C.badSoft to C.bad
        PillKind.Acc -> C.accSoft to C.acc
    }
    Box(modifier.clip(Pill).background(bg).padding(horizontal = 9.dp, vertical = 3.dp)) { T(text, Type.small.copy(fontWeight = FontWeight(600)), fg, maxLines = 1) }
}

@Composable
fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val x by animateDpAsState(if (checked) 19.dp else 3.dp, label = "tg")
    val bg by animateColorAsState(if (checked) C.acc else C.line, label = "tgb")
    Row(modifier.pressable({ if (enabled) onChange(!checked) }, enabled, 0.99f).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 38.dp, height = 22.dp).clip(Pill).background(if (enabled) bg else C.soft)) {
            Box(Modifier.offset(x = x, y = 3.dp).size(16.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(Color.White))
        }
        Spacer(Modifier.width(10.dp))
        T(label, Type.body, if (enabled) C.ink else C.faint)
    }
}

/** Раздели с подчертаване (tabs на сайта). */
@Composable
fun Tabs(options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(C.line))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (k, l) ->
                val on = k == value
                Column(Modifier.width(IntrinsicSize.Max).pressable({ onChange(k) }, scaleTo = 0.97f)) {
                    T(l, Type.bodyB, if (on) C.ink else C.mute, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), maxLines = 1)
                    Box(Modifier.height(2.dp).fillMaxWidth().background(if (on) C.acc else Color.Transparent))
                }
            }
        }
    }
}

// ---------------- снимки на артикули ----------------
private val imageCache = HashMap<String, ImageBitmap?>()
fun dataImage(uri: String?): ImageBitmap? {
    if (uri.isNullOrEmpty() || !uri.startsWith("data:")) return null
    return imageCache.getOrPut(uri) {
        runCatching {
            val bytes = Base64.decode(uri.substringAfter(","), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
fun Thumb(color: String?, icon: String?, image: String? = null, size: Dp = 38.dp, shape: Shape = R8, bg: Color? = null) {
    Box(Modifier.size(size).clip(shape).background(bg ?: C.cat(color)), contentAlignment = Alignment.Center) {
        val img = dataImage(image)
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(icon ?: "box", C.ink.copy(alpha = 0.75f), size * 0.5f)
    }
}

@Composable
fun Empty(icon: String, title: String, text: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, C.faint, 36.dp)
        Spacer(Modifier.height(8.dp))
        T(title, Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 1.07f), C.ink, align = TextAlign.Center)
        if (text != null) T(text, Type.body, C.mute, Modifier.padding(top = 2.dp), align = TextAlign.Center)
    }
}

@Composable
fun Meter(ratio: Float, modifier: Modifier = Modifier, color: Color = C.acc) {
    val r by animateFloatAsState(ratio.coerceIn(0f, 1f), tween(500), label = "meter")
    Box(modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.soft)) {
        Box(Modifier.fillMaxWidth(r).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
    }
}

/** Ред „етикет — стойност“ в карта. */
@Composable
fun KV(left: String, right: String, modifier: Modifier = Modifier, leftColor: Color = C.ink, rightStyle: TextStyle = Type.num, rightColor: Color = C.ink) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        T(left, Type.body, leftColor, Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        T(right, rightStyle, rightColor, maxLines = 1)
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = C.soft) = Box(modifier.fillMaxWidth().height(1.dp).background(color))

// ---------------- прозорци ----------------
/** Прозорец в средата (modal на сайта). */
@Composable
fun Modal(
    visible: Boolean, title: String, onClose: () -> Unit, footer: (@Composable RowScope.() -> Unit)? = null, closeable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.activity.compose.BackHandler(visible) { onClose() }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(150)), exit = fadeOut(tween(120))) {
            Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null) { onClose() })
        }
        AnimatedVisibility(
            visible, Modifier.align(Alignment.Center),
            enter = fadeIn(tween(200)) + slideInVertically(tween(200, easing = Ease)) { it / 20 } + scaleIn(initialScale = 0.98f), exit = fadeOut(tween(120)),
        ) {
            Column(
                Modifier.statusBarsPadding().navigationBarsPadding().imePadding().padding(16.dp).widthIn(max = 520.dp).fillMaxWidth()
                    .shadow(24.dp, R16, ambientColor = C.pop, spotColor = C.pop).clip(R16).background(C.card)
                    .clickable(remember { MutableInteractionSource() }, null) {},
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(title, Type.h2, C.ink, Modifier.weight(1f))
                    if (closeable) IconBtn("x", onClose)
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
                )
                if (footer != null) {
                    Divider()
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically, content = footer,
                    )
                }
            }
        }
    }
}

/** Лист отдолу (количката на телефона). */
@Composable
fun Sheet(visible: Boolean, onClose: () -> Unit, bg: Color = C.panel, content: @Composable ColumnScope.() -> Unit) {
    androidx.activity.compose.BackHandler(visible) { onClose() }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
            Box(Modifier.fillMaxSize().background(C.scrim.copy(alpha = 0.3f)).clickable(remember { MutableInteractionSource() }, null) { onClose() })
        }
        AnimatedVisibility(
            visible, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(300, easing = Ease)) { it }, exit = slideOutVertically(tween(250)) { it },
        ) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.88f).shadow(24.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), ambientColor = C.pop, spotColor = C.pop)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(bg)
                    .clickable(remember { MutableInteractionSource() }, null) {}.navigationBarsPadding().imePadding(),
                content = content,
            )
        }
    }
}

/** Страница отдясно (drawer на сайта) — за редакторите. */
@Composable
fun Drawer(visible: Boolean, title: String, onClose: () -> Unit, footer: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    androidx.activity.compose.BackHandler(visible) { onClose() }
    AnimatedVisibility(
        visible, enter = slideInHorizontally(tween(250, easing = Ease)) { it / 6 } + fadeIn(tween(200)),
        exit = slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(150)),
    ) {
        Column(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}.statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                T(title, Type.h2, C.ink, Modifier.weight(1f), maxLines = 1)
                IconBtn("x", onClose)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
            )
            if (footer != null) {
                Divider()
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = footer)
            }
        }
    }
}

// ---------------- известия ----------------
object Toasts {
    data class Item(val id: Long, val text: String, val err: Boolean)
    val items = mutableStateListOf<Item>()
    fun show(text: String, err: Boolean = false) {
        items.add(Item(System.nanoTime(), text, err))
        while (items.size > 3) items.removeAt(0)
    }
}
fun toast(text: String, err: Boolean = false) = Toasts.show(text, err)

@Composable
fun BoxScope.ToastHost() {
    Column(
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Toasts.items.forEach { t ->
            key(t.id) {
                LaunchedEffect(t.id) { delay(if (t.err) 4200 else 2600); Toasts.items.remove(t) }
                var shown by remember { mutableStateOf(!Motion.on) }
                LaunchedEffect(Unit) { shown = true }
                AnimatedVisibility(shown, enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 2 }) {
                    Row(
                        Modifier.shadow(18.dp, R12, ambientColor = C.pop, spotColor = C.pop).clip(R12).background(C.ink).padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(if (t.err) C.bad else C.ok), contentAlignment = Alignment.Center) {
                            Icon(if (t.err) "x" else "check", Color.White, 13.dp, stroke = 2.6f)
                        }
                        T(t.text, Type.body.copy(fontWeight = FontWeight(500)), Color.White)
                    }
                }
            }
        }
    }
}

/** Появяване: издигане и избледняване, едно след друго. */
@Composable
fun Rise(index: Int = 0, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(!Motion.on) }
    LaunchedEffect(Unit) { shown = true }
    AnimatedVisibility(shown, enter = fadeIn(tween(220, delayMillis = index.coerceAtMost(10) * 30)) + slideInVertically(tween(220, delayMillis = index.coerceAtMost(10) * 30)) { it / 10 }) {
        content()
    }
}

// ---------------- дати ----------------
private val SQL_UTC = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
private fun parseSql(s: String?): java.util.Date? = s?.takeIf { it.length >= 19 }?.let { runCatching { SQL_UTC.parse(it.take(19)) }.getOrNull() }
/** Час по местно време от „yyyy-MM-dd HH:mm:ss“ (UTC), както fmtTime на сайта. */
fun fmtTime(s: String?): String = parseSql(s)?.let { java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(it) } ?: ""
/** Дата „9.12.2026 г.“ — от „yyyy-MM-dd“ или от UTC време. */
fun fmtDate(s: String?): String {
    if (s.isNullOrEmpty()) return ""
    val d = if (s.length == 10) runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(s) }.getOrNull() else parseSql(s)
    return d?.let { java.text.SimpleDateFormat("d.MM.yyyy 'г.'", java.util.Locale.US).format(it) } ?: s
}
