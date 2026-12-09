package bg.ivo.shop.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.VAT
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.CardTitle
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Drawer
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Grid2
import bg.ivo.shop.ui.Ic
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.Input
import bg.ivo.shop.ui.Kpi
import bg.ivo.shop.ui.Modal
import bg.ivo.shop.ui.Page
import bg.ivo.shop.ui.PageHead
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.R8
import bg.ivo.shop.ui.Rise
import bg.ivo.shop.ui.Seg
import bg.ivo.shop.ui.Select
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Tabs
import bg.ivo.shop.ui.Thumb
import bg.ivo.shop.ui.Toggle
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.dataImage
import bg.ivo.shop.ui.dec
import bg.ivo.shop.ui.eur
import bg.ivo.shop.ui.money
import bg.ivo.shop.ui.parseNum
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.qtyStr
import bg.ivo.shop.ui.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

val TYPE = linkedMapOf("goods" to "Стока", "recipe" to "Рецепта", "combo" to "Комбо меню", "service" to "Услуга")
val TYPE_HINT = mapOf(
    "goods" to "Води се в склада: доставя се и се продава или влага в рецепти.",
    "recipe" to "При продажба изписва съставките от склада.",
    "combo" to "Няколко артикула на обща цена. Изписва всеки от тях.",
    "service" to "Продава се, но не се води в склада.",
)
val UNITS = listOf("бр.", "кг", "г", "л", "мл", "пак.", "порция")

@Composable
fun ProductsScreen() {
    val app = LocalApp.current
    val v = app.version
    val products = remember(v) { app.read { it.products() } ?: emptyList() }
    val cats = remember(v) { app.read { it.categories() } ?: emptyList() }
    var tab by remember { mutableStateOf("items") }
    var q by remember { mutableStateOf("") }
    var fCat by remember { mutableStateOf("") }
    var fType by remember { mutableStateOf("") }
    var edit by remember { mutableStateOf<String?>(null) } // id или "new"
    val canDelete = app.user?.role != "stock"

    val list = products.filter { p ->
        val s = q.trim().lowercase()
        (s.isEmpty() || p.str("name").lowercase().contains(s) || p.str("barcode").contains(s) || p.str("code").lowercase() == s) &&
            (fCat.isEmpty() || p.str("category_id") == fCat) && (fType.isEmpty() || p.str("type") == fType)
    }

    Box(Modifier.fillMaxSize()) {
        Page {
            PageHead("Артикули", "Номенклатура, рецепти, комбо менюта и категории", actions = if (tab == "items") ({
                Btn("Нов артикул", { edit = "new" }, kind = BtnKind.Pri, icon = "plus")
            }) else null)
            Tabs(listOf("items" to "Артикули ${products.size}", "cats" to "Категории ${cats.size}"), tab, { tab = it })
            if (tab == "items") {
                Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Input(q, { q = it }, Modifier.fillMaxWidth(), "Име, код или баркод", leading = "search")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Select(fCat, listOf("" to "Всички категории") + cats.map { it.str("id") to it.str("name") }, { fCat = it }, Modifier.weight(1f))
                        Select(fType, listOf("" to "Всички видове") + TYPE.toList(), { fType = it }, Modifier.weight(1f))
                    }
                }
                if (list.isEmpty()) Empty("items", "Няма намерени артикули", "Променете търсенето или добавете нов артикул.")
                else Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                    list.forEachIndexed { i, p ->
                        if (i > 0) Divider()
                        val c = cats.firstOrNull { it.str("id") == p.str("category_id") }
                        val low = p.str("type") == "goods" && p.d("min_stock") > 0 && p.d("stock") < p.d("min_stock")
                        Row(Modifier.fillMaxWidth().pressable({ edit = p.str("id") }, scaleTo = 0.99f).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Thumb(c?.str("color"), c?.str("icon"), p.s2("image"))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                T(p.str("name"), Type.bodyB, maxLines = 2)
                                T((c?.str("name") ?: "Без категория") + if (p.i("sellable") == 0L) " · не се продава" else "", Type.sub.copy(fontSize = Type.sub.fontSize * 0.96f), C.mute, maxLines = 1)
                                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PillTag(TYPE[p.str("type")] ?: "", if (p.str("type") == "goods") PillKind.Plain else PillKind.Acc)
                                    if (p.str("type") == "goods") PillTag("${qtyStr(p.d("stock"))} ${p.str("unit")}", if (low) PillKind.Warn else PillKind.Plain)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            T(if (p.i("sellable") == 1L) eur(p.d("price")) else "—", Type.num, if (p.i("sellable") == 1L) C.ink else C.faint)
                        }
                    }
                }
            } else Categories(cats, products)
        }
        if (edit != null) ProductEditor(id = edit.takeIf { it != "new" }, prefill = JSONObject().apply { if (fCat.isNotEmpty()) put("category_id", fCat) },
            canDelete = canDelete, onClose = { edit = null }, onSaved = { edit = null })
    }
}

class Comp(val id: String, qty: String) { var qty by mutableStateOf(qty) }

private fun resize(bmp: Bitmap, max: Int = 480): String {
    val s = minOf(1f, max.toFloat() / maxOf(bmp.width, bmp.height))
    val b = Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt().coerceAtLeast(1), (bmp.height * s).toInt().coerceAtLeast(1), true)
    val out = ByteArrayOutputStream()
    @Suppress("DEPRECATION") b.compress(Bitmap.CompressFormat.WEBP, 82, out)
    return "data:image/webp;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

/** Редакторът на артикул (Editor на сайта). prefill попълва нов артикул, напр. баркод от скенера. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditor(prefill: JSONObject = JSONObject(), onClose: () -> Unit, onSaved: (String) -> Unit, id: String? = null, canDelete: Boolean = true) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val item = remember(id) { id?.let { i -> app.read { it.product(i) } } }
    val cats = remember { app.read { it.categories() } ?: emptyList() }
    val products = remember { app.read { it.products() } ?: emptyList() }
    val byId = remember(products) { products.associateBy { it.str("id") } }

    fun pv(k: String, def: String = "") = item?.s2(k) ?: prefill.optString(k, def).takeIf { prefill.has(k) } ?: def
    var name by remember { mutableStateOf(pv("name")) }
    var type by remember { mutableStateOf(pv("type", "goods")) }
    var cat by remember { mutableStateOf(pv("category_id")) }
    var unit by remember { mutableStateOf(pv("unit", "бр.")) }
    var barcode by remember { mutableStateOf(pv("barcode")) }
    var code by remember { mutableStateOf(pv("code")) }
    var price by remember { mutableStateOf(item?.let { money(it.d("price")).replace("\u00A0", "") } ?: "0,00") }
    var vat by remember { mutableStateOf(pv("vat_group", "Б")) }
    var min by remember { mutableStateOf(item?.let { dec(it.d("min_stock")) } ?: "0") }
    var sellable by remember { mutableStateOf(item?.let { it.i("sellable") == 1L } ?: true) }
    var onPos by remember { mutableStateOf(item?.let { it.i("on_pos") == 1L } ?: true) }
    var image by remember { mutableStateOf(item?.s2("image")) }
    val comps = remember { mutableStateListOf<Comp>().apply { id?.let { i -> app.read { it.components(i) } }?.forEach { add(Comp(it.str("component_id"), dec(it.d("qty")))) } } }
    var busy by remember { mutableStateOf(false) }
    var confirmDel by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val composite = type == "recipe" || type == "combo"
    val c = cats.firstOrNull { it.str("id") == cat }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val src = ImageDecoder.createSource(ctx.contentResolver, uri)
                    resize(ImageDecoder.decodeBitmap(src) { dec, _, _ -> dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE })
                }
            }.onSuccess { image = it }.onFailure { toast("Снимката не може да се прочете", true) }
        }
    }

    val cost = if (composite) comps.sumOf { (byId[it.id]?.d("cost") ?: 0.0) * parseNum(it.qty) } else item?.d("cost") ?: 0.0
    val net = parseNum(price) / (1 + (VAT[vat] ?: 0.0) / 100)
    val markup = if (cost > 0) Math.round((net - cost) / cost * 100) else null
    val comboSum = if (type == "combo") comps.sumOf { (byId[it.id]?.d("price") ?: 0.0) * parseNum(it.qty) } else 0.0

    fun save() {
        busy = true
        val body = JSONObject().put("name", name.trim()).put("type", type).put("category_id", cat.ifEmpty { null } ?: JSONObject.NULL)
            .put("unit", unit).put("barcode", barcode.trim().ifEmpty { null } ?: JSONObject.NULL).put("code", code.trim().ifEmpty { null } ?: JSONObject.NULL)
            .put("price", parseNum(price)).put("vat_group", vat).put("min_stock", parseNum(min)).put("sellable", if (sellable) 1 else 0).put("on_pos", if (onPos) 1 else 0)
            .put("image", image ?: JSONObject.NULL)
            .put("components", JSONArray(if (composite) comps.map { JSONObject().put("id", it.id).put("qty", parseNum(it.qty)) } else emptyList<JSONObject>()))
        scope.launch {
            runCatching { if (id != null) { app.act("PUT", "/products/$id", body); id } else app.act("POST", "/products", body) as String }
                .onSuccess { toast(if (id != null) "Артикулът е записан" else "Артикулът е добавен"); onSaved(it) }
                .onFailure { toast(it.message ?: "Грешка", true) }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Drawer(true, if (id != null) name.ifEmpty { "Артикул" } else "Нов артикул", onClose, footer = {
            if (id != null && canDelete) {
                if (confirmDel) {
                    Btn("Да, изтрий", { scope.launch { runCatching { app.act("DELETE", "/products/$id") }.onSuccess { toast("Артикулът е изтрит"); onClose() }.onFailure { toast(it.message ?: "", true) } } }, kind = BtnKind.Danger)
                    Btn("Не", { confirmDel = false }, kind = BtnKind.Ghost)
                } else Btn(null, { confirmDel = true }, kind = BtnKind.Ghost, icon = "trash")
            }
            Spacer(Modifier.weight(1f))
            Btn("Откажи", onClose)
            Btn(if (busy) "Записва…" else "Запиши", { save() }, kind = BtnKind.Pri, enabled = !busy && name.isNotBlank())
        }) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(120.dp).clip(R12).background(C.cat(c?.str("color"))).pressable({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }), contentAlignment = Alignment.Center) {
                    val img = dataImage(image)
                    if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(c?.str("icon") ?: "image", C.ink.copy(alpha = 0.7f), 34.dp)
                    Box(Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).background(Color(0xB31C1E23)).padding(4.dp), contentAlignment = Alignment.Center) {
                        T(if (image != null) "Смени" else "Снимка", Type.small.copy(fontWeight = FontWeight(600)), Color.White)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Име") { Input(name, { name = it }, Modifier.fillMaxWidth(), "напр. Капучино") }
                    if (image != null) Btn("Махни снимката", { image = null }, kind = BtnKind.Ghost, small = true)
                }
            }
            Field("Вид", hint = TYPE_HINT[type]) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Seg(TYPE.toList().take(2), type, { type = it })
                    Seg(TYPE.toList().drop(2), type, { type = it })
                }
            }
            Field("Категория") { Select(cat, listOf("" to "Без категория") + cats.map { it.str("id") to it.str("name") }, { cat = it }, Modifier.fillMaxWidth()) }
            Field("Мярка") { Select(unit, (listOf(unit) + UNITS).distinct().map { it to it }, { unit = it }, Modifier.fillMaxWidth()) }
            Field("Баркод") {
                Input(barcode, { barcode = it }, Modifier.fillMaxWidth(), "Сканирайте тук", KeyboardType.Number, numeric = true,
                    trailing = { IconBtn("barcode", { ctx.scan { barcode = it } }, tint = C.acc, size = 38.dp) })
            }
            Field("Код") { Input(code, { code = it }, Modifier.fillMaxWidth(), "Вътрешен код") }
            Field("Продажна цена с ДДС") { Input(price, { price = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Decimal, numeric = true, enabled = sellable) }
            Field("ДДС група") { Select(vat, VAT.map { (k, p) -> k to "$k · ${p.toInt()}%" }, { vat = it }, Modifier.fillMaxWidth()) }
            if (type == "goods") Field("Мин. наличност") { Input(min, { min = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Decimal, numeric = true) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Toggle("Продава се", sellable, { sellable = it; if (!it) onPos = false })
                Toggle("Бутон в касата", onPos, { onPos = it }, enabled = sellable)
            }
            if (composite) Card(padding = 14.dp) {
                CardTitle(if (type == "recipe") "Съставки за 1 порция" else "Съдържание на менюто")
                Btn(if (type == "recipe") "Добави суровина" else "Добави артикул", { picking = true }, Modifier.fillMaxWidth(), icon = "plus")
                comps.forEachIndexed { i, cp ->
                    val p = byId[cp.id]
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) { T(p?.str("name") ?: "", Type.bodyB, maxLines = 2); T(p?.str("unit") ?: "", Type.small, C.mute) }
                        Input(cp.qty, { cp.qty = it }, Modifier.width(84.dp), keyboard = KeyboardType.Decimal, numeric = true)
                        T(if (type == "combo") eur((p?.d("price") ?: 0.0) * parseNum(cp.qty)) else money((p?.d("cost") ?: 0.0) * parseNum(cp.qty)), Type.num, C.ink, Modifier.width(70.dp), align = androidx.compose.ui.text.style.TextAlign.End)
                        IconBtn("x", { comps.removeAt(i) }, size = 32.dp, iconSize = 16.dp)
                    }
                }
                if (type == "combo" && comboSum > 0) PillTag("Поотделно ${eur(comboSum)} · отстъпка ${eur(comboSum - parseNum(price))}", PillKind.Ok, Modifier.padding(top = 12.dp))
            }
            if (sellable) Grid2(listOf(
                { m -> Kpi("Себестойност", money(cost), m, if (composite) "по съставките" else "средна доставна") },
                { m -> Kpi("Цена без ДДС", money(net), m) },
                { m -> Kpi("Надценка", markup?.let { "$it%" } ?: "—", m) },
            ))
        }
        if (picking) ProductPickerModal(
            products.filter { it.str("id") != id && (type != "combo" || it.i("sellable") == 1L) },
            if (type == "combo") "price" else "cost", onClose = { picking = false },
        ) { p -> if (comps.none { it.id == p.str("id") }) comps.add(Comp(p.str("id"), "1")); picking = false }
    }
}

/** Избор на артикул: търсене по име или баркод, или сканиране (ProductPicker на сайта). */
@Composable
fun ProductPickerModal(products: List<DbRow>, showPrice: String = "cost", title: String = "Изберете артикул", onClose: () -> Unit, onPick: (DbRow) -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val s = q.trim().lowercase()
    val exact = if (s.isEmpty()) emptyList() else products.filter { it.str("barcode") == s || it.str("code").lowercase() == s }
    val list = exact.ifEmpty { products.filter { s.isEmpty() || it.str("name").lowercase().contains(s) }.take(60) }
    Modal(true, title, onClose) {
        Input(q, { q = it }, Modifier.fillMaxWidth(), "Артикул: име или баркод", leading = "search",
            trailing = { IconBtn("barcode", { ctx.scan { code -> products.firstOrNull { it.str("barcode") == code || it.str("code") == code }?.let(onPick) ?: toast("Няма артикул с баркод $code", true) } }, tint = C.acc, size = 38.dp) })
        if (list.isEmpty()) Empty("search", "Нищо не е намерено")
        else Column(Modifier.clip(R8).background(C.card).border(1.dp, C.line, R8)) {
            list.forEachIndexed { i, p ->
                if (i > 0) Divider()
                Row(Modifier.fillMaxWidth().pressable({ onPick(p) }, scaleTo = 0.99f).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(p.str("name"), Type.body, C.ink, Modifier.weight(1f), maxLines = 2)
                    Spacer(Modifier.width(10.dp))
                    T(if (showPrice == "cost") "${qtyStr(p.d("stock"))} ${p.str("unit")}" else eur(p.d("price")), Type.num.copy(fontSize = Type.small.fontSize), C.mute)
                }
            }
        }
    }
}

// ---------------- категории ----------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Categories(cats: List<DbRow>, products: List<DbRow>) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf<JSONObject?>(null) }

    fun move(i: Int, d: Int) {
        val j = i + d
        if (j < 0 || j >= cats.size) return
        val order = cats.toMutableList(); val t = order[i]; order[i] = order[j]; order[j] = t
        scope.launch { order.forEachIndexed { k, x -> runCatching { app.act("PUT", "/categories/${x.str("id")}", JSONObject().put("sort", k + 1)) } } }
    }

    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.End) {
        Btn("Нова категория", { edit = JSONObject().put("name", "").put("color", bg.ivo.shop.ui.C.cats.keys.toList()[cats.size % 10]).put("icon", "box") }, kind = BtnKind.Pri, icon = "plus")
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cats.forEachIndexed { i, c ->
            Rise(i) {
                Column(Modifier.fillMaxWidth().clip(R12).background(C.cat(c.str("color"))).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(c.str("icon"), C.ink.copy(alpha = 0.72f), 24.dp)
                    T(c.str("name"), Type.tile)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("${products.count { it.str("category_id") == c.str("id") }} артикула".uppercase(), Type.small.copy(fontSize = Type.small.fontSize * 0.875f, letterSpacing = Type.label.letterSpacing), C.ink.copy(alpha = 0.55f), Modifier.weight(1f))
                        IconBtn("up", { move(i, -1) }, size = 30.dp, iconSize = 15.dp, enabled = i > 0)
                        IconBtn("down", { move(i, 1) }, size = 30.dp, iconSize = 15.dp, enabled = i < cats.size - 1)
                        Btn("Промени", { edit = JSONObject().put("id", c.str("id")).put("name", c.str("name")).put("color", c.str("color")).put("icon", c.str("icon")) }, kind = BtnKind.Ghost, small = true)
                    }
                }
            }
        }
    }
    edit?.let { e ->
        var name by remember(e) { mutableStateOf(e.optString("name")) }
        var color by remember(e) { mutableStateOf(e.optString("color")) }
        var icon by remember(e) { mutableStateOf(e.optString("icon")) }
        val cid = e.optString("id").ifEmpty { null }
        Modal(true, if (cid != null) "Категория" else "Нова категория", { edit = null }, footer = {
            if (cid != null) Btn("Изтрий", {
                scope.launch { runCatching { app.act("DELETE", "/categories/$cid") }.onSuccess { edit = null; toast("Категорията е изтрита") }.onFailure { toast(it.message ?: "", true) } }
            }, kind = BtnKind.Ghost, icon = "trash")
            Spacer(Modifier.weight(1f))
            Btn("Откажи", { edit = null })
            Btn("Запиши", {
                val body = JSONObject().put("name", name.trim()).put("color", color).put("icon", icon)
                scope.launch {
                    runCatching { if (cid != null) app.act("PUT", "/categories/$cid", body) else app.act("POST", "/categories", body.put("sort", cats.size + 1)) }
                        .onSuccess { edit = null; toast("Категорията е записана") }.onFailure { toast(it.message ?: "", true) }
                }
            }, kind = BtnKind.Pri, enabled = name.isNotBlank())
        }) {
            Field("Име") { Input(name, { name = it }, Modifier.fillMaxWidth()) }
            Field("Цвят на бутоните") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    C.cats.forEach { (k, col) ->
                        Box(Modifier.size(32.dp).clip(R8).background(col).border(2.dp, if (color == k) C.ink else Color.Transparent, R8).pressable({ color = k }, scaleTo = 0.9f))
                    }
                }
            }
            Field("Икона") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Ic.CAT_ICONS.forEach { ic ->
                        val on = icon == ic
                        Box(Modifier.size(38.dp).clip(R8).background(if (on) C.accSoft else C.card).border(1.dp, if (on) C.acc else C.line, R8).pressable({ icon = ic }, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                            Icon(ic, if (on) C.acc else C.ink, 20.dp)
                        }
                    }
                }
            }
            Column(Modifier.width(170.dp).clip(R12).background(C.cat(color)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, C.ink.copy(alpha = 0.72f), 24.dp)
                T(name.ifEmpty { "Пример" }, Type.tile)
                Row { T("2,40 €", Type.num.copy(fontSize = Type.num.fontSize * 1.07f), C.ink, Modifier.weight(1f)); T(name.uppercase(), Type.small.copy(fontSize = Type.small.fontSize * 0.875f), C.ink.copy(alpha = 0.55f), maxLines = 1) }
            }
        }
    }
}

