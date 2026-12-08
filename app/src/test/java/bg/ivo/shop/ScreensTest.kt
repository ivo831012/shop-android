package bg.ivo.shop

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import bg.ivo.shop.data.AppState
import bg.ivo.shop.data.str
import bg.ivo.shop.screens.BottomNav
import bg.ivo.shop.screens.Cart
import bg.ivo.shop.screens.ConnectScreen
import bg.ivo.shop.screens.DocEditScreen
import bg.ivo.shop.screens.LinkDeviceScreen
import bg.ivo.shop.screens.LoginScreen
import bg.ivo.shop.screens.MoreScreen
import bg.ivo.shop.screens.MovesScreen
import bg.ivo.shop.screens.Nav
import bg.ivo.shop.screens.PosScreen
import bg.ivo.shop.screens.ProductEditScreen
import bg.ivo.shop.screens.ProductsScreen
import bg.ivo.shop.screens.ReceiptsScreen
import bg.ivo.shop.screens.ReportsScreen
import bg.ivo.shop.screens.SettingsScreen
import bg.ivo.shop.screens.SetupAdminScreen
import bg.ivo.shop.screens.StockScreen
import bg.ivo.shop.screens.UsersScreen
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.Palettes
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** Снимки на всички екрани с примерните данни — за проверка преди всяко пускане. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreensTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun shot(name: String, theme: String, app: AppState, content: @Composable () -> Unit) {
        captureRoboImage("build/shots/${theme}_$name.png") {
            CompositionLocalProvider(LocalApp provides app, LocalPalette provides Palettes.of(theme)) {
                Box(Modifier.fillMaxSize().background(Palettes.of(theme).bg)) { content() }
            }
        }
    }

    private fun withNav(app: AppState, tab: String, content: @Composable (Nav) -> Unit): @Composable () -> Unit = {
        val nav = Nav().also { it.tab = tab }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { content(nav) }
            BottomNav(nav, app.user?.role) {}
        }
    }

    @Test
    fun allScreens() {
        bg.ivo.shop.ui.Motion.on = false
        val app = AppState(ctx)
        for (theme in listOf("original", "mint")) shot("01_connect", theme, app) { ConnectScreen() }

        runBlocking { app.startDemo() }
        for (theme in listOf("original", "mint")) shot("02_login", theme, app) { LoginScreen() }

        val admin = app.read { c -> c.users().first { it.str("role") == "admin" }.str("id") }!!
        runBlocking { app.login(admin, "0000") }

        // няколко продажби и чернова, за да има какво да се види
        val prods = app.read { it.products("p.active = 1 AND p.sellable = 1") }!!
        runBlocking {
            for ((i, pay) in listOf("cash", "card", "cash", "cash").withIndex()) {
                val a = prods[i * 3 % prods.size]; val b = prods[(i * 5 + 2) % prods.size]
                app.act("POST", "/orders/pay", JSONObject().put("uid", UUID.randomUUID().toString()).put("payment", pay)
                    .put("lines", JSONArray().put(JSONObject().put("product_id", a.str("id")).put("qty", 2)).put(JSONObject().put("product_id", b.str("id")).put("qty", 1))))
            }
            val water = app.read { it.byBarcode("3800048200118") }!!
            app.act("POST", "/documents", JSONObject().put("type", "writeoff").put("lines", JSONArray().put(JSONObject().put("product_id", water.str("id")).put("qty", 2))))
        }
        val cappuccino = app.read { it.byBarcode("3800501000028") }!!
        val water = app.read { it.byBarcode("3800048200118") }!!
        val doc = app.read { c -> c.documents().first { it.str("status") == "draft" }.str("id") }!!

        for (theme in listOf("original", "mint")) {
            shot("03_pos", theme, app, withNav(app, "pos") { PosScreen(it, Cart(), {}) })
            shot("04_pos_cart", theme, app, withNav(app, "pos") {
                val cart = Cart().apply { add(cappuccino); add(cappuccino); add(water) }
                PosScreen(it, cart, {})
            })
            shot("05_checkout", theme, app, withNav(app, "pos") {
                val cart = Cart().apply { add(cappuccino); add(cappuccino); add(water) }
                PosScreen(it, cart, {}, initialSheet = true)
            })
            shot("06_stock", theme, app, withNav(app, "stock") { StockScreen(it) })
            shot("07_stock_docs", theme, app, withNav(app, "stock") { StockScreen(it, "docs") })
            shot("08_moves", theme, app) { MovesScreen(Nav(), water.str("id")) }
            shot("09_doc_new", theme, app) { DocEditScreen(Nav(), "new:delivery") }
            shot("10_doc_draft", theme, app) { DocEditScreen(Nav(), doc) }
            shot("11_reports", theme, app, withNav(app, "reports") { ReportsScreen(it) })
            shot("12_receipts", theme, app) { ReceiptsScreen(Nav(), null) }
            shot("13_more", theme, app, withNav(app, "more") { MoreScreen(it) })
            shot("14_products", theme, app) { ProductsScreen(Nav()) }
            shot("15_product_recipe", theme, app) { ProductEditScreen(Nav(), cappuccino.str("id")) }
            shot("16_product_new", theme, app) { ProductEditScreen(Nav(), null) }
            shot("17_users", theme, app) { UsersScreen(Nav()) }
            shot("18_settings", theme, app) { SettingsScreen(Nav()) }
            shot("19_link", theme, app) { LinkDeviceScreen(Nav()) }
            shot("20_setup", theme, app) { SetupAdminScreen() }
        }
    }
}
