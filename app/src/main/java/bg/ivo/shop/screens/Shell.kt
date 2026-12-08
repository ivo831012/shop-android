package bg.ivo.shop.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.Row as DbRow
import bg.ivo.shop.data.d
import bg.ivo.shop.data.str
import bg.ivo.shop.scan
import bg.ivo.shop.toast
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.pressable

data class CartLine(val productId: String, val name: String, val price: Double, val vat: String, var qty: Double)

/** Количката на касата — пази се, докато сменяш разделите. */
class Cart {
    val lines: SnapshotStateList<CartLine> = mutableStateListOf()
    val count get() = lines.sumOf { it.qty }
    val total get() = bg.ivo.shop.data.money(lines.sumOf { it.qty * it.price })
    fun qtyOf(id: String) = lines.firstOrNull { it.productId == id }?.qty ?: 0.0
    fun add(p: DbRow, by: Double = 1.0) {
        val i = lines.indexOfFirst { it.productId == p.str("id") }
        if (i >= 0) lines[i] = lines[i].copy(qty = lines[i].qty + by)
        else lines.add(CartLine(p.str("id"), p.str("name"), p.d("price"), p.str("vat_group"), by))
    }
    fun set(id: String, q: Double) {
        val i = lines.indexOfFirst { it.productId == id }
        if (i < 0) return
        if (q <= 0) lines.removeAt(i) else lines[i] = lines[i].copy(qty = q)
    }
    fun clear() = lines.clear()
}

/** Отворени „страници“ над разделите (редактор на артикул, документ и т.н.). */
data class Page(val name: String, val arg: String? = null)

class Nav {
    var tab by mutableStateOf("pos")
    val stack = mutableStateListOf<Page>()
    fun open(p: Page) { stack.add(p) }
    fun back() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
}

fun canSee(role: String?, tab: String) = when (tab) {
    "stock" -> role in listOf("admin", "manager", "stock")
    "reports" -> role in listOf("admin", "manager")
    else -> true
}

@Composable
fun Shell() {
    val app = LocalApp.current
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val nav = remember { Nav() }
    val cart = remember { Cart() }
    val role = app.user?.role

    fun scanToCart() {
        ctx.scan { code ->
            val prod = app.read { it.byBarcode(code) }
            if (prod == null) ctx.toast("Няма артикул с код $code")
            else if (prod.d("sellable") == 0.0) ctx.toast("„${prod.str("name")}“ не се продава")
            else { cart.add(prod); nav.tab = "pos"; ctx.toast("+1 ${prod.str("name")}") }
        }
    }

    BackHandler(nav.stack.isNotEmpty()) { nav.back() }
    BackHandler(nav.stack.isEmpty() && nav.tab != "pos") { nav.tab = "pos" }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(nav.tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "tab") { t ->
                    when (t) {
                        "stock" -> StockScreen(nav)
                        "reports" -> ReportsScreen(nav)
                        "more" -> MoreScreen(nav)
                        else -> PosScreen(nav, cart, ::scanToCart)
                    }
                }
            }
            BottomNav(nav, role, ::scanToCart)
        }
        // страници над разделите
        AnimatedContent(
            nav.stack.lastOrNull(),
            transitionSpec = {
                (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(250)) { it / 4 } + fadeOut(tween(250)))
            },
            label = "page",
        ) { page ->
            if (page != null) Box(Modifier.fillMaxSize().background(p.bg)) {
                when (page.name) {
                    "product" -> ProductEditScreen(nav, page.arg)
                    "products" -> ProductsScreen(nav)
                    "doc" -> DocEditScreen(nav, page.arg)
                    "users" -> UsersScreen(nav)
                    "settings" -> SettingsScreen(nav)
                    "link" -> LinkDeviceScreen(nav)
                    "moves" -> MovesScreen(nav, page.arg ?: "")
                    "receipts" -> ReceiptsScreen(nav, page.arg)
                }
            }
        }
    }
}

@Composable
internal fun BottomNav(nav: Nav, role: String?, onScan: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().shadow(16.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), ambientColor = p.shadow, spotColor = p.shadow)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(p.surface)
                .navigationBarsPadding().padding(top = 10.dp, bottom = 10.dp, start = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem("pos", "Каса", "pos", nav)
            if (canSee(role, "stock")) NavItem("box", "Склад", "stock", nav) else Box(Modifier.width(64.dp))
            Box(Modifier.width(72.dp))
            if (canSee(role, "reports")) NavItem("chart", "Отчети", "reports", nav) else Box(Modifier.width(64.dp))
            NavItem("more", "Още", "more", nav)
        }
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = (-24).dp).size(68.dp).clip(CircleShape).background(p.bg).padding(5.dp)
                .clip(CircleShape).background(p.fab).pressable(onScan, scaleTo = 0.88f),
            contentAlignment = Alignment.Center,
        ) { Icon("scan", p.onFab, 26.dp) }
    }
}

@Composable
private fun NavItem(icon: String, label: String, tab: String, nav: Nav) {
    val p = LocalPalette.current
    val on = nav.tab == tab && nav.stack.isEmpty()
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(14.dp)).pressable({ nav.stack.clear(); nav.tab = tab }, scaleTo = 0.9f).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) p.primarySoft else Color.Transparent).padding(horizontal = 14.dp, vertical = 3.dp)) {
            Icon(icon, if (on) p.primaryText else p.inkMuted, 22.dp)
        }
        T(label, Type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(if (on) 800 else 600)), if (on) p.primaryText else p.inkMuted)
    }
}

/** Лист отдолу с пружина и затъмнен фон. */
@Composable
fun BottomSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    BackHandler(visible) { onDismiss() }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)).clickable(remember { MutableInteractionSource() }, null) { onDismiss() })
        }
        AnimatedVisibility(
            visible, modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { it },
            exit = slideOutVertically(tween(220)) { it },
        ) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 720.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(p.bg)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().imePadding().padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 16.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 5.dp).clip(CircleShape).background(p.line))
                content()
            }
        }
    }
}

@Composable
fun BoxScope.Toast(text: String?) {
    val p = LocalPalette.current
    AnimatedVisibility(text != null, Modifier.align(Alignment.TopCenter).padding(top = 60.dp), enter = slideInVertically { -it } + fadeIn(), exit = fadeOut()) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(p.ink).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon("check", p.bg, 18.dp)
            T(text ?: "", Type.label, p.bg)
        }
    }
}

@Suppress("unused")
private fun Modifier.outlined(c: Color) = this.border(1.dp, c, RoundedCornerShape(18.dp))
