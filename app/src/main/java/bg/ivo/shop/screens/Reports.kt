package bg.ivo.shop.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.localDate
import bg.ivo.shop.data.str
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.CardTitle
import bg.ivo.shop.ui.Chip
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Grid2
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.KV
import bg.ivo.shop.ui.Kpi
import bg.ivo.shop.ui.Meter
import bg.ivo.shop.ui.Modal
import bg.ivo.shop.ui.Page
import bg.ivo.shop.ui.PageHead
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.fmtDate
import bg.ivo.shop.ui.fmtTime
import bg.ivo.shop.ui.money
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import bg.ivo.shop.ui.toast
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val ISO = SimpleDateFormat("yyyy-MM-dd", Locale.US)
fun shiftDay(date: String, by: Int): String = Calendar.getInstance().apply { time = ISO.parse(date)!!; add(Calendar.DAY_OF_MONTH, by) }.let { ISO.format(it.time) }
private fun cal(f: Calendar.() -> Unit) = ISO.format(Calendar.getInstance().apply(f).time)

/** Бързите периоди: днес, вчера, тази седмица, този месец, миналия месец. */
fun presets(): List<Triple<String, String, String>> {
    val today = localDate()
    val weekStart = cal { firstDayOfWeek = Calendar.MONDAY; set(Calendar.DAY_OF_WEEK, Calendar.MONDAY); if (time.after(java.util.Date())) add(Calendar.DAY_OF_MONTH, -7) }
    val monthStart = cal { set(Calendar.DAY_OF_MONTH, 1) }
    val prevStart = cal { add(Calendar.MONTH, -1); set(Calendar.DAY_OF_MONTH, 1) }
    val prevEnd = cal { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.DAY_OF_MONTH, -1) }
    return listOf(
        Triple("Днес", today, today), Triple("Вчера", shiftDay(today, -1), shiftDay(today, -1)),
        Triple("Тази седмица", weekStart, today), Triple("Този месец", monthStart, today), Triple("Миналия месец", prevStart, prevEnd),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(initialFrom: String? = null, initialTo: String? = null) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val today = localDate()
    var from by remember { mutableStateOf(initialFrom ?: today) }
    var to by remember { mutableStateOf(initialTo ?: today) }
    val single = from == to
    val r = remember(v, from, to) { app.read { it.report(from, to) } }
    val orders = remember(v, from, to) { app.read { it.ordersInRange(from, to) } ?: emptyList() }
    var view by remember { mutableStateOf<DbRow?>(null) }
    var kindFilter by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }

    fun setRange(a: String, b: String) { if (a <= b) { from = a; to = b } else { from = b; to = a } }

    Box(Modifier.fillMaxSize()) {
        Page {
            PageHead("Отчети", "Оборот, плащания и най-продавани артикули за периода")
            // избор на период
            Column(Modifier.padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets().forEach { (label, a, b) -> Chip(label, from == a && to == b, { setRange(a, b) }) }
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (single) IconBtn("back", { setRange(shiftDay(from, -1), shiftDay(from, -1)) }, bg = C.soft, size = 44.dp)
                    Field("От", Modifier.weight(1f)) { DateField(from, { setRange(it, if (single) it else to) }, Modifier.fillMaxWidth()) }
                    Field("До", Modifier.weight(1f)) { DateField(to, { setRange(from, it) }, Modifier.fillMaxWidth()) }
                    if (single) IconBtn("chev", { setRange(shiftDay(from, 1), shiftDay(from, 1)) }, bg = C.soft, size = 44.dp, enabled = from < today)
                }
            }
            if (r == null) return@Page
            val avg = if (r.count > 0) r.total / r.count else 0.0
            Grid2(buildList<@Composable (Modifier) -> Unit> {
                add { m -> Kpi("Оборот", eur(r.total), m, "${r.count} бележки") }
                add { m -> Kpi("Среден бон", eur(avg), m) }
                add { m -> Kpi("В брой", eur(r.cash), m, "в касата") }
                add { m -> Kpi("С карта", eur(r.card), m) }
                add { m -> Kpi("Брутна печалба", eur(r.profit), m, "оборот без ДДС − себестойност") }
                if (r.openOrders > 0) add { m -> Kpi("Отворени сметки", "${r.openOrders}", m, eur(r.openTotal)) }
                if (r.lowStock > 0) add { m -> Kpi("Под минимума", "${r.lowStock}", m, "артикула в склада", C.warn) }
            }, Modifier.padding(bottom = 18.dp))

            Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                CardTitle(if (single) "Оборот по часове" else "Оборот по дни")
                if (single) Bars((6..22).map { h -> "$h" to (r.byHour.firstOrNull { it.i("hour").toInt() == h }?.d("total") ?: 0.0) })
                else Bars(daysBetween(from, to).let { days ->
                    if (days.size <= 31) days.map { d -> d.takeLast(2).trimStart('0') to (r.byDay.firstOrNull { it.str("day") == d }?.d("total") ?: 0.0) }
                    else days.groupBy { it.take(7) }.map { (mo, ds) -> mo.takeLast(2) to ds.sumOf { d -> r.byDay.firstOrNull { it.str("day") == d }?.d("total") ?: 0.0 } }
                })
            }
            Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                CardTitle("По вид продажба")
                KINDS.forEach { (k, label) ->
                    val row = r.byKind.firstOrNull { it.str("kind") == k }
                    val total = row?.d("total") ?: 0.0
                    val on = kindFilter == k
                    Column(
                        Modifier.fillMaxWidth().clip(bg.ivo.shop.ui.R8).background(if (on) C.accSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .pressable({ kindFilter = if (on) "" else k }, scaleTo = 0.99f).padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            bg.ivo.shop.ui.Icon(KIND_ICON.getValue(k), if (on) C.acc else C.mute, 18.dp)
                            Spacer(Modifier.width(8.dp))
                            T(label, Type.bodyB, if (on) C.acc else C.ink)
                            T(" · ${row?.i("count") ?: 0} ${if ((row?.i("count") ?: 0L) == 1L) "бележка" else "бележки"}", Type.body, C.mute, Modifier.weight(1f), maxLines = 1)
                            T(eur(total), Type.numB)
                        }
                        Meter(if (r.total > 0) (total / r.total).toFloat() else 0f)
                        if (row != null) T("в брой ${eur(row.d("cash"))} · карта ${eur(row.d("card"))}", Type.num.copy(fontSize = Type.small.fontSize, fontWeight = FontWeight(400)), C.mute)
                    }
                }
                T("Докоснете вид, за да видите само неговите бележки.", Type.small, C.faint, Modifier.padding(top = 6.dp, start = 8.dp))
            }
            Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                CardTitle("Най-продавани")
                if (r.top.isEmpty()) T("Няма продажби за периода.", Type.body, C.mute)
                r.top.forEachIndexed { i, t ->
                    Column(Modifier.padding(bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            androidx.compose.material3.Text(
                                androidx.compose.ui.text.buildAnnotatedString {
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = C.mute, fontFamily = bg.ivo.shop.ui.Mono)) { append("${i + 1}. ") }
                                    append(t.str("name"))
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = C.mute)) { append(" × ${qtyStr(t.d("qty"))}") }
                                },
                                style = Type.body.copy(fontSize = Type.body.fontSize * 0.965f, color = C.ink), modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(10.dp))
                            T(eur(t.d("total")), Type.num.copy(fontSize = Type.body.fontSize * 0.965f))
                        }
                        Meter((t.d("total") / r.top[0].d("total").coerceAtLeast(0.01)).toFloat())
                    }
                }
            }
            T("Бележки", Type.h3, C.ink, Modifier.padding(top = 4.dp, bottom = 12.dp))
            FlowRow(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Всички", kindFilter == "", { kindFilter = "" }, count = "${orders.size}")
                KINDS.forEach { (k, label) -> Chip(label, kindFilter == k, { kindFilter = k }, count = "${orders.count { it.str("kind") == k }}") }
            }
            val shownOrders = orders.filter { kindFilter == "" || it.str("kind") == kindFilter }
            if (shownOrders.isEmpty()) Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) { Empty("doc", "Няма бележки за периода") }
            else Column(Modifier.padding(bottom = 16.dp).clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                shownOrders.take(200).forEachIndexed { i, o ->
                    if (i > 0) Divider()
                    val void = o.str("status") == "void"
                    Row(Modifier.fillMaxWidth().alpha(if (void) 0.5f else 1f).pressable({ view = o; confirm = false }, scaleTo = 0.99f).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T("№ ${o.str("number")}", Type.numB, maxLines = 1)
                                Spacer(Modifier.width(8.dp))
                                T((if (single) "" else fmtDate(o.str("closed_at")).removeSuffix(" г.").substringBeforeLast('.') + " · ") + fmtTime(o.str("closed_at")), Type.num.copy(fontSize = Type.sub.fontSize, fontWeight = FontWeight(400)), C.mute, maxLines = 1)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(o.str("user_name") + " · ", Type.sub, C.mute, Modifier.weight(1f, fill = false), maxLines = 1)
                                if (void) PillTag("сторно", PillKind.Bad) else T(if (o.str("payment") == "card") "Карта" else "В брой", Type.sub, C.ink)
                            }
                            Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KindTag(o.str("kind"))
                                o.s2("table_name")?.let { PillTag(it, PillKind.Plain) }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        T(eur(o.d("total")), Type.num)
                    }
                }
            }
            Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                CardTitle("По служители")
                if (r.byUser.isEmpty()) T("—", Type.body, C.mute)
                r.byUser.forEach { u -> KV("${u.str("name")} · ${u.i("count")}", eur(u.d("total"))) }
            }
            Card(Modifier.fillMaxWidth()) {
                CardTitle("ДДС по групи")
                if (r.vat.isEmpty()) T("—", Type.body, C.mute)
                r.vat.forEach { g -> KV("Група ${g.str("vat_group")} · оборот ${eur(g.d("total"))}", eur(g.d("vat"))) }
            }
        }

        view?.let { o ->
            val lines = remember(o) { app.read { it.orderLines(o.str("id")) } ?: emptyList() }
            val canVoid = app.user?.role in listOf("admin", "manager")
            Modal(true, "Бележка № ${o.str("number")}", { view = null; confirm = false }, footer = if (o.str("status") == "paid" && canVoid) ({
                if (confirm) {
                    T("Сторно връща артикулите в склада.", Type.sub, C.mute, Modifier.weight(1f))
                    Btn("Не", { confirm = false })
                    Btn("Да, сторнирай", {
                        scope.launch {
                            runCatching { app.act("POST", "/orders/${o.str("id")}/void") }
                                .onSuccess { toast("Бележка № ${o.str("number")} е сторнирана"); view = null; confirm = false }
                                .onFailure { toast(it.message ?: "Грешка", true) }
                        }
                    }, kind = BtnKind.Danger)
                } else Btn("Сторнирай", { confirm = true }, kind = BtnKind.Ghost, icon = "undo")
            }) else null) {
                T(listOfNotNull(fmtDate(o.str("closed_at")), fmtTime(o.str("closed_at")), o.s2("user_name"), KINDS.toMap()[o.str("kind")], o.s2("table_name"), if (o.str("payment") == "card") "карта" else "в брой", if (o.str("status") == "void") "СТОРНИРАНА" else null).joinToString(" · "), Type.sub, C.mute)
                Column {
                    lines.forEach { l ->
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(l.str("name"), Type.body, C.ink, Modifier.weight(1f))
                            T("${qtyStr(l.d("qty"))} × ${money(l.d("price"))}", Type.num.copy(fontSize = Type.small.fontSize), C.mute)
                            Spacer(Modifier.width(12.dp))
                            T(eur(l.d("qty") * l.d("price")), Type.num)
                        }
                        Divider()
                    }
                    Row(Modifier.padding(vertical = 10.dp)) { T("Общо", Type.bodyB, C.ink, Modifier.weight(1f)); T(eur(o.d("total")), Type.numB) }
                    if (o["tendered"] != null && o.d("tendered") > 0) Row {
                        T("Получени / ресто", Type.body, C.mute, Modifier.weight(1f))
                        T("${money(o.d("tendered"))} / ${money(o.d("tendered") - o.d("total"))}", Type.num, C.mute)
                    }
                }
            }
        }
    }
}

fun daysBetween(from: String, to: String): List<String> {
    val out = ArrayList<String>()
    var d = from
    var guard = 0
    while (d <= to && guard++ < 400) { out.add(d); d = shiftDay(d, 1) }
    return out
}

/** Стълбове като .bars на сайта: тъмносини, нулевите сиви, етикет отдолу. */
@Composable
fun Bars(data: List<Pair<String, Double>>) {
    val max = (data.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
    val grow = remember { Animatable(if (bg.ivo.shop.ui.Motion.on) 0f else 1f) }
    LaunchedEffect(data) { if (bg.ivo.shop.ui.Motion.on) { grow.snapTo(0f); grow.animateTo(1f, tween(500)) } }
    val step = if (data.size > 18) (data.size + 11) / 12 else 1
    Column {
        Canvas(Modifier.fillMaxWidth().height(150.dp).padding(top = 10.dp)) {
            val n = data.size.coerceAtLeast(1)
            val gap = if (n > 20) 2.dp.toPx() else 6.dp.toPx()
            val slot = (size.width - gap * (n - 1)) / n
            val w = minOf(slot, 34.dp.toPx())
            data.forEachIndexed { i, (_, v) ->
                val x = i * (slot + gap) + (slot - w) / 2
                val h = if (v > 0) ((v / max) * size.height * grow.value).toFloat().coerceAtLeast(2f) else 2f
                drawRoundRect(if (v > 0) C.acc else C.soft, Offset(x, size.height - h), Size(w, h), CornerRadius(minOf(5.dp.toPx(), w / 3)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            data.forEachIndexed { i, (label, _) ->
                T(if (i % step == 0) label else "", Type.num.copy(fontSize = Type.small.fontSize * 0.92f, fontWeight = FontWeight(400)), C.mute, Modifier.weight(1f), maxLines = 1, align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

val KIND_ICON = mapOf("here" to "table", "takeaway" to "pos", "delivery" to "send")

/** Етикет с вида на продажбата: на място, за вкъщи, доставка. */
@Composable
fun KindTag(kind: String) {
    PillTag(KINDS.toMap()[kind] ?: "На място", when (kind) { "takeaway" -> PillKind.Acc; "delivery" -> PillKind.Warn; else -> PillKind.Plain })
}
