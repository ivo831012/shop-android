package bg.ivo.shop.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.toast
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.Chip
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Header
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.ListRow
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.R14
import bg.ivo.shop.ui.R18
import bg.ivo.shop.ui.R22
import bg.ivo.shop.ui.Rise
import bg.ivo.shop.ui.SectionTitle
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

val DOC_TYPES = linkedMapOf("delivery" to "Доставка", "writeoff" to "Брак", "revision" to "Ревизия")
val DOC_ICON = mapOf("delivery" to "truck", "writeoff" to "trash", "revision" to "doc")

@Composable
fun SearchBox(q: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, flat: Boolean = false, onScan: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().then(if (flat) Modifier else Modifier.shadow(12.dp, R22, ambientColor = p.shadow, spotColor = p.shadow)).clip(R22).background(p.surface)
            .then(if (flat) Modifier.border(1.dp, p.line, R22) else Modifier)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon("search", p.inkMuted, 20.dp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (q.isEmpty()) T(placeholder, Type.body, p.inkMuted, maxLines = 1)
            androidx.compose.foundation.text.BasicTextField(q, onChange, singleLine = true, textStyle = Type.body.copy(color = p.ink),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(p.primary), modifier = Modifier.fillMaxWidth())
        }
        if (q.isNotEmpty()) IconBtn("close", { onChange("") }, androidx.compose.ui.graphics.Color.Transparent, p.inkMuted, 40.dp, 18.dp)
        if (onScan != null) IconBtn("scan", onScan, p.primarySoft, p.onPrimarySoft, 44.dp, 22.dp, R14)
    }
}

@Composable
fun StockScreen(nav: Nav, initialTab: String = "stock") {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val v = app.version
    var tab by remember { mutableStateOf(initialTab) }
    var q by remember { mutableStateOf("") }
    var lowOnly by remember { mutableStateOf(false) }
    val goods = remember(v) { app.read { it.products("p.active = 1 AND p.type = 'goods'") } ?: emptyList() }
    val docs = remember(v) { app.read { it.documents() } ?: emptyList() }
    val lowCount = goods.count { it.d("min_stock") > 0 && it.d("stock") < it.d("min_stock") }
    val value = goods.sumOf { maxOf(it.d("stock"), 0.0) * it.d("cost") }

    Column(Modifier.fillMaxSize()) {
        Header("Склад", "${goods.size} ${if (goods.size == 1) "стока" else "стоки"} · стойност ${eur(value)}")
        // бързи действия — винаги видими
        Row(
            Modifier.padding(horizontal = 16.dp).offset(y = (-30).dp).fillMaxWidth()
                .shadow(12.dp, R22, ambientColor = p.shadow, spotColor = p.shadow).clip(R22).background(p.surface).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((t, label) in DOC_TYPES) ActionTile(label, DOC_ICON[t] ?: "doc", Modifier.weight(1f)) { nav.open(Page("doc", "new:$t")) }
        }
        Column(Modifier.offset(y = (-18).dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Segmented(listOf("stock" to "Наличности", "docs" to "Документи"), tab) { tab = it }
            if (tab == "stock") {
                SearchBox(q, { q = it }, "Търси стока или код", flat = true, onScan = {
                    ctx.scan { code -> app.read { it.byBarcode(code) }?.let { nav.open(Page("moves", it.str("id"))) } ?: ctx.toast("Няма артикул с код $code") }
                })
                if (lowCount > 0) Row { Chip("Само ниска наличност · $lowCount", lowOnly, { lowOnly = !lowOnly }) }
            }
        }
        if (tab == "stock") {
            val qq = q.trim().lowercase()
            val list = goods.filter { g ->
                (!lowOnly || (g.d("min_stock") > 0 && g.d("stock") < g.d("min_stock"))) &&
                    (qq.isEmpty() || g.str("name").lowercase().contains(qq) || g.str("barcode") == qq || g.str("code").lowercase() == qq)
            }
            if (list.isEmpty()) Empty("box", "Няма стоки", "Стоките се добавят от Още → Артикули, а наличностите идват с доставките.")
            else LazyColumn(Modifier.offset(y = (-8).dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(list, key = { _, it -> it.str("id") }) { i, g ->
                    val low = g.d("min_stock") > 0 && g.d("stock") < g.d("min_stock")
                    Rise(i) {
                        ListRow(
                            g.str("name"), "Мин. ${qtyStr(g.d("min_stock"))} · ср. цена ${eur(g.d("cost"))}", "box",
                            tileBg = if (low) p.dangerSoft else p.primarySoft, tileFg = if (low) p.danger else p.onPrimarySoft,
                            onClick = { nav.open(Page("moves", g.str("id"))) },
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                T(qtyStr(g.d("stock")), Type.heading, if (low) p.danger else p.ink)
                                T(g.str("unit"), Type.caption, p.inkMuted)
                            }
                        }
                    }
                }
            }
        } else {
            if (docs.isEmpty()) Empty("doc", "Още няма документи", "Започни с доставка — така стоките влизат в склада и се смята средната цена.")
            else LazyColumn(Modifier.offset(y = (-8).dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(docs, key = { _, it -> it.str("id") }) { i, d ->
                    val posted = d.str("status") == "posted"
                    Rise(i) {
                        ListRow(
                            "${DOC_TYPES[d.str("type")]} ${d.str("number")}",
                            listOfNotNull(d.str("date"), d.s2("partner"), "${d.i("line_count")} реда").joinToString(" · "),
                            DOC_ICON[d.str("type")], onClick = { nav.open(Page("doc", d.str("id"))) },
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                if (d.str("type") == "delivery") T(eur(d.d("total")), Type.button, p.ink)
                                T(if (posted) "Заприходен" else "Чернова", Type.caption, if (posted) p.success else p.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun DbRow.s2(k: String): String? = this[k]?.toString()?.takeIf { it.isNotBlank() }

private val REASON = mapOf("sale" to "Продажба", "void" to "Сторно", "delivery" to "Доставка", "writeoff" to "Брак", "revision" to "Ревизия")

@Composable
fun MovesScreen(nav: Nav, id: String) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val v = app.version
    val prod = remember(v) { app.read { it.product(id) } }
    val moves = remember(v) { app.read { it.moves(id) } ?: emptyList() }
    val role = app.user?.role
    Column(Modifier.fillMaxSize()) {
        Header(prod?.str("name") ?: "Артикул", "Движения в склада", onBack = { nav.back() }) {
            if (role in listOf("admin", "manager", "stock")) IconBtn("edit", { nav.open(Page("product", id)) }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
        }
        if (prod != null) Row(Modifier.padding(horizontal = 16.dp).offset(y = (-30).dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Наличност", "${qtyStr(prod.d("stock"))} ${prod.str("unit")}", Modifier.weight(1f))
            Stat("Ср. доставна", eur(prod.d("cost")), Modifier.weight(1f))
            Stat("Мин.", qtyStr(prod.d("min_stock")), Modifier.weight(0.7f))
        }
        if (moves.isEmpty()) Empty("box", "Няма движения", "Тук ще се виждат продажбите, доставките, бракът и ревизиите.")
        else LazyColumn(Modifier.offset(y = (-18).dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(moves) { _, m ->
                val plus = m.d("qty") > 0
                Row(Modifier.fillMaxWidth().clip(R18).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(REASON[m.str("reason")] ?: m.str("reason"), Type.button, p.ink)
                        T(m.str("created_at").take(16), Type.caption, p.inkMuted)
                    }
                    T((if (plus) "+" else "") + qtyStr(m.d("qty")), Type.heading, if (plus) p.success else p.ink)
                }
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color? = null) {
    val p = LocalPalette.current
    Card(modifier, padding = 14.dp, shape = R18) {
        T(label, Type.caption, p.inkMuted, maxLines = 1)
        T(value, Type.heading.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), color ?: p.ink, maxLines = 1)
    }
}

class DocLine(val productId: String, val name: String, val unit: String, qty: String, price: String) {
    var qty by mutableStateOf(qty)
    var price by mutableStateOf(price)
}

private fun num(s: String) = s.replace(',', '.').toDoubleOrNull() ?: 0.0

/** Нов или съществуващ документ: доставка, брак или ревизия. arg = "new:<вид>" или id. */
@Composable
fun DocEditScreen(nav: Nav, arg: String?) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNew = arg == null || arg.startsWith("new:")
    val existing = remember(arg) { if (isNew) null else app.read { c -> c.db.get("SELECT * FROM documents WHERE id = ?", arg) } }
    val type = if (isNew) arg?.removePrefix("new:") ?: "delivery" else existing?.str("type") ?: "delivery"
    val posted = existing?.str("status") == "posted"
    var partner by remember { mutableStateOf(existing?.s2("partner") ?: "") }
    var invoice by remember { mutableStateOf(existing?.s2("invoice_no") ?: "") }
    val lines = remember {
        mutableStateListOf<DocLine>().apply {
            if (!isNew) app.read { it.documentLines(arg!!) }?.forEach { l -> add(DocLine(l.str("product_id"), l.str("name"), l.str("unit"), qtyStr(l.d("qty")), qtyStr(l.d("price")).takeIf { l.d("price") != 0.0 } ?: "")) }
        }
    }
    var picking by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val total = lines.sumOf { num(it.qty) * num(it.price) }

    fun addProduct(pr: DbRow) {
        if (lines.any { it.productId == pr.str("id") }) { ctx.toast("„${pr.str("name")}“ вече е в документа"); return }
        val price = if (type == "delivery" && pr.d("cost") > 0) qtyStr(bg.ivo.shop.data.round4(pr.d("cost"))) else ""
        lines.add(DocLine(pr.str("id"), pr.str("name"), pr.str("unit"), if (type == "revision") qtyStr(pr.d("stock")) else "", price))
    }

    fun save(post: Boolean) {
        if (busy) return
        if (lines.isEmpty()) { err = "Добавете поне един ред"; return }
        busy = true; err = ""
        val body = JSONObject().put("type", type).put("partner", partner.ifBlank { JSONObject.NULL }).put("invoice_no", invoice.ifBlank { JSONObject.NULL })
            .put("lines", JSONArray(lines.map { JSONObject().put("product_id", it.productId).put("qty", num(it.qty)).put("price", num(it.price)) }))
        scope.launch {
            runCatching {
                val id = if (isNew) app.act("POST", "/documents", body) as String else { app.act("PUT", "/documents/$arg", body); arg!! }
                if (post) app.act("POST", "/documents/$id/post")
            }.onSuccess { ctx.toast(if (post) "Заприходено" else "Записано"); nav.back() }
                .onFailure { err = it.message ?: "Грешка" }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(if (isNew) "Нова ${DOC_TYPES[type]?.lowercase()}" else "${DOC_TYPES[type]} ${existing?.str("number") ?: ""}",
                if (posted) "Заприходен — само за преглед" else if (type == "revision") "Въведи преброеното количество" else "Добави стоките и количествата",
                onBack = { nav.back() })
            Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (type == "delivery") Card {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("Доставчик", partner, { if (!posted) partner = it }, placeholder = "напр. Кафе Импорт ООД")
                        Field("Фактура №", invoice, { if (!posted) invoice = it }, keyboard = KeyboardType.Number)
                    }
                }
                lines.forEachIndexed { idx, l ->
                    Card(padding = 12.dp, shape = R18) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                T(l.name, Type.button, p.ink, maxLines = 1)
                                T(l.unit, Type.caption, p.inkMuted)
                            }
                            if (!posted) IconBtn("trash", { lines.removeAt(idx) }, p.dangerSoft, p.danger, 36.dp, 16.dp)
                        }
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Field(if (type == "revision") "Преброено" else "Количество", l.qty, { if (!posted) l.qty = it }, Modifier.weight(1f), keyboard = KeyboardType.Decimal)
                            if (type == "delivery") Field("Цена за ${l.unit}", l.price, { if (!posted) l.price = it }, Modifier.weight(1f), keyboard = KeyboardType.Decimal)
                        }
                    }
                }
                if (!posted) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("Добави стока", { picking = true }, Modifier.weight(1f), BtnKind.Soft, icon = "plus")
                    Btn("Сканирай", {
                        ctx.scan { code -> app.read { it.byBarcode(code) }?.let { pr -> if (pr.str("type") == "goods") addProduct(pr) else ctx.toast("В склада се водят само стоки") } ?: ctx.toast("Няма артикул с код $code") }
                    }, Modifier.weight(1f), BtnKind.Soft, icon = "scan")
                }
                if (type == "delivery" && lines.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    T("Общо", Type.heading, p.inkMuted, Modifier.weight(1f))
                    T(eur(total), Type.title, p.ink)
                }
                if (err.isNotEmpty()) T(err, Type.label, p.danger)
                Spacer(Modifier.height(8.dp))
            }
            if (!posted) Row(Modifier.fillMaxWidth().background(p.bg).padding(16.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Чернова", { save(false) }, Modifier.weight(1f), BtnKind.Surface, enabled = !busy)
                Btn(if (type == "revision") "Приложи" else "Заприходи", { save(true) }, Modifier.weight(1.4f), icon = "check", enabled = !busy)
            } else Spacer(Modifier.navigationBarsPadding())
        }
        BottomSheet(picking, { picking = false }) {
            ProductPicker("p.active = 1 AND p.type = 'goods'") { addProduct(it); picking = false }
        }
    }
}

@Composable
fun androidx.compose.foundation.layout.ColumnScope.ProductPicker(where: String, onPick: (DbRow) -> Unit) {
    val app = LocalApp.current
    val p = LocalPalette.current
    var q by remember { mutableStateOf("") }
    val all = remember { app.read { it.products(where) } ?: emptyList() }
    val qq = q.trim().lowercase()
    val list = all.filter { qq.isEmpty() || it.str("name").lowercase().contains(qq) || it.str("barcode") == qq }
    T("Избери стока", Type.title, p.ink, Modifier.padding(top = 12.dp, bottom = 10.dp))
    SearchBox(q, { q = it }, "Търси…")
    Spacer(Modifier.height(10.dp))
    LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(list, key = { _, it -> it.str("id") }) { _, pr ->
            Row(Modifier.fillMaxWidth().clip(R18).background(p.surface).pressable({ onPick(pr) }, scaleTo = 0.98f).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                T(pr.str("name"), Type.button, p.ink, Modifier.weight(1f), maxLines = 1)
                T("${qtyStr(pr.d("stock"))} ${pr.str("unit")}", Type.caption, p.inkMuted, align = TextAlign.End)
            }
        }
    }
}


/** Голяма плочка за действие: иконка в мек квадрат и надпис отдолу. */
@Composable
fun ActionTile(label: String, icon: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.clip(R18).background(p.surfaceSoft).pressable(onClick, scaleTo = 0.95f).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(40.dp).clip(R14).background(p.primarySoft), contentAlignment = Alignment.Center) { Icon(icon, p.onPrimarySoft, 22.dp) }
        T(label, Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), p.ink, maxLines = 1, align = TextAlign.Center)
    }
}

/** Превключвател с плъзгащ се индикатор. */
@Composable
fun Segmented(options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    val idx = options.indexOfFirst { it.first == value }.coerceAtLeast(0)
    val pos by androidx.compose.animation.core.animateFloatAsState(idx.toFloat(), androidx.compose.animation.core.spring(dampingRatio = 0.75f), label = "seg")
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).clip(bg.ivo.shop.ui.Pill).background(p.surfaceSoft).padding(4.dp)) {
        val w = maxWidth / options.size
        Box(Modifier.offset(x = w * pos).width(w).fillMaxHeight().shadow(4.dp, bg.ivo.shop.ui.Pill, ambientColor = p.shadow, spotColor = p.shadow).clip(bg.ivo.shop.ui.Pill).background(p.surface))
        Row(Modifier.fillMaxSize()) {
            options.forEach { (k, label) ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(bg.ivo.shop.ui.Pill).pressable({ onChange(k) }, scaleTo = 0.97f), contentAlignment = Alignment.Center) {
                    T(label, Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), if (k == value) p.ink else p.inkMuted, maxLines = 1)
                }
            }
        }
    }
}
