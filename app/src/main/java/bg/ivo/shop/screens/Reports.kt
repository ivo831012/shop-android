package bg.ivo.shop.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.str
import bg.ivo.shop.toast
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Header
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.ListRow
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.R18
import bg.ivo.shop.ui.Rise
import bg.ivo.shop.ui.SectionTitle
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.qtyStr
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val ISO = SimpleDateFormat("yyyy-MM-dd", Locale.US)
fun shiftDay(date: String, by: Int): String = Calendar.getInstance().apply { time = ISO.parse(date)!!; add(Calendar.DAY_OF_MONTH, by) }.let { ISO.format(it.time) }
fun dayLabel(date: String): String {
    val today = bg.ivo.shop.data.localDate()
    return when (date) {
        today -> "Днес"
        shiftDay(today, -1) -> "Вчера"
        else -> SimpleDateFormat("d MMMM yyyy", Locale("bg")).format(ISO.parse(date)!!)
    }
}

@Composable
fun ReportsScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val v = app.version
    var date by remember { mutableStateOf(bg.ivo.shop.data.localDate()) }
    val r = remember(v, date) { app.read { it.dayReport(date) } }
    Column(Modifier.fillMaxSize()) {
        Header("Отчети", "Оборот за деня") {
            IconBtn("chevl", { date = shiftDay(date, -1) }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
            T(dayLabel(date), Type.button, p.onHeader)
            IconBtn("chev", { if (date < bg.ivo.shop.data.localDate()) date = shiftDay(date, 1) }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
        }
        if (r == null) return@Column
        Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card {
                T("Оборот", Type.label, p.inkMuted)
                T(eur(r.total), Type.display, p.ink)
                T("${r.count} ${if (r.count == 1L) "бон" else "бона"} · среден ${eur(if (r.count > 0) r.total / r.count else 0.0)}", Type.caption, p.inkMuted)
                if (r.total > 0) {
                    Spacer(Modifier.height(12.dp))
                    val cashShare = (r.cash / r.total).toFloat()
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.primarySoft)) {
                        Box(Modifier.fillMaxWidth(cashShare).height(10.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.primary))
                    }
                    Row(Modifier.padding(top = 8.dp)) {
                        T("В брой ${eur(r.cash)}", Type.label, p.primaryText, Modifier.weight(1f))
                        T("С карта ${eur(r.card)}", Type.label, p.inkMuted)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Себестойност", eur(r.cost), Modifier.weight(1f))
                Stat("Надценка", eur(r.total - r.cost), Modifier.weight(1f), p.success)
            }
            if (r.byHour.isNotEmpty()) Card {
                T("По часове", Type.heading, p.ink)
                Spacer(Modifier.height(10.dp))
                HourBars(r.byHour.associate { it.i("hour").toInt() to it.d("total") })
            }
            if (r.top.isNotEmpty()) {
                SectionTitle("Най-продавани")
                val max = r.top.maxOf { it.d("total") }.coerceAtLeast(0.01)
                r.top.forEachIndexed { i, t ->
                    Rise(i) {
                        Column(Modifier.fillMaxWidth().clip(R18).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row {
                                T(t.str("name"), Type.button, p.ink, Modifier.weight(1f), maxLines = 1)
                                T(eur(t.d("total")), Type.button, p.ink)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f).padding(end = 10.dp)) {
                                    Box(Modifier.fillMaxWidth((t.d("total") / max).toFloat()).height(6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.primary))
                                }
                                T("${qtyStr(t.d("qty"))} бр.", Type.caption, p.inkMuted)
                            }
                        }
                    }
                }
            }
            if (r.byUser.isNotEmpty()) {
                SectionTitle("По служители")
                r.byUser.forEach { u -> ListRow(u.str("name"), "${u.i("count")} бона", "user") { T(eur(u.d("total")), Type.button, p.ink) } }
            }
            if (r.vat.isNotEmpty()) {
                SectionTitle("ДДС по групи")
                Card(padding = 14.dp, shape = R18) {
                    r.vat.forEach { g ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            T("Група ${g.str("vat_group")}", Type.body, p.ink, Modifier.weight(1f))
                            T("${eur(g.d("total"))} · ДДС ${eur(g.d("vat"))}", Type.body, p.inkMuted)
                        }
                    }
                }
            }
            if (r.lowStock > 0) ListRow("${r.lowStock} стоки с ниска наличност", "Виж ги в Склад", "warn", p.dangerSoft, p.danger, onClick = { nav.tab = "stock" })
            Btn("Всички бонове за деня", { nav.open(Page("receipts", date)) }, Modifier.fillMaxWidth(), BtnKind.Soft, icon = "receipt")
            if (r.count == 0L && r.voids == 0L) Empty("chart", "Няма продажби", "Когато продадеш нещо в Каса, тук ще се появи оборотът.")
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun HourBars(data: Map<Int, Double>) {
    val p = LocalPalette.current
    val from = (data.keys.minOrNull() ?: 8).coerceAtMost(8)
    val to = (data.keys.maxOrNull() ?: 20).coerceAtLeast(20)
    val max = data.values.maxOrNull()?.coerceAtLeast(0.01) ?: 1.0
    val grow = remember { Animatable(0f) }
    LaunchedEffect(data) { grow.snapTo(0f); grow.animateTo(1f, tween(600)) }
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val n = to - from + 1
        val gap = 4.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        for (h in from..to) {
            val x = (h - from) * (w + gap)
            val v = data[h] ?: 0.0
            val bh = ((v / max) * (size.height - 4) * grow.value).toFloat().coerceAtLeast(3f)
            drawRoundRect(if (v > 0) p.primary else p.line, Offset(x, size.height - bh), Size(w, bh), CornerRadius(w / 3, w / 3))
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        T("$from ч.", Type.caption, p.inkMuted, Modifier.weight(1f))
        T("$to ч.", Type.caption, p.inkMuted)
    }
}

@Composable
fun ReceiptsScreen(nav: Nav, dateArg: String?) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val date = dateArg ?: bg.ivo.shop.data.localDate()
    val orders = remember(v) { app.read { it.ordersOfDay(date) } ?: emptyList() }
    var open by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val canVoid = app.user?.role in listOf("admin", "manager")
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("Бонове", dayLabel(date), onBack = { nav.back() })
            if (orders.isEmpty()) Empty("receipt", "Няма бонове", "За този ден няма продажби.")
            else LazyColumn(Modifier.offset(y = (-26).dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(orders, key = { _, it -> it.str("id") }) { i, o ->
                    val void = o.str("status") == "void"
                    Rise(i) {
                        ListRow(
                            "№ ${o.str("number")} · ${o.str("closed_at").drop(11).take(5)}",
                            listOfNotNull(o.s2("user_name"), if (o.str("payment") == "card") "карта" else "в брой", if (void) "сторниран" else null).joinToString(" · "),
                            if (o.str("payment") == "card") "card" else "cash",
                            if (void) p.dangerSoft else null, if (void) p.danger else null,
                            onClick = { open = o.str("id"); confirm = false },
                        ) { T(eur(o.d("total")), Type.button, if (void) p.inkMuted else p.ink) }
                    }
                }
            }
        }
        val sel = orders.firstOrNull { it.str("id") == open }
        BottomSheet(open != null, { open = null }) {
            if (sel != null) {
                val lines = remember(sel) { app.read { it.orderLines(sel.str("id")) } ?: emptyList() }
                T("Бон № ${sel.str("number")}", Type.title, p.ink, Modifier.padding(top = 12.dp))
                T(sel.str("closed_at").take(16), Type.caption, p.inkMuted, Modifier.padding(bottom = 10.dp))
                lines.forEach { l ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        T("${qtyStr(l.d("qty"))} × ${l.str("name")}", Type.body, p.ink, Modifier.weight(1f))
                        T(eur(l.d("qty") * l.d("price")), Type.body, p.ink)
                    }
                }
                Row(Modifier.padding(vertical = 10.dp)) {
                    T("Общо", Type.heading, p.inkMuted, Modifier.weight(1f))
                    T(eur(sel.d("total")), Type.title, p.ink)
                }
                if (sel.str("status") == "paid" && canVoid) {
                    if (!confirm) Btn("Сторнирай бона", { confirm = true }, Modifier.fillMaxWidth(), BtnKind.Danger, icon = "undo")
                    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        T("Бонът ще се анулира и стоките ще се върнат в склада. Сигурен ли си?", Type.body, p.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Btn("Не", { confirm = false }, Modifier.weight(1f), BtnKind.Surface)
                            Btn("Да, сторнирай", {
                                scope.launch {
                                    runCatching { app.act("POST", "/orders/${sel.str("id")}/void") }
                                        .onSuccess { ctx.toast("Бонът е сторниран"); open = null }
                                        .onFailure { ctx.toast(it.message ?: "Грешка") }
                                }
                            }, Modifier.weight(1.3f), BtnKind.Danger)
                        }
                    }
                }
                Spacer(Modifier.width(1.dp).navigationBarsPadding())
            }
        }
    }
}
