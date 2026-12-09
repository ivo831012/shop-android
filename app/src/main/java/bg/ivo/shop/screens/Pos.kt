package bg.ivo.shop.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.VAT
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.money as round2
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Chip
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.Input
import bg.ivo.shop.ui.Label
import bg.ivo.shop.ui.Modal
import bg.ivo.shop.ui.Motion
import bg.ivo.shop.ui.Pill
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R10
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.R8
import bg.ivo.shop.ui.Seg
import bg.ivo.shop.ui.Sheet
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Thumb
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.dataImage
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.fmtTime
import bg.ivo.shop.ui.money
import bg.ivo.shop.ui.parseNum
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import bg.ivo.shop.ui.toast
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

val KINDS = listOf("here" to "На място", "takeaway" to "За вкъщи", "delivery" to "Доставка")

data class Line(val productId: String, val name: String, val qty: Double, val price: Double, val vat: String)

/** Текущата поръчка (като order в Pos.jsx). */
class Order(
    val uid: String = UUID.randomUUID().toString(), kind: String = "here", tableId: String? = null,
    val saved: Boolean = false, val number: String? = null, lines: List<Line> = emptyList(),
) {
    var kind by mutableStateOf(kind)
    var tableId by mutableStateOf(tableId)
    val lines: SnapshotStateList<Line> = mutableStateListOf<Line>().apply { addAll(lines) }
    val total get() = round2(lines.sumOf { it.qty * it.price })
    val vat get() = round2(lines.sumOf { l -> val p = VAT[l.vat] ?: 0.0; l.qty * l.price * p / (100 + p) })
    val count get() = lines.sumOf { it.qty }
    fun qtyOf(id: String) = lines.filter { it.productId == id }.sumOf { it.qty }

    fun add(p: DbRow, d: Double = 1.0) {
        val i = lines.indexOfFirst { it.productId == p.str("id") }
        if (i < 0) { if (d > 0) lines.add(Line(p.str("id"), p.str("name"), d, p.d("price"), p.str("vat_group"))) }
        else {
            val q = round2(lines[i].qty + d)
            if (q <= 0) lines.removeAt(i) else lines[i] = lines[i].copy(qty = q)
        }
    }
    fun step(l: Line, d: Double) {
        val i = lines.indexOfFirst { it.productId == l.productId }
        if (i < 0) return
        val q = round2(lines[i].qty + d)
        if (q <= 0) lines.removeAt(i) else lines[i] = lines[i].copy(qty = q)
    }
    fun body(): JSONObject = JSONObject().put("uid", uid).put("kind", kind).put("table_id", tableId ?: JSONObject.NULL)
        .put("lines", JSONArray(lines.map { JSONObject().put("product_id", it.productId).put("name", it.name).put("qty", it.qty).put("price", it.price).put("vat_group", it.vat) }))

    companion object {
        fun from(o: DbRow, lines: List<DbRow>) = Order(o.str("id"), o.str("kind"), o.s2("table_id"), true, o.str("number"),
            lines.map { Line(it.str("product_id"), it.str("name"), it.d("qty"), it.d("price"), it.str("vat_group")) })
    }
}

fun DbRow.s2(k: String): String? = this[k]?.toString()?.takeIf { it.isNotBlank() }

@Composable
fun PosScreen(initialOrder: Order? = null, initialSheet: Boolean = false, initialModal: String? = null) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val cats = remember(v) { app.read { it.categories() } ?: emptyList() }
    val sellable = remember(v) { app.read { c -> c.products("p.active = 1 AND p.sellable = 1") } ?: emptyList() }
    val tables = remember(v) { app.read { it.tables() } ?: emptyList() }
    val settings = remember(v) { app.read { it.settings() } ?: emptyMap() }
    val openOrders = remember(v) { app.read { it.openOrders() } ?: emptyList() }
    val tablesOn = settings["mode"] != "shop"
    val catById = remember(cats) { cats.associateBy { it.str("id") } }
    val onPos = remember(sellable) { sellable.filter { it.i("on_pos") == 1L } }
    val visibleCats = remember(cats, onPos) { cats.filter { c -> onPos.any { it.str("category_id") == c.str("id") } } }
    var filter by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(initialOrder ?: Order()) }
    var sheet by remember { mutableStateOf(initialSheet) }
    var modal by remember { mutableStateOf(initialModal) } // pay:cash | pay:card | tables | open | unknown:<код> | new:<код>
    var bump by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val role = app.user?.role
    val canAddItems = role in listOf("admin", "manager", "stock")

    val shown = remember(search, filter, onPos, sellable, cats) {
        val s = search.trim().lowercase()
        when {
            s.isNotEmpty() -> sellable.filter { it.str("name").lowercase().contains(s) || it.str("barcode") == s || it.str("code").lowercase() == s }
            filter != null -> onPos.filter { it.str("category_id") == filter }
            else -> {
                val rank = cats.mapIndexed { i, c -> c.str("id") to i }.toMap()
                onPos.sortedWith(compareBy({ rank[it.str("category_id")] ?: 999 }, { it.i("sort") }, { it.str("name") }))
            }
        }
    }

    fun add(p: DbRow, d: Double = 1.0) {
        order.add(p, d)
        if (d > 0) bump = p.str("id") to System.nanoTime()
    }

    fun scanCode(raw: String): Boolean {
        val code = raw.trim()
        if (code.isEmpty()) return false
        val p = sellable.firstOrNull { it.str("barcode") == code || it.str("code") == code } ?: return false
        add(p); toast("${p.str("name")} · ${eur(p.d("price"))}")
        return true
    }

    fun unknown(code: String) {
        if (canAddItems) modal = "unknown:$code" else toast("Няма артикул с баркод $code", true)
    }

    fun onEnter() {
        if (scanCode(search)) { search = ""; return }
        if (shown.size == 1) { add(shown[0]); search = ""; return }
        val s = search.trim()
        if (Regex("^\\d{4,}$").matches(s)) { unknown(s); search = "" }
    }

    fun camera() = ctx.scan { code -> if (!scanCode(code)) unknown(code) }

    fun park() {
        scope.launch {
            runCatching { app.act("POST", "/orders", order.body()) }
                .onSuccess {
                    val t = tables.firstOrNull { it.str("id") == order.tableId }
                    toast(if (t != null) "Сметката на ${t.str("name")} е запазена" else "Сметката е запазена")
                    order = Order(); sheet = false
                }.onFailure { toast(it.message ?: "Грешка", true) }
        }
    }

    fun clearSaved() {
        scope.launch {
            if (order.saved && order.lines.isEmpty()) runCatching { app.act("POST", "/orders/${order.uid}/void") }
            order = Order()
        }
    }

    fun resume(o: DbRow) {
        val lines = app.read { it.orderLines(o.str("id")) } ?: emptyList()
        order = Order.from(o, lines)
        modal = null
    }

    fun pickTable(t: DbRow) {
        val existing = openOrders.firstOrNull { it.str("table_id") == t.str("id") && it.str("id") != order.uid }
        if (existing != null && order.lines.isEmpty()) return resume(existing)
        if (existing != null) { toast("${t.str("name")} вече има отворена сметка", true); return }
        order.tableId = t.str("id"); order.kind = "here"
        modal = null
    }

    val table = tables.firstOrNull { it.str("id") == order.tableId }
    val openCount = openOrders.count { it.str("id") != order.uid }
    val count = order.count

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // горна част
            Column(Modifier.statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    T("Продажба", Type.h1.copy(fontSize = Type.h1.fontSize * 0.92f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("${app.user?.name ?: ""} · ", Type.sub.copy(fontSize = Type.sub.fontSize * 0.96f), C.mute)
                        SyncBadge()
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScanField(search, { search = it }, ::onEnter, ::camera, Modifier.weight(1f))
                    if (tablesOn) Btn("Сметки", { modal = "open" }, icon = "doc", modifier = Modifier.height(46.dp), trailing = if (openCount > 0) ({
                        Spacer(Modifier.width(8.dp)); PillTag("$openCount", PillKind.Acc)
                    }) else null)
                }
            }
            if (search.isEmpty()) LazyRow(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("Всички", filter == null, { filter = null }, count = "${onPos.size}") }
                items(visibleCats, key = { it.str("id") }) { c ->
                    Chip(c.str("name"), filter == c.str("id"), { filter = c.str("id") }, dot = C.cat(c.str("color")), count = "${onPos.count { it.str("category_id") == c.str("id") }}")
                }
            }
            if (shown.isEmpty()) Empty("search", if (search.isNotEmpty()) "Няма такъв артикул" else "Няма артикули за продажба",
                if (search.isNotEmpty()) "Проверете баркода или името." else "Добавете артикули от „Артикули“.")
            else LazyVerticalGrid(
                GridCells.Adaptive(132.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 84.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shown, key = { it.str("id") }) { p ->
                    Tile(p, catById[p.str("category_id")], order.qtyOf(p.str("id")), bump?.takeIf { it.first == p.str("id") }?.second) { add(p) }
                }
            }
        }

        // лентата с поръчката
        Row(
            Modifier.align(Alignment.BottomCenter).padding(start = 14.dp, end = 14.dp, bottom = 12.dp).fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(14.dp), ambientColor = C.pop, spotColor = C.pop).clip(RoundedCornerShape(14.dp)).background(C.acc)
                .pressable({ sheet = true }, scaleTo = 0.985f).padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(
                (if (count > 0) "Поръчка · ${qtyStr(count)} арт." else "Поръчката е празна") + (table?.let { " · ${it.str("name")}" } ?: ""),
                Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 1.07f), C.accInk, Modifier.weight(1f), maxLines = 1,
            )
            T(eur(order.total), Type.numB.copy(fontSize = Type.numB.fontSize * 1.07f), C.accInk)
        }

        Sheet(sheet, { sheet = false }) {
            CartSheet(order, catById, sellable, table, tablesOn,
                onClose = { sheet = false }, onClear = { order.lines.clear() }, onTables = { modal = "tables" },
                onPark = ::park, onPay = { modal = "pay:$it" }, onVoidEmpty = ::clearSaved)
        }

        modal?.let { m ->
            when {
                m.startsWith("pay:") -> PayModal(m.removePrefix("pay:"), order.total, onClose = { modal = null }) { method, tendered ->
                    val body = order.body().put("payment", method).put("tendered", tendered ?: JSONObject.NULL)
                    app.act("POST", "/orders/pay", body)
                    val number = app.read { c -> c.db.get("SELECT number FROM orders WHERE id = ?", order.uid)?.str("number") } ?: ""
                    order = Order(); sheet = false
                    number
                }
                m == "tables" -> TablesModal(tables, openOrders, order, ::pickTable) { modal = null }
                m == "open" -> OpenModal(openOrders.filter { it.str("id") != order.uid }, ::resume) { modal = null }
                m.startsWith("unknown:") -> {
                    val code = m.removePrefix("unknown:")
                    Modal(true, "Няма такъв артикул", { modal = null }, footer = {
                        Btn("Затвори", { modal = null })
                        Btn("Добави нов артикул", { modal = "new:$code" }, kind = BtnKind.Pri, icon = "plus")
                    }) {
                        T("Няма артикул с баркод", Type.body, C.mute)
                        T(code, Type.numB.copy(fontSize = Type.numB.fontSize * 1.4f), C.ink)
                        T("Да го добавим? Баркодът ще е попълнен — остава име и цена.", Type.body, C.mute)
                    }
                }
                m.startsWith("new:") -> ProductEditor(
                    JSONObject().put("barcode", m.removePrefix("new:")),
                    onClose = { modal = null },
                    onSaved = { id ->
                        modal = null
                        app.read { it.product(id) }?.let { p -> if (p.i("sellable") == 1L) { add(p); toast("${p.str("name")} е добавен и маркиран") } }
                    },
                )
                else -> {}
            }
        }
    }
}

/** Полето за баркод/търсене: иконката отваря камерата, Enter от скенер маркира. */
@Composable
fun ScanField(value: String, onChange: (String) -> Unit, onEnter: () -> Unit, onCamera: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "Сканирайте баркод или търсете по име") {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier.height(46.dp).clip(R8).background(if (focused) C.card else C.panel).border(1.dp, if (focused) C.acc else Color.Transparent, R8).padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBtn("barcode", onCamera, tint = C.mute, size = 38.dp)
        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            if (value.isEmpty()) T(placeholder, Type.body.copy(fontSize = Type.body.fontSize * 1.07f), C.faint, maxLines = 1)
            BasicTextField(
                value, onChange, singleLine = true, textStyle = Type.body.copy(fontSize = Type.body.fontSize * 1.07f, color = C.ink), cursorBrush = SolidColor(C.acc),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onEnter() }),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) IconBtn("x", { onChange("") }, tint = C.mute, size = 34.dp, iconSize = 16.dp)
    }
}

/** Плочка на артикул: цветът на категорията, иконка или снимка, цена с моноширинен шрифт. */
@Composable
fun Tile(p: DbRow, cat: DbRow?, q: Double, bumpAt: Long?, onClick: () -> Unit) {
    val low = p.str("type") == "goods" && p.d("min_stock") > 0 && p.d("stock") <= p.d("min_stock")
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bumpAt) { if (bumpAt != null) { scale.snapTo(1.3f); scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) } }
    val img = dataImage(p.s2("image"))
    Box(
        Modifier.clip(R12).background(C.cat(cat?.str("color"))).pressable(onClick, scaleTo = 0.97f).heightIn(min = 112.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (img != null) Image(img, null, Modifier.fillMaxWidth().height(86.dp).clip(R8), contentScale = ContentScale.Crop)
            else Icon(cat?.str("icon") ?: "box", C.ink.copy(alpha = 0.72f), 24.dp)
            T(p.str("name"), Type.tile, C.ink, maxLines = 2)
            Row(verticalAlignment = Alignment.Bottom) {
                T(eur(p.d("price")), Type.num.copy(fontSize = Type.num.fontSize * 1.07f, fontWeight = FontWeight(500)), C.ink, maxLines = 1)
                Spacer(Modifier.width(6.dp).weight(1f))
                T((cat?.str("name") ?: p.str("unit")).uppercase(), Type.small.copy(fontSize = Type.small.fontSize * 0.875f, letterSpacing = Type.label.letterSpacing), C.ink.copy(alpha = 0.55f), maxLines = 1)
            }
        }
        if (low) Box(Modifier.padding(14.dp).size(7.dp).clip(CircleShape).background(C.warn))
        if (q > 0) Box(
            Modifier.align(Alignment.TopEnd).padding(10.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .heightIn(min = 24.dp).widthIn(min = 24.dp).clip(Pill).background(C.acc).padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center,
        ) { T(qtyStr(q), Type.numB.copy(fontSize = Type.numB.fontSize * 0.86f), C.accInk) }
    }
}

/** Пунктирана линия отдолу (между редовете на поръчката). */
fun Modifier.dashedBottom(color: Color) = this.drawBehind {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
}

fun Modifier.dashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp) = this.drawBehind {
    drawRoundRect(color, style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()))
}

@Composable
private fun ColumnScope.CartSheet(
    order: Order, catById: Map<String, DbRow>, sellable: List<DbRow>, table: DbRow?, tablesOn: Boolean,
    onClose: () -> Unit, onClear: () -> Unit, onTables: () -> Unit, onPark: () -> Unit, onPay: (String) -> Unit, onVoidEmpty: () -> Unit,
) {
    val count = order.count
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(order.number?.let { "Сметка № $it" } ?: "Нова поръчка", Type.h2.copy(fontSize = Type.h2.fontSize * 0.9f))
                T(if (count > 0) "${qtyStr(count)} артикула" else "Няма маркирани артикули", Type.small, C.mute)
            }
            if (order.lines.isNotEmpty()) Btn("Изчисти", onClear, kind = BtnKind.Ghost, icon = "trash", small = true)
            IconBtn("x", onClose)
        }
        Seg(KINDS, order.kind, { k -> order.kind = k; if (k != "here") order.tableId = null }, bg = C.bg)
        if (tablesOn && order.kind == "here") Row(
            Modifier.fillMaxWidth().clip(R8).then(if (table != null) Modifier.background(C.accSoft).border(1.dp, C.acc, R8) else Modifier.dashedBorder(C.faint, 8.dp))
                .pressable(onTables).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon("table", if (table != null) C.acc else C.mute, 16.dp)
            T(table?.str("name") ?: "Изберете маса", Type.btn.copy(fontSize = Type.btn.fontSize * 0.93f), if (table != null) C.acc else C.mute, Modifier.weight(1f))
            if (table != null) T("смени", Type.sub.copy(fontWeight = FontWeight(500)), C.acc)
        }
    }
    if (order.lines.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth()) { Empty("barcode", "Празна поръчка", "Докоснете артикул или сканирайте баркод.") }
    else LazyColumn(Modifier.weight(1f).padding(horizontal = 10.dp)) {
        items(order.lines, key = { it.productId }) { l ->
            val p = sellable.firstOrNull { it.str("id") == l.productId }
            val c = catById[p?.str("category_id")]
            var shown by remember { mutableStateOf(!Motion.on) }
            LaunchedEffect(Unit) { shown = true }
            AnimatedVisibility(shown, enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 30 }) {
                Row(Modifier.fillMaxWidth().dashedBottom(C.line).padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Thumb(c?.str("color"), c?.str("icon"), p?.s2("image"), 40.dp)
                    Column(Modifier.weight(1f)) {
                        T(l.name, Type.bodyB, maxLines = 1)
                        T("${eur(l.price)} × ${qtyStr(l.qty)}", Type.num.copy(fontSize = Type.small.fontSize, fontWeight = FontWeight(400)), C.mute)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T(eur(l.qty * l.price), Type.numB)
                        Row(Modifier.clip(Pill).background(C.bg), verticalAlignment = Alignment.CenterVertically) {
                            IconBtn(if (l.qty <= 1) "trash" else "minus", { order.step(l, -1.0) }, size = 28.dp, iconSize = 14.dp)
                            T(qtyStr(l.qty), Type.numB.copy(fontSize = Type.numB.fontSize * 0.93f), C.ink, Modifier.widthIn(min = 22.dp), align = TextAlign.Center)
                            IconBtn("plus", { order.step(l, 1.0) }, size = 28.dp, iconSize = 14.dp)
                        }
                    }
                }
            }
        }
    }
    Divider(color = C.line)
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row { T("в т.ч. ДДС", Type.sub, C.mute, Modifier.weight(1f)); T(eur(order.vat), Type.num.copy(fontSize = Type.sub.fontSize), C.mute) }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Общо", Type.h1.copy(fontSize = Type.h1.fontSize * 1.08f), C.ink, Modifier.weight(1f))
            T(eur(order.total), Type.kpi.copy(fontSize = Type.kpi.fontSize * 1.08f), C.ink)
        }
    }
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val has = order.lines.isNotEmpty()
        if (tablesOn && (order.tableId != null || order.saved)) Btn("Запази сметката", onPark, Modifier.fillMaxWidth(), icon = "park", enabled = has)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("В брой", { onPay("cash") }, Modifier.weight(1f), icon = "cash", big = true, enabled = has)
            Btn("С карта", { onPay("card") }, Modifier.weight(1f), kind = BtnKind.Pri, icon = "card", big = true, enabled = has)
        }
        if (order.saved && !has) Btn("Анулирай празната сметка", onVoidEmpty, Modifier.fillMaxWidth(), kind = BtnKind.Danger)
    }
}

/** Плащане и потвърждение (PayModal на сайта). onPay връща номера на бележката. */
@Composable
fun PayModal(initial: String, total: Double, onClose: () -> Unit, onPay: suspend (String, Double?) -> String) {
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf(initial) }
    var given by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<Triple<String, Double, Double>?>(null) } // номер, сума, ресто
    val tendered = if (given.isEmpty()) total else parseNum(given)
    val change = round2(tendered - total)
    val quick = listOf(Math.ceil(total), Math.ceil(total / 5) * 5, Math.ceil(total / 10) * 10, Math.ceil(total / 20) * 20, 50.0, 100.0).filter { it >= total }.distinct().take(5)

    LaunchedEffect(done) { if (done != null) { kotlinx.coroutines.delay(6000); onClose() } }

    val d = done
    if (d != null) {
        Modal(true, "Продажбата е приключена", onClose, footer = { Btn("Нова продажба", onClose, Modifier.weight(1f), kind = BtnKind.Pri, big = true) }) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp).size(64.dp).clip(CircleShape).background(C.okSoft), contentAlignment = Alignment.Center) {
                Icon("check", C.ok, 30.dp, stroke = 2.4f)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(if (d.third > 0) "Ресто" else if (method == "card") "Платено с карта" else "Платено в брой")
                T(eur(if (d.third > 0) d.third else d.second), Type.big)
            }
            T("Бележка № ${d.first}. Касовият апарат ще се свърже в следващ етап.", Type.sub, C.mute, Modifier.fillMaxWidth(), align = TextAlign.Center)
        }
        return
    }

    Modal(true, "Плащане", onClose, footer = {
        Btn("Назад", onClose)
        Btn(if (busy) "Обработва…" else "Приключи ${eur(total)}", {
            if (method == "cash" && change < 0) { toast("Получената сума е по-малка от дължимата", true); return@Btn }
            busy = true
            scope.launch {
                runCatching { onPay(method, if (method == "cash") tendered else null) }
                    .onSuccess { done = Triple(it, total, if (method == "cash") change else 0.0) }
                    .onFailure { toast(it.message ?: "Грешка", true) }
                busy = false
            }
        }, Modifier.weight(1f), kind = BtnKind.Pri, big = true, icon = if (method == "cash") "cash" else "card", enabled = !busy && !(method == "cash" && change < 0))
    }) {
        Seg(listOf("cash" to "В брой", "card" to "С карта"), method, { method = it })
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("За плащане")
            T(eur(total), Type.big)
        }
        if (method == "cash") {
            Field("Получени") {
                Input(given, { s -> if (s.all { it.isDigit() || it == ',' || it == '.' }) given = s }, Modifier.fillMaxWidth(), money(total),
                    KeyboardType.Decimal, numeric = true, textStyle = Type.num.copy(fontSize = Type.num.fontSize * 1.57f), minHeight = 56.dp)
            }
            val keys = listOf<Double?>(null) + quick
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { v ->
                        val on = if (v == null) given.isEmpty() else given.isNotEmpty() && parseNum(given) == v
                        Box(Modifier.weight(1f).clip(R10).background(if (on) C.acc else C.panel).pressable({ given = if (v == null) "" else qtyStr(v) }, scaleTo = 0.96f).padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            T(if (v == null) "Точно" else "${qtyStr(v)} €", if (v == null) Type.btn else Type.num.copy(fontSize = Type.num.fontSize * 1.14f), if (on) C.accInk else C.ink)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(if (change < 0) "Не достигат" else "Ресто", Type.h2.copy(fontSize = Type.h2.fontSize * 1.05f), if (change < 0) C.bad else C.ink, Modifier.weight(1f))
                T(eur(Math.abs(change)), Type.kpi.copy(fontSize = Type.kpi.fontSize * 0.83f), if (change < 0) C.bad else C.ink)
            }
        } else T("Прекарайте картата през банковия терминал и потвърдете, когато плащането е одобрено.", Type.body, C.mute, Modifier.fillMaxWidth(), align = TextAlign.Center)
    }
}

@Composable
private fun TablesModal(tables: List<DbRow>, open: List<DbRow>, current: Order, onPick: (DbRow) -> Unit, onClose: () -> Unit) {
    val zones = tables.map { it.str("zone") }.distinct()
    Modal(true, "Изберете маса", onClose) {
        if (tables.isEmpty()) Empty("table", "Няма въведени маси", "Добавете маси от „Настройки“.")
        zones.forEach { z ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Label(z, Modifier.padding(top = 6.dp))
                tables.filter { it.str("zone") == z }.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { t ->
                            val o = open.firstOrNull { it.str("table_id") == t.str("id") && it.str("id") != current.uid }
                            val mine = current.tableId == t.str("id")
                            val busy = o != null || mine
                            Column(
                                Modifier.weight(1f).heightIn(min = 92.dp).clip(R12).background(if (busy) C.accSoft else C.card).border(1.dp, if (busy) C.acc else C.line, R12)
                                    .pressable({ onPick(t) }).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                T(t.str("name"), Type.h3)
                                T(if (mine) "текуща" else if (o != null) "${eur(o.d("total"))} · ${fmtTime(o.str("opened_at"))}" else "свободна",
                                    if (o != null) Type.numB.copy(fontSize = Type.small.fontSize) else Type.sub, if (busy) C.acc else C.mute)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenModal(list: List<DbRow>, onResume: (DbRow) -> Unit, onClose: () -> Unit) {
    Modal(true, "Отворени сметки", onClose) {
        if (list.isEmpty()) Empty("doc", "Няма отворени сметки", "Изберете маса и натиснете „Запази сметката“.")
        else Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
            list.forEachIndexed { i, o ->
                if (i > 0) Divider()
                Row(Modifier.fillMaxWidth().pressable({ onResume(o) }, scaleTo = 0.99f).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("№ ${o.str("number")} · ${o.s2("table_name") ?: if (o.str("kind") == "takeaway") "За вкъщи" else if (o.str("kind") == "delivery") "Доставка" else "На място"}", Type.bodyB, maxLines = 1)
                        T("${fmtTime(o.str("opened_at"))} · ${o.str("user_name")}", Type.sub, C.mute, maxLines = 1)
                    }
                    T(eur(o.d("total")), Type.numB)
                }
            }
        }
    }
}
