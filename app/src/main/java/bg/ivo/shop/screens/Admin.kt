@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package bg.ivo.shop.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.ROLES
import bg.ivo.shop.data.ROLE_NAME
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.i
import bg.ivo.shop.data.str
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.CardTitle
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.Input
import bg.ivo.shop.ui.Label
import bg.ivo.shop.ui.Modal
import bg.ivo.shop.ui.Page
import bg.ivo.shop.ui.PageHead
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.R8
import bg.ivo.shop.ui.Seg
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Toggle
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.fmtDate
import bg.ivo.shop.ui.initials
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch
import org.json.JSONObject

val ROLE_HINT = mapOf(
    "admin" to "Всичко, включително потребители и настройки.",
    "manager" to "Каса, склад, артикули, отчети и сторно.",
    "cashier" to "Само каса.",
    "stock" to "Склад и артикули.",
)

@Composable
fun UsersScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val users = remember(v) { app.read { it.users(all = true) } ?: emptyList() }
    val me = app.user?.id
    var edit by remember { mutableStateOf<JSONObject?>(null) }

    Box(Modifier.fillMaxSize()) {
        Page {
            PageHead("Потребители", "Кой има достъп и до какво. Всеки влиза със свой ПИН код.", actions = {
                Btn("Нов потребител", { edit = JSONObject().put("name", "").put("role", "cashier").put("active", 1) }, kind = BtnKind.Pri, icon = "plus")
            })
            Column(Modifier.clip(R12).background(C.card).border(1.dp, C.line, R12)) {
                users.forEachIndexed { idx, u ->
                    if (idx > 0) Divider()
                    val active = u.i("active") == 1L
                    Row(
                        Modifier.fillMaxWidth().alpha(if (active) 1f else 0.55f)
                            .pressable({ edit = JSONObject().put("id", u.str("id")).put("name", u.str("name")).put("role", u.str("role")).put("active", u.i("active")) }, scaleTo = 0.99f)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(C.accSoft), contentAlignment = Alignment.Center) {
                            T(initials(u.str("name")), Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 0.93f), C.acc)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(u.str("name"), Type.bodyB, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                                if (u.str("id") == me) T(" (вие)", Type.body, C.mute)
                            }
                            T(ROLE_NAME[u.str("role")] ?: "", Type.body)
                            T(ROLE_HINT[u.str("role")] ?: "", Type.sub, C.mute)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PillTag(if (active) "активен" else "спрян", if (active) PillKind.Ok else PillKind.Plain)
                            T(fmtDate(u.str("created_at")), Type.num.copy(fontSize = Type.small.fontSize), C.mute)
                        }
                    }
                }
            }
        }
        edit?.let { e ->
            val id = e.optString("id").ifEmpty { null }
            var name by remember(e) { mutableStateOf(e.optString("name")) }
            var role by remember(e) { mutableStateOf(e.optString("role")) }
            var pin by remember(e) { mutableStateOf("") }
            var active by remember(e) { mutableStateOf(e.optInt("active", 1) == 1) }
            Modal(true, if (id != null) name.ifEmpty { "Потребител" } else "Нов потребител", { edit = null }, footer = {
                Btn("Откажи", { edit = null })
                Btn("Запиши", {
                    val body = JSONObject().put("name", name.trim()).put("role", role)
                    if (pin.isNotEmpty()) body.put("pin", pin)
                    if (id != null) body.put("active", active)
                    scope.launch {
                        runCatching { if (id != null) app.act("PUT", "/users/$id", body) else app.act("POST", "/users", body) }
                            .onSuccess { toast("Потребителят е записан"); edit = null }.onFailure { toast(it.message ?: "Грешка", true) }
                    }
                }, kind = BtnKind.Pri, enabled = name.isNotBlank() && (id != null || pin.length >= 4))
            }) {
                Field("Име и фамилия") { Input(name, { name = it }, Modifier.fillMaxWidth()) }
                Field("Роля", hint = ROLE_HINT[role]) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Seg(ROLES.take(2).map { it to (ROLE_NAME[it] ?: it) }, role, { role = it }, disabled = if (id == me) setOf("manager", "cashier", "stock") else emptySet())
                        Seg(ROLES.drop(2).map { it to (ROLE_NAME[it] ?: it) }, role, { role = it }, disabled = if (id == me) setOf("manager", "cashier", "stock") else emptySet())
                    }
                }
                Field(if (id != null) "Нов ПИН код" else "ПИН код", hint = if (id != null) "Оставете празно, за да не се сменя." else "От 4 до 8 цифри.") {
                    Input(pin, { s -> pin = s.filter(Char::isDigit).take(8) }, Modifier.fillMaxWidth(), keyboard = KeyboardType.NumberPassword, numeric = true)
                }
                if (id != null && id != me) Toggle("Може да влиза", active, { active = it })
            }
        }
    }
}

val MODES = listOf("shop" to "Магазин", "restaurant" to "Заведение", "both" to "И двете")

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val loaded = remember { app.read { it.settings() } ?: emptyMap() }
    var s by remember { mutableStateOf(loaded) }
    val tables = remember(v) { app.read { it.tables() } ?: emptyList() }
    var tName by remember { mutableStateOf("") }
    var tZone by remember { mutableStateOf("Зала") }
    var qr by remember { mutableStateOf(false) }
    var askReset by remember { mutableStateOf(false) }
    fun set(k: String, value: String) { s = s + (k to value) }
    val zones = tables.map { it.str("zone") }.distinct()

    fun save() {
        val body = JSONObject()
        s.forEach { (k, value) -> body.put(k, value) }
        scope.launch { runCatching { app.act("PUT", "/settings", body) }.onSuccess { toast("Настройките са записани") }.onFailure { toast(it.message ?: "Грешка", true) } }
    }

    Box(Modifier.fillMaxSize()) {
        Page {
            PageHead("Настройки", "Обект, режим на работа, маси и устройства", actions = {
                Btn("Изход", { app.logout() }, icon = "logout")
                Btn("Запиши", { save() }, kind = BtnKind.Pri, icon = "check")
            })
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(Modifier.fillMaxWidth()) {
                    CardTitle("Обект")
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Field("Име на обекта") { Input(s["company_name"] ?: "", { set("company_name", it) }, Modifier.fillMaxWidth()) }
                        Field("ЕИК") { Input(s["company_eik"] ?: "", { set("company_eik", it) }, Modifier.fillMaxWidth(), keyboard = KeyboardType.Number, numeric = true) }
                        Field("Адрес") { Input(s["company_address"] ?: "", { set("company_address", it) }, Modifier.fillMaxWidth()) }
                        Field("Текст в края на бележката") { Input(s["receipt_footer"] ?: "", { set("receipt_footer", it) }, Modifier.fillMaxWidth()) }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    CardTitle("Режим на работа")
                    Seg(MODES, s["mode"] ?: "both", { set("mode", it) })
                    T(if (s["mode"] == "shop") "Касата е за бързо маркиране. Масите и отворените сметки са скрити." else "В касата има маси и отворени сметки, които се плащат по-късно.",
                        Type.sub, C.mute, Modifier.padding(top = 10.dp))
                }
                Card(Modifier.fillMaxWidth()) {
                    CardTitle("Маси") { T("${tables.size}", Type.sub, C.mute) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Input(tName, { tName = it }, Modifier.weight(2f), "Име, напр. Маса 9")
                            Input(tZone, { tZone = it }, Modifier.weight(1f), "Зона")
                        }
                        Btn("Добави", {
                            scope.launch { runCatching { app.act("POST", "/tables", JSONObject().put("name", tName.trim()).put("zone", tZone.trim().ifEmpty { "Зала" })) }.onSuccess { tName = "" }.onFailure { toast(it.message ?: "", true) } }
                        }, Modifier.fillMaxWidth(), kind = BtnKind.Pri, icon = "plus", enabled = tName.isNotBlank())
                    }
                    zones.forEach { z ->
                        Label(z, Modifier.padding(top = 14.dp, bottom = 6.dp))
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tables.filter { it.str("zone") == z }.forEach { t ->
                                Row(Modifier.clip(R8).background(C.panel).padding(start = 12.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    T(t.str("name"), Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 0.96f))
                                    IconBtn("x", { scope.launch { runCatching { app.act("DELETE", "/tables/${t.str("id")}") } } }, size = 32.dp, iconSize = 14.dp, tint = C.mute)
                                }
                            }
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    CardTitle("Устройства")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            Triple("printer", "Фискален принтер Елтрейд", "Свързва се в следващия етап. Дотогава продажбите се записват без касов бон."),
                            Triple("card", "Банков ПОС терминал", "Свързва се в следващия етап. Дотогава плащането с карта се потвърждава ръчно."),
                            Triple("barcode", "Баркод скенер", "Работи веднага: камерата на телефона или USB/Bluetooth скенер, който „пише“ като клавиатура."),
                        ).forEachIndexed { i, (ic, t, d) ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(38.dp).clip(R8).background(C.panel), contentAlignment = Alignment.Center) { Icon(ic, C.ink.copy(alpha = 0.75f), 19.dp) }
                                Column(Modifier.weight(1f)) { T(t, Type.bodyB); T(d, Type.sub, C.mute) }
                                PillTag(if (i == 2) "готов" else "предстои", if (i == 2) PillKind.Ok else PillKind.Warn)
                            }
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    CardTitle("Това устройство")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SyncCard()
                        if (app.config?.mode == "github") Btn("Свържи друго устройство (QR код)", { qr = true }, Modifier.fillMaxWidth(), icon = "barcode")
                        UpdateCard()
                        if (!askReset) Btn(if (app.config?.mode == "demo") "Излез от пробния режим" else "Прекъсни връзката", { askReset = true }, Modifier.fillMaxWidth(), kind = BtnKind.Danger, icon = "logout")
                        else Column(Modifier.clip(R8).background(C.badSoft).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            T((if (app.sync.pending > 0) "Внимание: ${app.sync.pending} промени още не са качени и ще се загубят! " else "") + "Данните на това устройство се изтриват. В GitHub остават.", Type.body, C.bad)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Btn("Не", { askReset = false }, Modifier.weight(1f))
                                Btn("Да", { app.disconnect() }, Modifier.weight(1f), kind = BtnKind.Danger)
                            }
                        }
                    }
                }
            }
        }
        if (qr) {
            val link = remember { app.connectLink() }
            val bmp = remember(link) { link?.let { qrBitmap(it) } }
            Modal(true, "Свържи друго устройство", { qr = false }) {
                T("1. Инсталирайте Shop на другия телефон.\n2. Изберете „Свържи с GitHub“ и натиснете бутона за сканиране.\n3. Сканирайте кода — свързва се само.", Type.body)
                if (bmp != null) Image(bmp.asImageBitmap(), "QR код", Modifier.fillMaxWidth().clip(R8))
                T("Кодът съдържа ключа за достъп. Не го показвайте на чужди хора.", Type.sub, C.bad)
            }
        }
    }
}

fun qrBitmap(text: String, size: Int = 720): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val px = IntArray(size * size) { i -> if (m[i % size, i / size]) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}

@Suppress("unused") private val keepRow: DbRow? = null
