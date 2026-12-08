package bg.ivo.shop.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bg.ivo.shop.BuildConfig
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Pin
import bg.ivo.shop.data.ROLE_NAME
import bg.ivo.shop.data.User
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.Card
import bg.ivo.shop.ui.Field
import bg.ivo.shop.ui.IconBtn
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.R18
import bg.ivo.shop.ui.R22
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.pressable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Логото: торбичка с двете цветни квадратчета (като иконката на сайта). */
@Composable
fun Logo(size: Dp = 72.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 512f
        drawRoundRect(Color(0xFF1E3554), cornerRadius = CornerRadius(112 * s, 112 * s))
        val bag = Path().apply {
            moveTo(128 * s, 196 * s); lineTo(384 * s, 196 * s); lineTo(362 * s, 358 * s)
            cubicTo(360 * s, 374 * s, 346 * s, 386 * s, 330 * s, 386 * s); lineTo(182 * s, 386 * s)
            cubicTo(166 * s, 386 * s, 152 * s, 374 * s, 150 * s, 358 * s); close()
        }
        val st = Stroke(28 * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(bag, Color(0xFFF6F6F3), style = st)
        val handle = Path().apply {
            moveTo(200 * s, 196 * s); lineTo(200 * s, 172 * s)
            cubicTo(200 * s, 141 * s, 225 * s, 116 * s, 256 * s, 116 * s)
            cubicTo(287 * s, 116 * s, 312 * s, 141 * s, 312 * s, 172 * s); lineTo(312 * s, 196 * s)
        }
        drawPath(handle, Color(0xFFF6F6F3), style = st)
        drawRoundRect(Color(0xFFC6D3C0), Offset(196 * s, 268 * s), Size(56 * s, 56 * s), CornerRadius(10 * s, 10 * s))
        drawRoundRect(Color(0xFFE0D2A9), Offset(262 * s, 268 * s), Size(56 * s, 56 * s), CornerRadius(10 * s, 10 * s))
    }
}

@Composable
fun Loader() {
    val t = rememberInfiniteTransition(label = "l")
    val a by t.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "s")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) { Logo((72 * a).dp) }
        T("Зареждам данните…", Type.label, LocalPalette.current.inkMuted)
    }
}

@Composable
fun ConnectScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var repo by remember { mutableStateOf("ivo831012/shop-data") }
    var token by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(android.os.Build.MODEL ?: "") }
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Column(
            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(p.header)
                .statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(72.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(p.onHeader.copy(alpha = 0.9f)).padding(4.dp)) { Logo(64.dp) }
            T("Каса и склад", Type.display, p.onHeader)
            T("Продажби, склад и отчети — на телефона, и без интернет.", Type.body, p.onHeader.copy(alpha = 0.85f))
        }
        Column(Modifier.padding(horizontal = 16.dp).offset(y = (-32).dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("Свържи с GitHub", Type.heading, p.ink, Modifier.weight(1f))
                    IconBtn("qr", { ctx.scan { s -> app.parseLink(s)?.let { (r, t) -> repo = r; token = t; connect(r, t) } ?: run { err = "Това не е QR код за свързване" } } }, p.primarySoft, p.onPrimarySoft)
                }
                T("Данните на всички устройства се пазят в едно хранилище и се синхронизират сами.", Type.caption, p.inkMuted, Modifier.padding(top = 2.dp, bottom = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Хранилище с данните", repo, { repo = it }, placeholder = "собственик/хранилище")
                    Field("Ключ за достъп", token, { token = it }, placeholder = "github_pat_…", password = true)
                    Field("Име на устройството", name, { name = it }, placeholder = "напр. Каса 1")
                }
                if (err.isNotEmpty()) T(err, Type.label, p.danger, Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(14.dp))
                Btn(if (busy) "Свързване…" else "Свържи", { connect() }, Modifier.fillMaxWidth(), enabled = !busy && repo.isNotBlank() && token.isNotBlank(), icon = "link")
                Spacer(Modifier.height(4.dp))
                Btn(if (help) "Скрий упътването" else "Как да взема ключ?", { help = !help }, Modifier.fillMaxWidth(), BtnKind.Ghost, height = 44.dp)
                if (help) Column(Modifier.clip(R18).background(p.surfaceSoft).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T("1. Отвори страницата за нов ключ в GitHub.", Type.body, p.ink)
                    T("2. Repository access → Only select repositories → хранилището с данните.", Type.body, p.ink)
                    T("3. Permissions → Contents → Read and write.", Type.body, p.ink)
                    T("4. Generate token, копирай ключа и го постави тук.", Type.body, p.ink)
                    T("По-лесно: на устройство, което вече е свързано, отвори Още → Свържи друго устройство и сканирай QR кода с бутона горе.", Type.caption, p.inkMuted)
                    Btn("Отвори GitHub", { uri.openUri("https://github.com/settings/personal-access-tokens/new") }, Modifier.fillMaxWidth().padding(top = 6.dp), BtnKind.Soft, icon = "key", height = 44.dp)
                }
            }
            Card {
                T("Само да пробвам", Type.heading, p.ink)
                T("Примерно кафене с артикули, рецепти и наличности. Данните остават само на този телефон. Вход с ПИН 0000.", Type.caption, p.inkMuted, Modifier.padding(top = 2.dp, bottom = 12.dp))
                Btn("Пробвай с примерни данни", { scope.launch { app.startDemo() } }, Modifier.fillMaxWidth(), BtnKind.Soft, icon = "store")
            }
            T("Разработено от Ивайло Анастасов · версия ${BuildConfig.VERSION_NAME}", Type.caption, p.inkMuted, Modifier.fillMaxWidth().navigationBarsPadding(), align = TextAlign.Center)
        }
    }
}

@Composable
fun SetupAdminScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        bg.ivo.shop.ui.Header("Първи вход", "Хранилището е празно")
        Column(Modifier.padding(horizontal = 16.dp).offset(y = (-30).dp)) {
            Card {
                T("Създай администратора", Type.heading, p.ink)
                T("Той ще добавя служителите, артикулите и настройките. Другите устройства ще го изтеглят сами.", Type.caption, p.inkMuted, Modifier.padding(top = 2.dp, bottom = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Име", name, { name = it }, placeholder = "напр. Ивайло")
                    Field("ПИН код (4–8 цифри)", pin, { if (it.length <= 8 && it.all(Char::isDigit)) pin = it }, keyboard = KeyboardType.NumberPassword, password = true)
                    Field("Повтори ПИН кода", pin2, { if (it.length <= 8 && it.all(Char::isDigit)) pin2 = it }, keyboard = KeyboardType.NumberPassword, password = true)
                }
                if (err.isNotEmpty()) T(err, Type.label, p.danger, Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(14.dp))
                Btn("Създай и влез", {
                    err = when {
                        name.isBlank() -> "Въведете име"
                        !Pin.valid(pin) -> "ПИН кодът трябва да е от 4 до 8 цифри"
                        pin != pin2 -> "ПИН кодовете не съвпадат"
                        else -> ""
                    }
                    if (err.isEmpty() && !busy) { busy = true; scope.launch { runCatching { app.createFirstAdmin(name.trim(), pin) }.onFailure { err = it.message ?: "Грешка" }; busy = false } }
                }, Modifier.fillMaxWidth(), icon = "check", enabled = !busy)
                Btn("Друго хранилище", { app.disconnect() }, Modifier.fillMaxWidth().padding(top = 4.dp), BtnKind.Ghost, height = 44.dp)
            }
        }
    }
}

fun initials(name: String) = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val v = app.version
    val users = remember(v) { app.read { it.users() } ?: emptyList() }
    val company = remember(v) { app.read { it.settings()["company_name"] } ?: "" }
    var sel by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var shake by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(users) { if (users.size == 1) sel = users[0].str("id") }
    val shakeX = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(shake) {
        if (shake > 0) for (x in listOf(-14f, 12f, -8f, 6f, 0f)) shakeX.animateTo(x, tween(55))
    }

    fun submit() {
        val id = sel ?: return
        if (busy) return
        busy = true
        scope.launch {
            runCatching { app.login(id, pin) }.onFailure { err = it.message ?: "Грешен ПИН код"; pin = ""; shake++ }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        bg.ivo.shop.ui.Header("Кой работи сега?", company.ifEmpty { "Каса и склад" }, bottomPad = 40.dp) {
            if (app.config?.mode == "github") SyncChip()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (users.isEmpty()) T("Няма служители. Изчакай синхронизацията.", Type.body, p.inkMuted)
            for (u in users) {
                val on = sel == u.str("id")
                Row(
                    Modifier.fillMaxWidth().clip(R22).background(if (on) p.primarySoft else p.surface)
                        .border(if (on) 2.dp else 1.dp, if (on) p.primary else p.line, R22)
                        .pressable({ sel = u.str("id"); pin = ""; err = "" }).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(if (on) p.primary else p.surfaceSoft), contentAlignment = Alignment.Center) {
                        T(initials(u.str("name")), Type.button, if (on) p.onPrimary else p.ink)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(u.str("name"), Type.button, p.ink)
                        T(ROLE_NAME[u.str("role")] ?: "", Type.caption, p.inkMuted)
                    }
                }
            }
        }
        // ПИН панел
        Column(
            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(p.surface)
                .navigationBarsPadding().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.offset(x = shakeX.value.dp).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(maxOf(4, pin.length)) { i ->
                    Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < pin.length) p.primary else p.surfaceSoft))
                }
            }
            T(if (err.isNotEmpty()) err else if (sel == null) "Избери името си" else "Въведи ПИН кода", Type.label, if (err.isNotEmpty()) p.danger else p.inkMuted, Modifier.padding(bottom = 8.dp))
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "del", "0", "ok")
            for (row in keys.chunked(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 5.dp)) {
                    for (k in row) {
                        val isOk = k == "ok"
                        Box(
                            Modifier.size(width = 96.dp, height = 56.dp).clip(R18)
                                .background(if (isOk) (if (sel != null && pin.length >= 4) p.primary else p.surfaceSoft) else p.surfaceSoft)
                                .pressable({
                                    err = ""
                                    when (k) {
                                        "del" -> pin = pin.dropLast(1)
                                        "ok" -> submit()
                                        else -> if (pin.length < 8) pin += k
                                    }
                                }, scaleTo = 0.92f),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                "del" -> bg.ivo.shop.ui.Icon("undo", p.ink, 22.dp)
                                "ok" -> bg.ivo.shop.ui.Icon("check", if (sel != null && pin.length >= 4) p.onPrimary else p.inkMuted, 24.dp)
                                else -> T(k, Type.title, p.ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Малък чип със състоянието на синхронизацията (в шапката). */
@Composable
fun SyncChip() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val s = app.sync
    val (icon, text) = when (s.state) {
        "syncing" -> "sync" to "Синхр…"
        "ok" -> "cloud" to if (s.pending > 0) "${s.pending} чакат" else "Синхр."
        "offline" -> "cloudoff" to "Офлайн"
        "error" -> "warn" to "Грешка"
        else -> "cloud" to "…"
    }
    Row(
        Modifier.height(32.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.onHeader.copy(alpha = 0.16f))
            .pressable({ app.syncNow() }).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        bg.ivo.shop.ui.Icon(icon, p.onHeader, 15.dp)
        T(text, Type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), p.onHeader)
    }
}
