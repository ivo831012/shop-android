@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package bg.ivo.shop.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.d
import bg.ivo.shop.data.localDate
import bg.ivo.shop.data.str
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.CategoryColors
import bg.ivo.shop.ui.Chip
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Ic
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.Pill
import bg.ivo.shop.ui.R14
import bg.ivo.shop.ui.R18
import bg.ivo.shop.ui.R22
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

fun todayLabel(): String {
    val s = SimpleDateFormat("EEEE, d MMMM", Locale("bg")).format(Date())
    return s.replaceFirstChar { it.uppercase() }
}

@Composable
fun PosScreen(nav: Nav, cart: Cart, onScan: () -> Unit, initialSheet: Boolean = false) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val v = app.version
    val cats = remember(v) { app.read { it.categories() } ?: emptyList() }
    val prods = remember(v) { app.read { c -> c.products("p.active = 1 AND p.sellable = 1 AND p.on_pos = 1") } ?: emptyList() }
    val company = remember(v) { app.read { it.settings()["company_name"] } ?: "" }
    val catById = remember(cats) { cats.associateBy { it.str("id") } }
    var cat by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var sheet by remember { mutableStateOf(initialSheet) }
    var done by remember { mutableStateOf<Pair<Double, Double?>?>(null) }

    val visibleCats = remember(cats, prods) { cats.filter { c -> prods.any { it.str("category_id") == c.str("id") } } }
    val list = remember(prods, cat, q) {
        val qq = q.trim().lowercase()
        prods.filter { pr ->
            (cat == null || pr.str("category_id") == cat) &&
                (qq.isEmpty() || pr.str("name").lowercase().contains(qq) || pr.str("barcode") == qq || pr.str("code").lowercase() == qq)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            bg.ivo.shop.ui.Header("Каса", "${todayLabel()} · ${company.ifEmpty { "Каса и склад" }}") {
                if (app.config?.mode == "github") SyncChip()
                IconBtn("user", { app.logout() }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
            }
            // търсене
            Row(
                Modifier.padding(horizontal = 16.dp).offset(y = (-30).dp).fillMaxWidth()
                    .shadow(12.dp, R22, ambientColor = p.shadow, spotColor = p.shadow).clip(R22).background(p.surface).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon("search", p.inkMuted, 20.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (q.isEmpty()) T("Търси артикул или код", Type.body, p.inkMuted, maxLines = 1)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = Type.body.copy(color = p.ink), cursorBrush = SolidColor(p.primary), modifier = Modifier.fillMaxWidth())
                }
                if (q.isNotEmpty()) IconBtn("close", { q = "" }, Color.Transparent, p.inkMuted, 40.dp, 18.dp)
                IconBtn("scan", onScan, p.primarySoft, p.onPrimarySoft, 44.dp, 22.dp, R14)
            }
            Column(Modifier.offset(y = (-18).dp).weight(1f)) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip("Всички", cat == null, { cat = null }) }
                    items(visibleCats, key = { it.str("id") }) { c -> Chip(c.str("name"), cat == c.str("id"), { cat = if (cat == c.str("id")) null else c.str("id") }) }
                }
                if (list.isEmpty()) {
                    if (prods.isEmpty()) Empty("tag", "Още няма артикули", "Добави ги от Още → Артикули. Само стоките за продажба се показват тук.")
                    else Empty("search", "Нищо не намерих", "Пробвай с друга дума или сканирай баркода.")
                } else LazyVerticalGrid(
                    GridCells.Adaptive(104.dp), Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (cart.lines.isNotEmpty()) 96.dp else 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(list, key = { _, it -> it.str("id") }) { i, pr ->
                        ProductTile(pr, catById[pr.str("category_id")], cart.qtyOf(pr.str("id")), i) { cart.add(pr) }
                    }
                }
            }
        }

        // лентата с количката
        AnimatedVisibility(
            cart.lines.isNotEmpty(), Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.7f)) { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth()
                    .shadow(16.dp, R22, ambientColor = p.shadow, spotColor = p.shadow).clip(R22).background(p.primary)
                    .pressable({ sheet = true }, scaleTo = 0.985f).padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    T("${qtyStr(cart.count)} ${if (cart.count == 1.0) "артикул" else "артикула"}", Type.caption, p.onPrimary.copy(alpha = 0.85f))
                    T(eur(cart.total), Type.number, p.onPrimary)
                }
                Row(
                    Modifier.height(48.dp).clip(Pill).background(p.surface).padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    T("Плащане", Type.button, p.ink)
                    Icon("arrow", p.ink, 18.dp)
                }
            }
        }

        BottomSheet(sheet, { sheet = false }) {
            CheckoutSheet(cart, onClose = { sheet = false }, onPaid = { total, change -> sheet = false; done = total to change })
        }

        PaidOverlay(done) { done = null }
    }
}

@Composable
private fun ProductTile(pr: DbRow, cat: DbRow?, inCart: Double, index: Int, onClick: () -> Unit) {
    val p = LocalPalette.current
    val tint = if (p.categoryTint) CategoryColors[cat?.str("color")] ?: p.primarySoft else p.primarySoft
    val fg = if (p.categoryTint) p.ink else p.onPrimarySoft
    val bump = remember { Animatable(1f) }
    LaunchedEffect(inCart) { if (inCart > 0) { bump.snapTo(0.92f); bump.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) } }
    val appear = remember { Animatable(if (bg.ivo.shop.ui.Motion.on) 0f else 1f) }
    LaunchedEffect(Unit) { delay((index.coerceAtMost(12) * 25).toLong()); appear.animateTo(1f, tween(260)) }
    Box(
        Modifier.graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 24f; scaleX = bump.value; scaleY = bump.value }
            .then(
                if (inCart > 0) Modifier.shadow(8.dp, R18, ambientColor = p.shadow, spotColor = p.shadow).clip(R18).background(p.surface).border(2.dp, p.primary, R18)
                else Modifier.shadow(5.dp, R18, ambientColor = p.shadow, spotColor = p.shadow).clip(R18).background(p.surface)
            )
            .pressable(onClick, scaleTo = 0.94f).heightIn(min = 120.dp).padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(44.dp).clip(R14).background(tint), contentAlignment = Alignment.Center) {
                Icon(Ic.forCategory(cat?.str("icon")), fg, 22.dp)
            }
            T(pr.str("name"), Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), p.ink, maxLines = 2, align = TextAlign.Center)
            T(eur(pr.d("price")), Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(800)), p.primaryText)
        }
        if (inCart > 0) bg.ivo.shop.ui.Badge(qtyStr(inCart), Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-4).dp))
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.CheckoutSheet(cart: Cart, onClose: () -> Unit, onPaid: (Double, Double?) -> Unit) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var pay by remember { mutableStateOf("cash") }
    var given by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val total = cart.total
    val givenNum = given.replace(',', '.').toDoubleOrNull()
    val change = if (pay == "cash" && givenNum != null) bg.ivo.shop.data.money(givenNum - total) else null

    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        T("Сметка", Type.title, p.ink, Modifier.weight(1f))
        Btn("Изчисти", { cart.clear(); onClose() }, kind = BtnKind.Ghost, icon = "trash", height = 40.dp)
    }
    LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(cart.lines, key = { it.productId }) { l ->
            Row(Modifier.fillMaxWidth().clip(R18).background(p.surface).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(l.name, Type.button, p.ink, maxLines = 1)
                    T("${eur(l.price)} × ${qtyStr(l.qty)} = ${eur(l.price * l.qty)}", Type.caption, p.inkMuted)
                }
                IconBtn(if (l.qty <= 1) "trash" else "minus", { cart.set(l.productId, l.qty - 1) }, p.surfaceSoft, p.ink, 38.dp, 18.dp)
                T(qtyStr(l.qty), Type.button, p.ink, Modifier.width(34.dp), align = TextAlign.Center)
                IconBtn("plus", { cart.set(l.productId, l.qty + 1) }, p.primarySoft, p.onPrimarySoft, 38.dp, 18.dp)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.Bottom) {
        T("Общо", Type.heading, p.inkMuted, Modifier.weight(1f))
        T(eur(total), Type.display, p.ink)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PayOption("В брой", "cash", pay == "cash", Modifier.weight(1f)) { pay = "cash" }
        PayOption("С карта", "card", pay == "card", Modifier.weight(1f)) { pay = "card" }
    }
    AnimatedVisibility(pay == "cash") {
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                bg.ivo.shop.ui.Field(null, given, { s -> if (s.all { it.isDigit() || it == ',' || it == '.' }) given = s }, Modifier.weight(1f),
                    placeholder = "Дадена сума", keyboard = androidx.compose.ui.text.input.KeyboardType.Decimal)
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    T("Ресто", Type.caption, p.inkMuted)
                    T(if (change == null) "—" else eur(change), Type.number, if (change != null && change < 0) p.danger else p.success)
                }
            }
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val opts = listOf(total) + listOf(5.0, 10.0, 20.0, 50.0, 100.0).filter { it > total }.take(4)
                opts.distinct().forEach { a -> Chip(if (a == total) "Точно" else eur(a), givenNum == a, { given = if (a == total) String.format(Locale.US, "%.2f", a) else qtyStr(a) }) }
            }
        }
    }
    if (err.isNotEmpty()) T(err, Type.label, p.danger, Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(14.dp))
    Btn(if (busy) "Записвам…" else "Плати ${eur(total)}", {
        if (busy) return@Btn
        if (pay == "cash" && change != null && change < 0) { err = "Дадената сума е по-малка от сметката"; return@Btn }
        busy = true; err = ""
        val lines = JSONArray(cart.lines.map { JSONObject().put("product_id", it.productId).put("name", it.name).put("qty", it.qty).put("price", it.price).put("vat_group", it.vat) })
        val body = JSONObject().put("uid", UUID.randomUUID().toString()).put("kind", "here").put("lines", lines).put("payment", pay)
            .put("tendered", if (pay == "cash" && givenNum != null) givenNum else JSONObject.NULL)
        scope.launch {
            runCatching { app.act("POST", "/orders/pay", body) }
                .onSuccess { cart.clear(); onPaid(total, change) }
                .onFailure { err = it.message ?: "Грешка" }
            busy = false
        }
    }, Modifier.fillMaxWidth(), icon = if (pay == "cash") "cash" else "card", enabled = !busy && cart.lines.isNotEmpty(), height = 56.dp)
}

@Composable
private fun PayOption(label: String, icon: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier.height(56.dp).clip(R18).background(if (on) p.primarySoft else p.surface).border(if (on) 2.dp else 1.dp, if (on) p.primary else p.line, R18)
            .pressable(onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, if (on) p.onPrimarySoft else p.inkMuted, 22.dp)
        Spacer(Modifier.width(8.dp))
        T(label, Type.button, if (on) p.onPrimarySoft else p.ink)
    }
}

/** Успех: отметка, която се рисува, и рестото. */
@Composable
private fun PaidOverlay(done: Pair<Double, Double?>?, onClose: () -> Unit) {
    val p = LocalPalette.current
    LaunchedEffect(done) { if (done != null) { delay(2200); onClose() } }
    AnimatedVisibility(done != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(p.bg.copy(alpha = 0.96f)).pressable(onClose, scaleTo = 1f), contentAlignment = Alignment.Center) {
            val draw = remember { Animatable(0f) }
            LaunchedEffect(Unit) { draw.animateTo(1f, tween(450, delayMillis = 120)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedVisibility(true, enter = scaleIn(spring(dampingRatio = 0.5f))) {
                    Box(Modifier.size(104.dp).clip(CircleShape).background(p.success), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(52.dp)) {
                            val w = size.width
                            val m = android.graphics.PathMeasure(android.graphics.Path().apply { moveTo(w * 0.12f, w * 0.52f); lineTo(w * 0.4f, w * 0.78f); lineTo(w * 0.9f, w * 0.24f) }, false)
                            val seg = android.graphics.Path()
                            m.getSegment(0f, m.length * draw.value, seg, true)
                            drawPath(seg.asComposePath(), Color.White, style = Stroke(w * 0.11f, cap = StrokeCap.Round))
                        }
                    }
                }
                T("Платено", Type.title, p.ink)
                if (done != null) {
                    T(eur(done.first), Type.heading, p.inkMuted)
                    done.second?.let { if (it > 0) T("Ресто: ${eur(it)}", Type.display, p.success) }
                }
            }
        }
    }
}

