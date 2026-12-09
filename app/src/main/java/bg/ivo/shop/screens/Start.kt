package bg.ivo.shop.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bg.ivo.shop.BuildConfig
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Pin
import bg.ivo.shop.data.ROLE_NAME
import bg.ivo.shop.data.UpdateInfo
import bg.ivo.shop.data.Updater
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.CardTitle
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.Input
import bg.ivo.shop.ui.Meter
import bg.ivo.shop.ui.PillKind
import bg.ivo.shop.ui.PillTag
import bg.ivo.shop.ui.R10
import bg.ivo.shop.ui.R12
import bg.ivo.shop.ui.R16
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Toggle
import bg.ivo.shop.ui.ToastHost
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.initials
import bg.ivo.shop.ui.pressable
import bg.ivo.shop.ui.toast
import kotlinx.coroutines.launch

/** Логото на сайта: тъмносин квадрат с торбичка и двете цветни квадратчета. */
@Composable
fun Logo(size: Dp = 72.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 512f
        drawRoundRect(C.acc, cornerRadius = CornerRadius(112 * s, 112 * s))
        val st = Stroke(28 * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(128 * s, 196 * s); lineTo(384 * s, 196 * s); lineTo(362 * s, 358 * s)
            cubicTo(360 * s, 374 * s, 346 * s, 386 * s, 330 * s, 386 * s); lineTo(182 * s, 386 * s)
            cubicTo(166 * s, 386 * s, 152 * s, 374 * s, 150 * s, 358 * s); close()
        }, C.bg, style = st)
        drawPath(Path().apply {
            moveTo(200 * s, 196 * s); lineTo(200 * s, 172 * s)
            cubicTo(200 * s, 141 * s, 225 * s, 116 * s, 256 * s, 116 * s)
            cubicTo(287 * s, 116 * s, 312 * s, 141 * s, 312 * s, 172 * s); lineTo(312 * s, 196 * s)
        }, C.bg, style = st)
        drawRoundRect(C.cat("sage"), Offset(196 * s, 268 * s), Size(56 * s, 56 * s), CornerRadius(10 * s, 10 * s))
        drawRoundRect(C.cat("wheat"), Offset(262 * s, 268 * s), Size(56 * s, 56 * s), CornerRadius(10 * s, 10 * s))
    }
}

@Composable
fun Loader() {
    val t = rememberInfiniteTransition(label = "l")
    val a by t.animateFloat(0.9f, 1.05f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "s")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) { Logo((64 * a).dp) }
        T("Зареждане…", Type.sub, C.mute)
    }
}

/** Обвивката на началните екрани (като .login на сайта). */
@Composable
private fun StartPage(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(C.bg)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
        ) { Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(18.dp)) { content() } }
        ToastHost()
    }
}

/** Голям бутон за избор (person на сайта). */
@Composable
private fun Choice(icon: String, title: String, text: String, dark: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().clip(R12).background(C.panel).pressable(onClick, enabled).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(if (dark) C.acc else C.card), contentAlignment = Alignment.Center) {
            Icon(icon, if (dark) C.accInk else C.ink, 20.dp)
        }
        Column(Modifier.weight(1f)) {
            T(title, Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 1.07f))
            T(text, Type.sub, C.mute)
        }
    }
}

@Composable
fun ConnectScreen() {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf("choose") }
    var repo by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }

    fun connect(r: String = repo, t: String = token) {
        if (busy) return
        busy = true; err = ""
        scope.launch {
            runCatching { app.connectGitHub(r, t, name) }.onFailure { err = it.message ?: "Грешка" }
            busy = false
        }
    }

    StartPage {
        Column {
            PillTag("Каса и склад", PillKind.Acc)
            T("Свързване на устройство", Type.h1.copy(fontSize = Type.h1.fontSize * 1.17f), C.ink, Modifier.padding(top = 14.dp))
            T("Всяко устройство има своя база и работи без интернет. Когато има връзка, данните се синхронизират с вашето частно хранилище в GitHub.",
                Type.body.copy(lineHeight = Type.body.lineHeight * 1.08f), C.mute, Modifier.padding(top = 6.dp))
        }
        if (step == "choose") Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Choice("stock", "Свържи с GitHub", "За истинска работа. Данните се синхронизират между всички устройства.", true, { step = "github" })
            Choice("pos", if (busy) "Подготвя…" else "Пробвай с примерни данни", "Само на това устройство, без синхронизация. Вход с ПИН 0000.", false, {
                busy = true; scope.launch { app.startDemo(); busy = false }
            }, enabled = !busy)
        } else Column(
            Modifier.clip(R16).background(C.card).border(1.dp, C.line, R16).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Сканирайте QR кода от свързано устройство или въведете данните.", Type.sub, C.mute, Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                IconBtn("barcode", {
                    ctx.scan { s -> app.parseLink(s)?.let { (r, t) -> repo = r; token = t; connect(r, t) } ?: run { err = "Това не е QR код за свързване" } }
                }, bg = C.accSoft, tint = C.acc, size = 44.dp)
            }
            Field("Хранилище с данните", hint = "Частно хранилище, напр. потребител/shop-data") {
                Input(repo, { repo = it }, Modifier.fillMaxWidth(), "потребител/shop-data")
            }
            Field("Ключ за достъп (token)") { Input(token, { token = it }, Modifier.fillMaxWidth(), "github_pat_…", password = true) }
            Column {
                T("Как да създам ключ?", Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 0.93f), C.acc, Modifier.pressable({ help = !help }))
                AnimatedVisibility(help) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "Отворете github.com/settings/personal-access-tokens/new",
                            "Token name: напр. „Каса 1“. Expiration: до 1 година.",
                            "Repository access: Only select repositories → изберете хранилището с данните.",
                            "Permissions → Repository permissions → Contents: Read and write.",
                            "Натиснете Generate token и копирайте ключа тук.",
                        ).forEachIndexed { i, s -> T("${i + 1}. $s", Type.sub, C.mute) }
                        Btn("Отвори GitHub", { uri.openUri("https://github.com/settings/personal-access-tokens/new") }, Modifier.padding(top = 6.dp), small = true, icon = "key")
                    }
                }
            }
            Field("Име на устройството", hint = "Вижда се в историята на синхронизацията") {
                Input(name, { name = it }, Modifier.fillMaxWidth(), "напр. Каса 1, Телефон Мария")
            }
            if (err.isNotEmpty()) T(err, Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 0.96f), C.bad)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                Btn("Назад", { step = "choose"; err = "" })
                Btn(if (busy) "Свързване…" else "Свържи", { connect() }, kind = BtnKind.Pri, enabled = !busy && repo.isNotBlank() && token.isNotBlank())
            }
        }
        T("Разработено от Ивайло Анастасов · версия ${BuildConfig.VERSION_NAME}", Type.small, C.faint)
    }
}

@Composable
fun SetupAdminScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var demo by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    StartPage {
        Column {
            PillTag("Каса и склад", PillKind.Acc)
            T("Първо устройство", Type.h1.copy(fontSize = Type.h1.fontSize * 1.17f), C.ink, Modifier.padding(top = 14.dp))
            T("Хранилището е празно. Създайте администратора, който ще управлява приложението.", Type.body, C.mute, Modifier.padding(top = 6.dp))
        }
        Column(Modifier.clip(R16).background(C.card).border(1.dp, C.line, R16).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Field("Вашето име") { Input(name, { name = it }, Modifier.fillMaxWidth(), "напр. Иван Петров") }
            Field("ПИН код", hint = "От 4 до 8 цифри. С него влизате в касата.") {
                Input(pin, { if (it.length <= 8 && it.all(Char::isDigit)) pin = it }, Modifier.fillMaxWidth(), keyboard = KeyboardType.NumberPassword, password = true)
            }
            Toggle("Добави примерни артикули, за да пробвам", demo, { demo = it })
            if (err.isNotEmpty()) T(err, Type.bodyB, C.bad)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                Btn("Друго хранилище", { app.disconnect() }, kind = BtnKind.Ghost)
                Btn(if (busy) "Създава…" else "Създай и влез", {
                    err = when { name.isBlank() -> "Въведете име"; !Pin.valid(pin) -> "ПИН кодът трябва да е от 4 до 8 цифри"; else -> "" }
                    if (err.isEmpty() && !busy) { busy = true; scope.launch { runCatching { app.createFirstAdmin(name.trim(), pin, demo) }.onFailure { err = it.message ?: "Грешка" }; busy = false } }
                }, kind = BtnKind.Pri, enabled = !busy)
            }
        }
    }
}

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val users = remember(v) { app.read { it.users() } ?: emptyList() }
    val company = remember(v) { app.read { it.settings()["company_name"] } ?: "" }
    var sel by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var shake by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(shake) { if (shake > 0) for (x in listOf(-8f, 8f, -6f, 4f, 0f)) shakeX.animateTo(x, tween(60)) }
    val selUser = users.firstOrNull { it.str("id") == sel }

    fun submit() {
        val id = sel ?: return
        if (busy || pin.length < 4) return
        busy = true
        scope.launch {
            runCatching { app.login(id, pin) }.onFailure { err = it.message ?: "Грешен ПИН код"; pin = ""; shake++ }
            busy = false
        }
    }

    StartPage {
        Column {
            PillTag(company.ifEmpty { "Каса и склад" }, PillKind.Acc)
            T("Кой работи сега?", Type.h1.copy(fontSize = Type.h1.fontSize * 1.17f), C.ink, Modifier.padding(top = 14.dp))
            T("Изберете името си и въведете ПИН кода.", Type.body, C.mute)
        }
        if (users.isEmpty()) T(if (app.sync.state == "syncing") "Изтегляне на данните…" else "Няма служители. Изчакайте синхронизацията.", Type.body, C.mute)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            users.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { u ->
                        val on = sel == u.str("id")
                        val bg by animateColorAsState(if (on) C.acc else C.panel, label = "person")
                        Column(
                            Modifier.weight(1f).clip(R12).background(bg).pressable({ sel = u.str("id"); pin = ""; err = "" }).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(C.card), contentAlignment = Alignment.Center) {
                                T(initials(u.str("name")), Type.bodyB, C.ink)
                            }
                            Column {
                                T(u.str("name"), Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 1.07f), if (on) C.accInk else C.ink, maxLines = 2)
                                T(ROLE_NAME[u.str("role")] ?: "", Type.sub, if (on) C.accInk.copy(alpha = 0.7f) else C.mute)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Column(Modifier.clip(R16).background(C.card).border(1.dp, C.line, R16).padding(22.dp)) {
            T(selUser?.str("name") ?: "Изберете потребител", Type.bodyB, C.ink, Modifier.fillMaxWidth(), align = TextAlign.Center)
            Row(Modifier.fillMaxWidth().offset(x = shakeX.value.dp).padding(top = 8.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                repeat(maxOf(4, pin.length)) { i ->
                    val on = i < pin.length
                    Box(Modifier.size(14.dp).clip(CircleShape).background(if (on) C.acc else Color.Transparent).border(2.dp, if (on) C.acc else C.line, CircleShape))
                }
            }
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("del", "0", "ok")).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val enabled = when (k) { "del" -> true; "ok" -> sel != null && pin.length >= 4 && !busy; else -> sel != null }
                        val bg = when (k) { "del" -> Color.Transparent; "ok" -> if (enabled) C.acc else C.acc.copy(alpha = 0.4f); else -> C.panel }
                        Box(
                            Modifier.weight(1f).height(58.dp).clip(R10).background(bg).pressable({
                                err = ""
                                when (k) { "del" -> pin = pin.dropLast(1); "ok" -> submit(); else -> if (pin.length < 8) pin += k }
                            }, enabled, 0.96f),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                "del" -> T("Изтрий", Type.btn.copy(fontSize = Type.btn.fontSize * 0.93f), C.mute)
                                "ok" -> Icon("check", C.accInk, 22.dp, stroke = 2.2f)
                                else -> T(k, Type.num.copy(fontSize = Type.num.fontSize * 1.57f), if (enabled) C.ink else C.ink.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
            T(err, Type.bodyB.copy(fontSize = Type.bodyB.fontSize * 0.93f), C.bad, Modifier.fillMaxWidth().heightIn(min = 22.dp).padding(top = 12.dp), align = TextAlign.Center)
        }
    }
}

// ---------------- общи карти: синхронизация и обновяване ----------------
fun syncText(state: String, pending: Int, message: String): String = when (state) {
    "syncing" -> "синхронизира…"
    "ok" -> if (pending > 0) "чака $pending" else "синхронизирано"
    "offline" -> "офлайн"
    "error" -> "грешка при синхронизация"
    else -> "свързва…"
}

@Composable
fun SyncBadge() {
    val app = LocalApp.current
    val c = app.config
    if (c?.mode != "github") { Row(verticalAlignment = Alignment.CenterVertically) { Dot(C.mute); T("само на устройството", Type.sub.copy(fontWeight = FontWeight(600)), C.mute) }; return }
    val s = app.sync
    val good = s.state == "ok" || s.state == "syncing" || s.state == "idle"
    Row(Modifier.pressable({ app.syncNow() }), verticalAlignment = Alignment.CenterVertically) {
        Dot(if (good) C.ok else C.warn)
        T(syncText(s.state, s.pending, s.message), Type.sub.copy(fontWeight = FontWeight(600)), if (good) C.ok else C.warn, maxLines = 1)
    }
}

@Composable
private fun Dot(c: Color) { Box(Modifier.padding(end = 6.dp).size(8.dp).clip(CircleShape).background(c)) }

@Composable
fun SyncCard() {
    val app = LocalApp.current
    val cfg = app.config ?: return
    val s = app.sync
    Column(Modifier.fillMaxWidth().clip(R12).background(C.panel).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(if (cfg.mode == "github") "${cfg.owner}/${cfg.repo}" else "Пробен режим", Type.bodyB, maxLines = 1)
                T(if (cfg.mode == "github") "Устройство: ${cfg.deviceName}" else "Данните са само на това устройство.", Type.sub, C.mute)
            }
            if (cfg.mode == "github") Btn(null, { app.syncNow() }, icon = "sync", small = true)
        }
        if (cfg.mode == "github") {
            SyncBadge()
            if (s.state == "error" && s.message.isNotEmpty()) T(s.message, Type.sub, C.bad)
        }
    }
}

/** Проверка за нова версия в GitHub и инсталиране отгоре. */
@Composable
fun UpdateCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var state by remember { mutableStateOf("idle") }
    var progress by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { Updater.check(ctx)?.let { info = it; state = "found" } }
    Column(Modifier.fillMaxWidth().clip(R12).background(if (state == "found") C.accSoft else C.panel).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon("download", if (state == "found") C.acc else C.mute, 20.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                T(if (state == "found") "Има нова версия ${info?.version}" else "Версия ${BuildConfig.VERSION_NAME}", Type.bodyB, if (state == "found") C.acc else C.ink)
                T(when (state) {
                    "checking" -> "Проверява…"
                    "none" -> "Това е най-новата версия."
                    "found" -> "Сваля се и се слага отгоре. Данните остават."
                    "downloading" -> "Сваляне… ${(progress * 100).toInt()}%"
                    else -> "Провери дали има по-нова."
                }, Type.sub, C.mute)
            }
        }
        if (state == "downloading") Meter(progress)
        if (state == "found") Btn("Обнови", {
            val i = info ?: return@Btn
            if (!Updater.canInstall(ctx)) { toast("Разрешете инсталиране от това приложение и натиснете пак"); Updater.openInstallPermission(ctx); return@Btn }
            state = "downloading"
            scope.launch {
                val f = Updater.download(ctx, i) { progress = it }
                if (f != null) Updater.install(ctx, f) else toast("Свалянето не успя", true)
                state = "found"
            }
        }, Modifier.fillMaxWidth(), kind = BtnKind.Pri, icon = "download")
        else Btn("Провери за обновяване", {
            state = "checking"
            scope.launch { val r = Updater.check(ctx); info = r; state = if (r != null) "found" else "none" }
        }, Modifier.fillMaxWidth(), icon = "sync", enabled = state != "checking" && state != "downloading")
    }
}

