@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package bg.ivo.shop.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import bg.ivo.shop.BuildConfig
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Pin
import bg.ivo.shop.data.ROLES
import bg.ivo.shop.data.ROLE_NAME
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.UpdateInfo
import bg.ivo.shop.data.Updater
import bg.ivo.shop.data.d
import bg.ivo.shop.data.i
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.toast
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.CategoryColors
import bg.ivo.shop.ui.Chip
import bg.ivo.shop.ui.Empty
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Header
import bg.ivo.shop.ui.Ic
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.ListRow
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.Palettes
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
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun MoreScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val u = app.user
    val role = u?.role
    val cfg = app.config
    val s = app.sync
    val company = remember(app.version) { app.read { it.settings()["company_name"] } ?: "" }
    Column(Modifier.fillMaxSize()) {
        Header("Още", company.ifEmpty { "Каса и склад" })
        Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(p.primary), contentAlignment = Alignment.Center) { T(initials(u?.name ?: "?"), Type.button, p.onPrimary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(u?.name ?: "", Type.heading, p.ink)
                        T(ROLE_NAME[role] ?: "", Type.caption, p.inkMuted)
                    }
                    Btn("Смени", { app.logout() }, kind = BtnKind.Soft, icon = "logout", height = 42.dp)
                }
            }
            UpdateCard()
            if (cfg?.mode == "github") Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (s.state == "error" || s.state == "offline") "cloudoff" else "cloud", if (s.state == "error") p.danger else p.primaryText, 24.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T("${cfg.owner}/${cfg.repo}", Type.button, p.ink, maxLines = 1)
                        T(when (s.state) {
                            "syncing" -> "Синхронизирам…"
                            "ok" -> if (s.pending > 0) "${s.pending} промени чакат" else "Всичко е синхронизирано"
                            "offline" -> "Няма интернет — продажбите се пазят и ще се качат после"
                            "error" -> s.message
                            else -> "Устройство: ${cfg.deviceName}"
                        }, Type.caption, if (s.state == "error") p.danger else p.inkMuted)
                    }
                    IconBtn("sync", { app.syncNow() }, p.primarySoft, p.onPrimarySoft, 40.dp)
                }
            } else if (cfg?.mode == "demo") ListRow("Пробен режим", "Данните са само на този телефон. Свържи с GitHub, за да работиш истински.", "store", p.primarySoft, p.onPrimarySoft)

            SectionTitle("Обектът")
            if (role in listOf("admin", "manager", "stock")) ListRow("Артикули", "Стоки, рецепти, менюта и цени", "tag", onClick = { nav.open(Page("products")) }) { Icon("chev", p.inkMuted, 20.dp) }
            if (role == "admin") ListRow("Служители", "Хора, роли и ПИН кодове", "users", onClick = { nav.open(Page("users")) }) { Icon("chev", p.inkMuted, 20.dp) }
            ListRow("Настройки", "Обект, тема на приложението", "palette", onClick = { nav.open(Page("settings")) }) { Icon("chev", p.inkMuted, 20.dp) }

            SectionTitle("Устройства")
            if (cfg?.mode == "github" && role == "admin") ListRow("Свържи друго устройство", "Покажи QR код — сканира се и готово", "qr", onClick = { nav.open(Page("link")) }) { Icon("chev", p.inkMuted, 20.dp) }
            var askDisconnect by remember { mutableStateOf(false) }
            ListRow(if (cfg?.mode == "demo") "Излез от пробния режим" else "Прекъсни връзката", "Данните на това устройство се изтриват. В GitHub остават.", "link",
                p.dangerSoft, p.danger, onClick = { askDisconnect = !askDisconnect })
            AnimatedVisibility(askDisconnect) {
                Card(color = p.dangerSoft) {
                    T(if (s.pending > 0) "Внимание: ${s.pending} промени още не са качени и ще се загубят!" else "Сигурен ли си?", Type.body, p.danger)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Btn("Не", { askDisconnect = false }, Modifier.weight(1f), BtnKind.Surface)
                        Btn("Да", { app.disconnect() }, Modifier.weight(1f), BtnKind.Danger)
                    }
                }
            }
            T("Разработено от Ивайло Анастасов · версия ${BuildConfig.VERSION_NAME}", Type.caption, p.inkMuted, Modifier.fillMaxWidth().padding(vertical = 16.dp),
                align = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** Проверка за нова версия в GitHub и инсталиране отгоре. */
@Composable
fun UpdateCard() {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var state by remember { mutableStateOf("idle") } // idle, checking, none, found, downloading
    var progress by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { Updater.check(ctx)?.let { info = it; state = "found" } }
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon("download", if (state == "found") p.accent else p.primaryText, 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(if (state == "found") "Има нова версия ${info?.version}" else "Версия ${BuildConfig.VERSION_NAME}", Type.button, p.ink)
                T(when (state) {
                    "checking" -> "Проверявам…"
                    "none" -> "Имаш най-новата версия"
                    "found" -> "Свали я и я сложи отгоре — данните остават"
                    "downloading" -> "Свалям… ${(progress * 100).toInt()}%"
                    else -> "Провери дали има по-нова"
                }, Type.caption, p.inkMuted)
            }
        }
        if (state == "downloading") {
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(p.primarySoft)) {
                Box(Modifier.fillMaxWidth(progress).height(6.dp).clip(CircleShape).background(p.primary))
            }
        }
        Spacer(Modifier.height(10.dp))
        if (state == "found") Btn("Обнови", {
            val i = info ?: return@Btn
            if (!Updater.canInstall(ctx)) { ctx.toast("Разреши инсталиране от това приложение и натисни пак"); Updater.openInstallPermission(ctx); return@Btn }
            state = "downloading"
            scope.launch {
                val f = Updater.download(ctx, i) { progress = it }
                if (f != null) Updater.install(ctx, f) else ctx.toast("Свалянето не успя")
                state = "found"
            }
        }, Modifier.fillMaxWidth(), icon = "download", height = 46.dp)
        else Btn("Провери за обновяване", {
            state = "checking"
            scope.launch { val r = Updater.check(ctx); info = r; state = if (r != null) "found" else "none" }
        }, Modifier.fillMaxWidth(), BtnKind.Soft, icon = "sync", enabled = state != "checking" && state != "downloading", height = 46.dp)
    }
}

// ---------------- артикули ----------------
val PRODUCT_TYPES = linkedMapOf("goods" to "Стока", "recipe" to "Рецепта", "combo" to "Комбо меню", "service" to "Услуга")

@Composable
fun ProductsScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val v = app.version
    val all = remember(v) { app.read { it.products() } ?: emptyList() }
    val cats = remember(v) { app.read { it.categories() } ?: emptyList() }
    var q by remember { mutableStateOf("") }
    var type by remember { mutableStateOf<String?>(null) }
    val qq = q.trim().lowercase()
    val list = all.filter { (type == null || it.str("type") == type) && (qq.isEmpty() || it.str("name").lowercase().contains(qq) || it.str("barcode") == qq) }
    val catBy = cats.associateBy { it.str("id") }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("Артикули", "${all.size} в номенклатурата", onBack = { nav.back() }) {
                IconBtn("plus", { nav.open(Page("product")) }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
            }
            SearchBox(q, { q = it }, "Търси артикул или баркод", Modifier.padding(horizontal = 16.dp).offset(y = (-30).dp))
            FlowRow(Modifier.offset(y = (-18).dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Всички", type == null, { type = null })
                PRODUCT_TYPES.forEach { (k, label) -> Chip(label, type == k, { type = if (type == k) null else k }) }
            }
            if (list.isEmpty()) Empty("tag", "Няма артикули", "Натисни + горе, за да добавиш първия.")
            else LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(list, key = { _, it -> it.str("id") }) { i, pr ->
                    val c = catBy[pr.str("category_id")]
                    Rise(i) {
                        ListRow(
                            pr.str("name"), listOfNotNull(PRODUCT_TYPES[pr.str("type")], c?.str("name"), if (pr.i("sellable") == 0L) "не се продава" else null).joinToString(" · "),
                            Ic.forCategory(c?.str("icon")), if (p.categoryTint) CategoryColors[c?.str("color")] else null, if (p.categoryTint) p.ink else null,
                            onClick = { nav.open(Page("product", pr.str("id"))) },
                        ) { if (pr.i("sellable") == 1L) T(eur(pr.d("price")), Type.button, p.ink) }
                    }
                }
            }
        }
    }
}

class CompLine(val id: String, val name: String, val unit: String, qty: String) { var qty by mutableStateOf(qty) }

@Composable
fun ProductEditScreen(nav: Nav, id: String?) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val orig = remember(id) { id?.let { i -> app.read { it.product(i) } } }
    val cats = remember(app.version) { app.read { it.categories() } ?: emptyList() }
    var name by remember { mutableStateOf(orig?.str("name") ?: "") }
    var type by remember { mutableStateOf(orig?.str("type") ?: "goods") }
    var cat by remember { mutableStateOf(orig?.s2("category_id")) }
    var price by remember { mutableStateOf(orig?.let { if (it.d("price") != 0.0) String.format(java.util.Locale.US, "%.2f", it.d("price")).replace('.', ',') else "" } ?: "") }
    var unit by remember { mutableStateOf(orig?.str("unit") ?: "бр.") }
    var barcode by remember { mutableStateOf(orig?.s2("barcode") ?: "") }
    var vat by remember { mutableStateOf(orig?.str("vat_group") ?: "Б") }
    var min by remember { mutableStateOf(orig?.let { if (it.d("min_stock") != 0.0) qtyStr(it.d("min_stock")) else "" } ?: "") }
    var sellable by remember { mutableStateOf(orig?.i("sellable")?.let { it == 1L } ?: true) }
    val comps = remember {
        mutableStateListOf<CompLine>().apply { id?.let { i -> app.read { it.components(i) } }?.forEach { add(CompLine(it.str("component_id"), it.str("name"), it.str("unit"), qtyStr(it.d("qty")))) } }
    }
    var newCat by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val canDelete = id != null && app.user?.role in listOf("admin", "manager")

    fun save() {
        if (busy) return
        if (name.isBlank()) { err = "Въведете име"; return }
        busy = true; err = ""
        scope.launch {
            runCatching {
                var catId = cat
                if (newCat.isNotBlank()) catId = app.act("POST", "/categories", JSONObject().put("name", newCat.trim()).put("color", CategoryColors.keys.random()).put("icon", "box")) as String
                val body = JSONObject().put("name", name.trim()).put("type", type).put("category_id", catId ?: JSONObject.NULL)
                    .put("price", price.replace(',', '.').toDoubleOrNull() ?: 0.0).put("unit", unit.trim().ifEmpty { "бр." })
                    .put("barcode", barcode.trim().ifEmpty { JSONObject.NULL }).put("vat_group", vat)
                    .put("min_stock", min.replace(',', '.').toDoubleOrNull() ?: 0.0).put("sellable", sellable).put("on_pos", sellable)
                if (type == "recipe" || type == "combo") body.put("components", JSONArray(comps.map { JSONObject().put("id", it.id).put("qty", it.qty.replace(',', '.').toDoubleOrNull() ?: 0.0) }))
                if (id == null) app.act("POST", "/products", body) else app.act("PUT", "/products/$id", body)
            }.onSuccess { ctx.toast("Записано"); nav.back() }.onFailure { err = it.message ?: "Грешка" }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(if (id == null) "Нов артикул" else "Артикул", if (id == null) "Попълни основното — останалото е по желание" else orig?.str("name"), onBack = { nav.back() })
            Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("Име", name, { name = it }, placeholder = "напр. Капучино")
                        T("Вид", Type.label, p.inkMuted, Modifier.padding(start = 4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { PRODUCT_TYPES.forEach { (k, l) -> Chip(l, type == k, { type = k }) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Field("Продажна цена, €", price, { price = it }, Modifier.weight(1f), keyboard = KeyboardType.Decimal, placeholder = "0,00")
                            Field("Мярка", unit, { unit = it }, Modifier.weight(0.7f))
                        }
                        Field("Баркод", barcode, { barcode = it }, keyboard = KeyboardType.Number, trailing = {
                            IconBtn("scan", { ctx.scan { barcode = it } }, p.primarySoft, p.onPrimarySoft, 44.dp, 20.dp, R14)
                        })
                    }
                }
                Card {
                    T("Категория", Type.heading, p.ink)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Без", cat == null && newCat.isBlank(), { cat = null; newCat = "" })
                        cats.forEach { c -> Chip(c.str("name"), cat == c.str("id") && newCat.isBlank(), { cat = c.str("id"); newCat = "" }) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Field(null, newCat, { newCat = it }, placeholder = "или нова категория…")
                }
                Card {
                    T("ДДС група", Type.heading, p.ink)
                    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((g, pct) in listOf("А" to "0%", "Б" to "20%", "В" to "20%", "Г" to "9%")) Chip("$g · $pct", vat == g, { vat = g })
                    }
                    if (type == "goods") Field("Минимална наличност (за предупреждение)", min, { min = it }, Modifier.padding(top = 12.dp), keyboard = KeyboardType.Decimal, placeholder = "0")
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(R18).background(p.surfaceSoft).pressable({ sellable = !sellable }, scaleTo = 0.99f).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T("Продава се на касата", Type.button, p.ink)
                            T(if (sellable) "Показва се в Каса" else "Само суровина за рецепти", Type.caption, p.inkMuted)
                        }
                        Switch(sellable)
                    }
                }
                if (type == "recipe" || type == "combo") Card {
                    T(if (type == "recipe") "Съставки" else "Какво включва", Type.heading, p.ink)
                    T("При продажба се изписват от склада.", Type.caption, p.inkMuted, Modifier.padding(bottom = 8.dp))
                    comps.forEachIndexed { i, c ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(c.name, Type.body, p.ink, Modifier.weight(1f), maxLines = 1)
                            Field(null, c.qty, { c.qty = it }, Modifier.width(96.dp), keyboard = KeyboardType.Decimal)
                            T(c.unit, Type.caption, p.inkMuted, Modifier.width(34.dp).padding(start = 6.dp))
                            IconBtn("trash", { comps.removeAt(i) }, p.dangerSoft, p.danger, 34.dp, 16.dp)
                        }
                    }
                    Btn("Добави", { picking = true }, Modifier.fillMaxWidth().padding(top = 6.dp), BtnKind.Soft, icon = "plus", height = 44.dp)
                    val cost = comps.sumOf { c -> (c.qty.replace(',', '.').toDoubleOrNull() ?: 0.0) * (app.read { it.costOf(c.id) } ?: 0.0) }
                    if (cost > 0) T("Себестойност ≈ ${eur(cost)}", Type.label, p.inkMuted, Modifier.padding(top = 8.dp))
                }
                if (id != null && orig != null && type == "goods") ListRow("Наличност ${qtyStr(orig.d("stock"))} ${orig.str("unit")}", "Ср. доставна ${eur(orig.d("cost"))}", "box",
                    onClick = { nav.open(Page("moves", id)) }) { Icon("chev", p.inkMuted, 20.dp) }
                if (canDelete) {
                    if (!askDelete) Btn("Изтрий артикула", { askDelete = true }, Modifier.fillMaxWidth(), BtnKind.Danger, icon = "trash")
                    else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Btn("Не", { askDelete = false }, Modifier.weight(1f), BtnKind.Surface)
                        Btn("Да, изтрий", {
                            scope.launch { runCatching { app.act("DELETE", "/products/$id") }.onSuccess { nav.stack.clear(); nav.open(Page("products")) }.onFailure { err = it.message ?: "" } }
                        }, Modifier.weight(1.3f), BtnKind.Danger)
                    }
                }
                if (err.isNotEmpty()) T(err, Type.label, p.danger)
                Spacer(Modifier.height(10.dp))
            }
            Box(Modifier.fillMaxWidth().background(p.bg).padding(16.dp).navigationBarsPadding()) {
                Btn(if (busy) "Записвам…" else "Запази", { save() }, Modifier.fillMaxWidth(), icon = "check", enabled = !busy)
            }
        }
        BottomSheet(picking, { picking = false }) {
            ProductPicker("p.active = 1 AND p.type IN ('goods','recipe')" + (if (id != null) " AND p.id != '${id.replace("'", "")}'" else "")) { pr ->
                if (comps.none { it.id == pr.str("id") }) comps.add(CompLine(pr.str("id"), pr.str("name"), pr.str("unit"), "1"))
                picking = false
            }
        }
    }
}

@Composable
fun Switch(on: Boolean) {
    val p = LocalPalette.current
    val x by androidx.compose.animation.core.animateDpAsState(if (on) 22.dp else 2.dp, androidx.compose.animation.core.spring(dampingRatio = 0.6f), label = "sw")
    Box(Modifier.size(width = 50.dp, height = 30.dp).clip(CircleShape).background(if (on) p.primary else p.line)) {
        Box(Modifier.offset(x = x, y = 2.dp).size(26.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White))
    }
}

// ---------------- служители ----------------
@Composable
fun UsersScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val users = remember(v) { app.read { it.users(all = true) } ?: emptyList() }
    var edit by remember { mutableStateOf<DbRow?>(null) }
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("cashier") }
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    fun openEdit(u: DbRow?) { edit = u; adding = u == null; name = u?.str("name") ?: ""; role = u?.str("role") ?: "cashier"; pin = ""; err = "" }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("Служители", "${users.count { it.i("active") == 1L }} активни", onBack = { nav.back() }) {
                IconBtn("plus", { openEdit(null) }, p.onHeader.copy(alpha = 0.16f), p.onHeader, 40.dp)
            }
            LazyColumn(Modifier.offset(y = (-26).dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(users, key = { _, it -> it.str("id") }) { i, u ->
                    val active = u.i("active") == 1L
                    Rise(i) {
                        ListRow(u.str("name"), (ROLE_NAME[u.str("role")] ?: "") + if (!active) " · неактивен" else "", "user",
                            if (active) null else p.surfaceSoft, if (active) null else p.inkMuted, onClick = { openEdit(u) }) { Icon("chev", p.inkMuted, 20.dp) }
                    }
                }
            }
        }
        BottomSheet(edit != null || adding, { edit = null; adding = false }) {
            val e = edit
            T(if (e == null) "Нов служител" else e.str("name"), Type.title, p.ink, Modifier.padding(top = 12.dp, bottom = 12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("Име", name, { name = it })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ROLES.forEach { r -> Chip(ROLE_NAME[r] ?: r, role == r, { role = r }) } }
                Field(if (e == null) "ПИН код (4–8 цифри)" else "Нов ПИН код (по желание)", pin, { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    keyboard = KeyboardType.NumberPassword, password = true)
                if (err.isNotEmpty()) T(err, Type.label, p.danger)
                Btn("Запази", {
                    if (e == null && !Pin.valid(pin)) { err = "ПИН кодът трябва да е от 4 до 8 цифри"; return@Btn }
                    val body = JSONObject().put("name", name.trim()).put("role", role)
                    if (pin.isNotEmpty()) body.put("pin", pin)
                    scope.launch {
                        runCatching { if (e == null) app.act("POST", "/users", body) else app.act("PUT", "/users/${e.str("id")}", body) }
                            .onSuccess { ctx.toast("Записано"); edit = null; adding = false }.onFailure { err = it.message ?: "Грешка" }
                    }
                }, Modifier.fillMaxWidth(), icon = "check")
                if (e != null && e.str("id") != app.user?.id) {
                    val active = e.i("active") == 1L
                    Btn(if (active) "Деактивирай" else "Активирай", {
                        scope.launch {
                            runCatching { app.act("PUT", "/users/${e.str("id")}", JSONObject().put("active", !active)) }
                                .onSuccess { edit = null }.onFailure { err = it.message ?: "Грешка" }
                        }
                    }, Modifier.fillMaxWidth(), if (active) BtnKind.Danger else BtnKind.Soft)
                }
            }
        }
    }
}

// ---------------- настройки ----------------
@Composable
fun SettingsScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = remember { app.read { it.settings() } ?: emptyMap() }
    var company by remember { mutableStateOf(s["company_name"] ?: "") }
    var eik by remember { mutableStateOf(s["company_eik"] ?: "") }
    var address by remember { mutableStateOf(s["company_address"] ?: "") }
    val isAdmin = app.user?.role == "admin"
    Column(Modifier.fillMaxSize()) {
        Header("Настройки", null, onBack = { nav.back() })
        Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card {
                T("Тема на приложението", Type.heading, p.ink)
                T("Само за този телефон.", Type.caption, p.inkMuted, Modifier.padding(bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (t in Palettes.all) {
                        val on = app.themeId == t.id
                        Column(
                            Modifier.weight(1f).clip(R18).background(t.bg).border(if (on) 2.dp else 1.dp, if (on) p.primary else p.line, R18)
                                .pressable({ app.setTheme(t.id) }).padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (c in listOf(t.header, t.primary, t.accent)) Box(Modifier.size(28.dp).clip(CircleShape).border(2.dp, t.surface, CircleShape).background(c))
                            }
                            T(t.title, Type.button, t.ink)
                            if (on) Icon("check", t.primaryText, 18.dp)
                        }
                    }
                }
            }
            if (isAdmin) Card {
                T("Обектът", Type.heading, p.ink)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Име на обекта", company, { company = it })
                    Field("ЕИК", eik, { eik = it }, keyboard = KeyboardType.Number)
                    Field("Адрес", address, { address = it })
                    Btn("Запази", {
                        scope.launch {
                            runCatching { app.act("PUT", "/settings", JSONObject().put("company_name", company.trim()).put("company_eik", eik.trim()).put("company_address", address.trim())) }
                                .onSuccess { ctx.toast("Записано") }.onFailure { ctx.toast(it.message ?: "Грешка") }
                        }
                    }, Modifier.fillMaxWidth(), icon = "check")
                }
            }
            Card {
                T("Предстои", Type.heading, p.ink)
                T("Фискален принтер Елтрейд, банков ПОС терминал, маси и отворени сметки.", Type.body, p.inkMuted, Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

// ---------------- свързване на друго устройство ----------------
fun qrBitmap(text: String, size: Int = 720): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val px = IntArray(size * size) { i -> if (m[i % size, i / size]) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}

@Composable
fun LinkDeviceScreen(nav: Nav) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val link = remember { app.connectLink() }
    val bmp = remember(link) { link?.let { qrBitmap(it) } }
    var shown by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Header("Свържи друго устройство", "Без да пишеш ключа", onBack = { nav.back() })
        Column(Modifier.weight(1f).offset(y = (-30).dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card {
                T("1. Инсталирай Shop на другия телефон.", Type.body, p.ink)
                T("2. На екрана за свързване натисни бутона с QR горе вдясно.", Type.body, p.ink)
                T("3. Сканирай кода — свързва се сам.", Type.body, p.ink)
            }
            Card(Modifier.fillMaxWidth()) {
                if (bmp != null && shown) {
                    Image(bmp.asImageBitmap(), "QR код за свързване", Modifier.fillMaxWidth().clip(R14))
                    Spacer(Modifier.height(10.dp))
                    T("Кодът съдържа ключа за достъп. Не го показвай на чужди хора.", Type.caption, p.danger)
                } else Btn("Покажи QR кода", { shown = true }, Modifier.fillMaxWidth(), icon = "qr")
            }
        }
    }
}

