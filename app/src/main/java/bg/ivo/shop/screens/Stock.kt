package bg.ivo.shop.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Grid2
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.Input
import bg.ivo.shop.ui.Kpi
import bg.ivo.shop.ui.Meter
import bg.ivo.shop.ui.Page
import bg.ivo.shop.ui.PageHead
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Tabs
import bg.ivo.shop.ui.Thumb
import bg.ivo.shop.ui.Toggle
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.dec
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.fmtDate
import bg.ivo.shop.ui.money
import bg.ivo.shop.ui.parseNum
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import bg.ivo.shop.ui.toast
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class DocMeta(val label: String, val verb: String, val priceLabel: String, val hint: String)

val DOC = mapOf(
    "delivery" to DocMeta("Доставка", "Заприходи", "Доставна цена", "Увеличава наличността и обновява средната доставна цена."),
    "writeoff" to DocMeta("Брак", "Изпиши", "Себестойност", "Намалява наличността: развалена, счупена или изгубена стока."),
    "revision" to DocMeta("Ревизия", "Приключи ревизията", "Себестойност", "Въведете преброеното количество. Наличността става равна на него."),
)

/** Документ, който се редактира: нов (тип + предварителни редове) или съществуващ (id). */
data class DocOpen(val type: String, val id: String? = null, val prefill: List<DocLine> = emptyList())

class DocLine(val productId: String, val name: String, val unit: String, qty: String, price: String) {
    var qty by mutableStateOf(qty)
    var price by mutableStateOf(price)
}

@Composable
fun StockScreen(initialTab: String = "stock", initialDoc: DocOpen? = null) {
    val app = LocalApp.current
    val v = app.version
    val stock = remember(v) { app.read { it.products("p.active = 1 AND p.type = 'goods'") } ?: emptyList() }
    val cats = remember(v) { app.read { it.categories() } ?: emptyList() }
    val docs = remember(v) { app.read { it.documents() } ?: emptyList() }
    var tab by remember { mutableStateOf(initialTab) }
    var q by remember { mutableStateOf("") }
    var onlyLow by remember { mutableStateOf(false) }
    var doc by remember { mutableStateOf(initialDoc) }

    fun low(p: DbRow) = p.d("min_stock") > 0 && p.d("stock") < p.d("min_stock")
    val lowCount = stock.count(::low)
    val value = stock.sumOf { maxOf(it.d("stock"), 0.0) * it.d("cost") }
    val catBy = cats.associateBy { it.str("id") }

    val d = doc
    if (d != null) { DocEditor(d, stock) { doc = null }; return }

    Page {
        PageHead("Склад", "Наличности, доставки, брак и ревизии", actions = {
            Btn("Ревизия", { doc = DocOpen("revision") }, icon = "check")
            Btn("Брак", { doc = DocOpen("writeoff") }, icon = "trash")
            Btn("Нова доставка", { doc = DocOpen("delivery") }, kind = BtnKind.Pri, icon = "plus")
        })
        Grid2(listOf(
            { m -> Kpi("Стойност на склада", eur(value), m, "по средна доставна цена") },
            { m -> Kpi("Складови артикули", "${stock.size}", m) },
            { m -> Kpi("Под минимума", "$lowCount", m, if (lowCount > 0) "за поръчка" else "всичко е наред", if (lowCount > 0) C.warn else C.ink) },
            { m -> Kpi("Чернови", "${docs.count { it.str("status") == "draft" }}", m, "незаприходени документа") },
        ), Modifier.padding(bottom = 18.dp))
        Tabs(listOf("stock" to "Наличности", "docs" to "Документи"), tab, { tab = it })
        if (tab == "stock") {
            Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Input(q, { q = it }, Modifier.fillMaxWidth(), "Търсене", leading = "search")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Toggle("Само под минимума", onlyLow, { onlyLow = it }, Modifier.weight(1f))
                    if (lowCount > 0) Btn("Доставка за липсващите", {
                        doc = DocOpen("delivery", prefill = stock.filter(::low).map {
                            DocLine(it.str("id"), it.str("name"), it.str("unit"), dec(Math.ceil(it.d("min_stock") * 2 - it.d("stock"))), dec(it.d("cost")))
                        })
                    }, icon = "doc", small = true)
                }
            }
            val s = q.trim().lowercase()
            val list = stock.filter { (s.isEmpty() || it.str("name").lowercase().contains(s) || it.str("barcode") == s) && (!onlyLow || low(it)) }
            if (list.isEmpty()) Empty("stock", if (onlyLow) "Нищо не е под минимума" else "Няма складови артикули", if (onlyLow) null else "Добавете артикули от вид „Стока“.")
            else Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                list.forEachIndexed { i, p ->
                    if (i > 0) Divider()
                    val c = catBy[p.str("category_id")]
                    val ratio = if (p.d("min_stock") > 0) (p.d("stock") / (p.d("min_stock") * 3)).coerceIn(0.0, 1.0) else 1.0
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Thumb(c?.str("color"), c?.str("icon"), p.s2("image"))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            T(p.str("name"), Type.bodyB, maxLines = 2)
                            T("${qtyStr(p.d("stock"))} ${p.str("unit")}", Type.numB, if (p.d("stock") < 0) C.bad else C.ink)
                            if (p.d("min_stock") > 0) Meter(ratio.toFloat(), color = if (p.d("stock") < p.d("min_stock")) (if (p.d("stock") <= 0) C.bad else C.warn) else C.acc)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            T(eur(maxOf(p.d("stock"), 0.0) * p.d("cost")), Type.num)
                            T("ср. ${money(p.d("cost"))}", Type.num.copy(fontSize = Type.small.fontSize, fontWeight = FontWeight(400)), C.mute)
                            T(if (p.d("min_stock") > 0) "мин. ${qtyStr(p.d("min_stock"))}" else "мин. —", Type.num.copy(fontSize = Type.small.fontSize, fontWeight = FontWeight(400)), C.mute)
                        }
                    }
                }
            }
        } else {
            if (docs.isEmpty()) Empty("doc", "Няма документи", "Започнете с „Нова доставка“.")
            else Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                docs.forEachIndexed { i, d ->
                    if (i > 0) Divider()
                    val posted = d.str("status") == "posted"
                    Row(Modifier.fillMaxWidth().pressable({ doc = DocOpen(d.str("type"), d.str("id")) }, scaleTo = 0.99f).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(d.str("number"), Type.numB, maxLines = 1)
                                Spacer(Modifier.width(8.dp))
                                T(DOC[d.str("type")]?.label ?: "", Type.body, C.mute)
                            }
                            T(listOfNotNull(fmtDate(d.str("date")), d.s2("partner"), d.s2("invoice_no")?.let { "ф-ра $it" }).joinToString(" · "), Type.sub, C.mute, maxLines = 2)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            T(if (d.str("type") == "revision") "—" else eur(d.d("total")), Type.num)
                            PillTag(if (posted) "заприходен" else "чернова", if (posted) PillKind.Ok else PillKind.Warn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocEditor(open: DocOpen, stock: List<DbRow>, onClose: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val existing = remember(open) { open.id?.let { id -> app.read { c -> c.db.get("SELECT d.*, u.name AS user_name FROM documents d LEFT JOIN users u ON u.id = d.user_id WHERE d.id = ?", id) } } }
    val type = existing?.str("type") ?: open.type
    val meta = DOC.getValue(type)
    val ro = existing?.str("status") == "posted"
    val byId = remember(stock) { stock.associateBy { it.str("id") } }
    var partner by remember { mutableStateOf(existing?.s2("partner") ?: "") }
    var invoice by remember { mutableStateOf(existing?.s2("invoice_no") ?: "") }
    var date by remember { mutableStateOf(existing?.s2("date") ?: localDate()) }
    var note by remember { mutableStateOf(existing?.s2("note") ?: "") }
    val lines = remember {
        mutableStateListOf<DocLine>().apply {
            if (open.id != null) app.read { it.documentLines(open.id) }?.forEach { add(DocLine(it.str("product_id"), it.str("name"), it.str("unit"), dec(it.d("qty")), dec(it.d("price")))) }
            else addAll(open.prefill)
        }
    }
    var busy by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val sum = lines.sumOf { parseNum(it.qty) * parseNum(it.price) }

    fun addProduct(p: DbRow) {
        val i = lines.indexOfFirst { it.productId == p.str("id") }
        if (i >= 0 && type != "revision") { lines[i].qty = dec(parseNum(lines[i].qty) + 1); return }
        if (i >= 0) return
        lines.add(DocLine(p.str("id"), p.str("name"), p.str("unit"), if (type == "revision") dec(p.d("stock")) else "1", dec(p.d("cost"))))
    }

    fun save(post: Boolean) {
        busy = true
        val body = JSONObject().put("type", type).put("partner", partner.ifBlank { null } ?: JSONObject.NULL).put("invoice_no", invoice.ifBlank { null } ?: JSONObject.NULL)
            .put("date", date).put("note", note.ifBlank { null } ?: JSONObject.NULL)
            .put("lines", JSONArray(lines.map { JSONObject().put("product_id", it.productId).put("qty", parseNum(it.qty)).put("price", parseNum(it.price)) }))
        scope.launch {
            runCatching {
                val id = if (open.id != null) { app.act("PUT", "/documents/${open.id}", body); open.id } else app.act("POST", "/documents", body) as String
                if (post) app.act("POST", "/documents/$id/post")
                app.read { c -> c.db.get("SELECT number FROM documents WHERE id = ?", id)?.str("number") } ?: ""
            }.onSuccess { n -> toast(if (post) "$n е ${if (type == "delivery") "заприходен" else "приключен"}" else "Черновата е записана"); onClose() }
                .onFailure { toast(it.message ?: "Грешка", true) }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Page {
            PageHead(
                existing?.let { "${meta.label} ${it.str("number")}" } ?: "Нова ${meta.label.lowercase()}",
                if (ro) "Заприходен" + (existing?.s2("user_name")?.let { " от $it" } ?: "") else meta.hint, onBack = onClose,
                actions = if (ro) null else ({
                    if (open.id != null) Btn("Изтрий", {
                        scope.launch { runCatching { app.act("DELETE", "/documents/${open.id}") }.onSuccess { toast("Черновата е изтрита"); onClose() }.onFailure { toast(it.message ?: "", true) } }
                    }, kind = BtnKind.Ghost, icon = "trash")
                    Btn("Запиши чернова", { save(false) }, enabled = !busy)
                    Btn(meta.verb, { save(true) }, kind = BtnKind.Pri, icon = "check", enabled = !busy && lines.isNotEmpty())
                }),
            )
            Card(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (type == "delivery") Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Field("Доставчик", Modifier.weight(1f)) { Input(partner, { partner = it }, Modifier.fillMaxWidth(), "Име на фирмата", enabled = !ro) }
                        Field("Фактура №", Modifier.weight(1f)) { Input(invoice, { invoice = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Number, numeric = true, enabled = !ro) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Field("Дата", Modifier.weight(1f)) { DateField(date, { date = it }, Modifier.fillMaxWidth(), enabled = !ro) }
                        Field("Бележка", Modifier.weight(1f)) { Input(note, { note = it }, Modifier.fillMaxWidth(), enabled = !ro) }
                    }
                }
            }
            if (!ro) Btn("Добави артикул: сканирайте баркод или търсете", { picking = true }, Modifier.fillMaxWidth().padding(bottom = 12.dp), icon = "search")
            if (lines.isEmpty()) Card(Modifier.fillMaxWidth()) { Empty("barcode", "Няма редове", "Сканирайте баркод или потърсете артикул по име.") }
            else Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                lines.forEachIndexed { i, l ->
                    if (i > 0) Divider()
                    val p = byId[l.productId]
                    val diff = parseNum(l.qty) - (p?.d("stock") ?: 0.0)
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { T(l.name, Type.bodyB, maxLines = 2); T(l.unit, Type.small, C.mute) }
                            if (type != "revision") T(eur(parseNum(l.qty) * parseNum(l.price)), Type.num)
                            if (!ro) IconBtn("x", { lines.removeAt(i) }, size = 34.dp, iconSize = 16.dp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                            if (type == "revision") Field("По система", Modifier.weight(1f)) { T(qtyStr(p?.d("stock") ?: 0.0), Type.num, C.mute, Modifier.padding(vertical = 12.dp)) }
                            Field(if (type == "revision") "Преброено" else "Количество", Modifier.weight(1f)) {
                                if (ro) T(qtyStr(parseNum(l.qty)), Type.num, modifier = Modifier.padding(vertical = 12.dp))
                                else Input(l.qty, { l.qty = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Decimal, numeric = true)
                            }
                            if (type == "revision") Field("Разлика", Modifier.weight(1f)) {
                                T(if (ro) "—" else "${if (diff > 0) "+" else ""}${qtyStr(diff)}", Type.num, if (diff < 0) C.bad else if (diff > 0) C.ok else C.ink, Modifier.padding(vertical = 12.dp))
                            } else Field(meta.priceLabel, Modifier.weight(1f)) {
                                if (ro) T(money(parseNum(l.price)), Type.num, modifier = Modifier.padding(vertical = 12.dp))
                                else Input(l.price, { l.price = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Decimal, numeric = true)
                            }
                        }
                    }
                }
            }
            if (type == "delivery" && lines.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 14.dp, end = 4.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TotalLine("Без ДДС", eur(sum)); TotalLine("ДДС 20%", eur(sum * 0.2)); TotalLine("Общо", eur(sum * 1.2), big = true)
            }
            if (type == "writeoff" && lines.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 14.dp, end = 4.dp), horizontalAlignment = Alignment.End) {
                TotalLine("Стойност на брака", eur(sum), big = true)
            }
        }
        if (picking) ProductPickerModal(stock, "cost", onClose = { picking = false }) { addProduct(it); picking = false }
    }
}

@Composable
private fun TotalLine(label: String, value: String, big: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(label, Type.body, C.mute)
        Spacer(Modifier.width(10.dp))
        T(value, if (big) Type.num.copy(fontSize = Type.num.fontSize * 1.28f) else Type.num, C.ink, align = TextAlign.End)
    }
}

/** Поле за дата с календар. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DateField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier.clip(bg.ivo.shop.ui.R8).background(if (enabled) C.card else C.panel).border(1.dp, C.line, bg.ivo.shop.ui.R8)
            .pressable({ open = true }, enabled, 0.99f).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(fmtDate(value).removeSuffix(" г."), Type.num.copy(fontSize = Type.body.fontSize), if (enabled) C.ink else C.mute, Modifier.weight(1f), maxLines = 1)
        bg.ivo.shop.ui.Icon("calendar", C.mute, 18.dp)
    }
    if (open) {
        val fmt = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") } }
        val st = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = runCatching { fmt.parse(value)?.time }.getOrNull())
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = { Btn("Готово", { st.selectedDateMillis?.let { onChange(fmt.format(java.util.Date(it))) }; open = false }, kind = BtnKind.Pri) },
            dismissButton = { Btn("Откажи", { open = false }, kind = BtnKind.Ghost) },
            colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = C.card),
        ) {
            androidx.compose.material3.DatePicker(
                st, showModeToggle = false,
                colors = androidx.compose.material3.DatePickerDefaults.colors(
                    containerColor = C.card, selectedDayContainerColor = C.acc, todayDateBorderColor = C.acc, todayContentColor = C.acc,
                ),
            )
        }
    }
}

