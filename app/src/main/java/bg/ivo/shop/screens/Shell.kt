package bg.ivo.shop.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bg.ivo.shop.BuildConfig
import bg.ivo.shop.LocalApp
import bg.ivo.shop.data.ROLE_NAME
import bg.ivo.shop.ui.Btn
import bg.ivo.shop.ui.BtnKind
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Divider
import bg.ivo.shop.ui.Icon
import bg.ivo.shop.ui.Modal
import bg.ivo.shop.ui.R10
import bg.ivo.shop.ui.T
import bg.ivo.shop.ui.ToastHost
import bg.ivo.shop.ui.Type
import bg.ivo.shop.ui.initials
import bg.ivo.shop.ui.pressable

data class Tab(val id: String, val label: String, val icon: String, val roles: List<String>)

val TABS = listOf(
    Tab("pos", "Каса", "pos", listOf("admin", "manager", "cashier")),
    Tab("stock", "Склад", "stock", listOf("admin", "manager", "stock")),
    Tab("items", "Артикули", "items", listOf("admin", "manager", "stock")),
    Tab("reports", "Отчети", "chart", listOf("admin", "manager")),
    Tab("users", "Хора", "users", listOf("admin")),
    Tab("settings", "Настройки", "settings", listOf("admin")),
)

/** Основният екран след вход: страниците и менюто отдолу, както на сайта на телефон. */
@Composable
fun Shell(initialTab: String? = null) {
    val app = LocalApp.current
    val role = app.user?.role ?: "cashier"
    val tabs = TABS.filter { role in it.roles }
    var tab by rememberSaveable { mutableStateOf(initialTab ?: tabs.firstOrNull()?.id ?: "pos") }
    if (tabs.none { it.id == tab }) tab = tabs.firstOrNull()?.id ?: "pos"
    var profile by remember { mutableStateOf(false) }
    val first = tabs.firstOrNull()?.id
    BackHandler(tab != first) { if (first != null) tab = first }

    Box(Modifier.fillMaxSize().background(C.bg)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(tab, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(100)) }, label = "tab") { t ->
                    when (t) {
                        "stock" -> StockScreen()
                        "items" -> ProductsScreen()
                        "reports" -> ReportsScreen()
                        "users" -> UsersScreen()
                        "settings" -> SettingsScreen()
                        else -> PosScreen()
                    }
                }
            }
            NavBar(tabs, tab, { tab = it }, app.user?.name ?: "", { profile = true })
        }
        ToastHost()
        ProfileModal(profile) { profile = false }
    }
}

@Composable
fun NavBar(tabs: List<Tab>, tab: String, onTab: (String) -> Unit, name: String, onAvatar: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(C.bg)) {
        Divider(color = C.line)
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { t ->
                val on = t.id == tab
                val bg by animateColorAsState(if (on) C.accSoft else C.bg, label = "nav")
                Column(
                    Modifier.weight(1f).clip(R10).background(bg).pressable({ onTab(t.id) }, scaleTo = 0.94f).padding(top = 7.dp, bottom = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(t.icon, if (on) C.acc else C.mute, 22.dp)
                    T(t.label, Type.small.copy(fontSize = Type.small.fontSize * 0.88f, fontWeight = FontWeight(600)), if (on) C.acc else C.mute, maxLines = 1)
                }
            }
            Box(Modifier.padding(horizontal = 6.dp).size(34.dp).clip(CircleShape).background(C.acc).pressable(onAvatar, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                T(initials(name), Type.btn.copy(fontSize = Type.btn.fontSize * 0.86f), C.accInk)
            }
        }
    }
}

/** Профилът: кой е влязъл, синхронизация, обновяване, смяна на потребител. */
@Composable
fun ProfileModal(visible: Boolean, onClose: () -> Unit) {
    val app = LocalApp.current
    val u = app.user
    Modal(visible, u?.name ?: "", onClose, footer = {
        Btn("Смени потребител", { onClose(); app.logout() }, icon = "logout")
    }) {
        T(ROLE_NAME[u?.role] ?: "", Type.sub, C.mute)
        SyncCard()
        UpdateCard()
        T("Разработено от Ивайло Анастасов · версия ${BuildConfig.VERSION_NAME}", Type.small, C.faint)
    }
}

