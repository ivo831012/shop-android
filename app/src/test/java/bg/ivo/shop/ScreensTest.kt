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
import bg.ivo.shop.data.localDate
import bg.ivo.shop.data.str
import bg.ivo.shop.screens.ConnectScreen
import bg.ivo.shop.screens.DocOpen
import bg.ivo.shop.screens.LoginScreen
import bg.ivo.shop.screens.NavBar
import bg.ivo.shop.screens.Order
import bg.ivo.shop.screens.PosScreen
import bg.ivo.shop.screens.ProductEditor
import bg.ivo.shop.screens.ProductsScreen
import bg.ivo.shop.screens.ProfileModal
import bg.ivo.shop.screens.ReportsScreen
import bg.ivo.shop.screens.SettingsScreen
import bg.ivo.shop.screens.SetupAdminScreen
import bg.ivo.shop.screens.StockScreen
import bg.ivo.shop.screens.TABS
import bg.ivo.shop.screens.UsersScreen
import bg.ivo.shop.screens.presets
import bg.ivo.shop.ui.C
import bg.ivo.shop.ui.Motion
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
open class ScreensTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    open val prefix = ""

    private fun shot(name: String, app: AppState, content: @Composable () -> Unit) {
        captureRoboImage("build/shots/$prefix$name.png") {
            CompositionLocalProvider(LocalApp provides app) {
                Box(Modifier.fillMaxSize().background(C.bg)) { content() }
            }
        }
    }

    private fun tab(app: AppState, id: String, content: @Composable () -> Unit): @Composable () -> Unit = {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { content() }
            NavBar(TABS.filter { app.user?.role in it.roles }, id, {}, app.user?.name ?: "", {})
        }
    }

    @Test
    fun allScreens() {
        Motion.on = false
        val app = AppState(ctx)
        shot("01_connect", app) { ConnectScreen() }
        shot("02_setup", app) { SetupAdminScreen() }

        runBlocking { app.startDemo() }
        shot("03_login", app) { LoginScreen() }

        val admin = app.read { c -> c.users().first { it.str("role") == "admin" }.str("id") }!!
        runBlocking { app.login(admin, "0000") }

        val prods = app.read { it.products("p.active = 1 AND p.sellable = 1") }!!
        val tables = app.read { it.tables() }!!
        runBlocking {
            for ((i, pay) in listOf("cash", "card", "cash", "cash").withIndex()) {
                val a = prods[i * 3 % prods.size]; val b = prods[(i * 5 + 2) % prods.size]
                app.act("POST", "/orders/pay", JSONObject().put("uid", UUID.randomUUID().toString()).put("payment", pay).put("kind", listOf("here", "takeaway", "delivery", "here")[i])
                    .put("lines", JSONArray().put(JSONObject().put("product_id", a.str("id")).put("qty", 2)).put(JSONObject().put("product_id", b.str("id")).put("qty", 1))))
            }
            // отворена сметка на маса 1
            app.act("POST", "/orders", JSONObject().put("uid", UUID.randomUUID().toString()).put("kind", "here").put("table_id", tables[0].str("id"))
                .put("lines", JSONArray().put(JSONObject().put("product_id", prods[1].str("id")).put("qty", 2))))
            val water = app.read { it.byBarcode("3800048200118") }!!
            app.act("POST", "/documents", JSONObject().put("type", "writeoff").put("lines", JSONArray().put(JSONObject().put("product_id", water.str("id")).put("qty", 2))))
        }
        val cappuccino = app.read { it.byBarcode("3800501000028") }!!
        val water = app.read { it.byBarcode("3800048200118") }!!
        val delivery = app.read { c -> c.documents().first { it.str("type") == "delivery" }.str("id") }!!
        fun cart() = Order().apply { add(cappuccino); add(cappuccino); add(water) }

        shot("10_pos", app, tab(app, "pos") { PosScreen() })
        shot("11_pos_cart", app, tab(app, "pos") { PosScreen(cart()) })
        shot("12_cart_sheet", app, tab(app, "pos") { PosScreen(cart(), initialSheet = true) })
        shot("13_cart_table", app, tab(app, "pos") { PosScreen(cart().apply { tableId = tables[2].str("id") }, initialSheet = true) })
        shot("14_tables", app, tab(app, "pos") { PosScreen(cart(), initialSheet = true, initialModal = "tables") })
        shot("15_open", app, tab(app, "pos") { PosScreen(initialModal = "open") })
        shot("16_pay_cash", app, tab(app, "pos") { PosScreen(cart(), initialModal = "pay:cash") })
        shot("17_pay_card", app, tab(app, "pos") { PosScreen(cart(), initialModal = "pay:card") })
        shot("18_unknown", app, tab(app, "pos") { PosScreen(initialModal = "unknown:4006381333931") })
        shot("19_new_from_scan", app, tab(app, "pos") { PosScreen(initialModal = "new:4006381333931") })

        shot("20_stock", app, tab(app, "stock") { StockScreen() })
        shot("21_stock_docs", app, tab(app, "stock") { StockScreen("docs") })
        shot("22_delivery_new", app, tab(app, "stock") { StockScreen(initialDoc = DocOpen("delivery")) })
        shot("23_delivery_posted", app, tab(app, "stock") { StockScreen(initialDoc = DocOpen("delivery", delivery)) })
        shot("24_revision", app, tab(app, "stock") { StockScreen(initialDoc = DocOpen("revision", prefill = listOf(bg.ivo.shop.screens.DocLine(water.str("id"), water.str("name"), "бр.", "40", "0,42")))) })

        shot("30_items", app, tab(app, "items") { ProductsScreen() })
        shot("31_item_recipe", app, tab(app, "items") { ProductEditor(id = cappuccino.str("id"), onClose = {}, onSaved = {}) })
        shot("32_item_goods", app, tab(app, "items") { ProductEditor(id = water.str("id"), onClose = {}, onSaved = {}) })

        val today = localDate()
        shot("40_reports_day", app, tab(app, "reports") { ReportsScreen() })
        val month = presets()[3]
        shot("41_reports_month", app, tab(app, "reports") { ReportsScreen(month.second, today) })

        shot("50_users", app, tab(app, "users") { UsersScreen() })
        shot("60_settings", app, tab(app, "settings") { SettingsScreen() })
        shot("70_profile", app, tab(app, "pos") { Box(Modifier.fillMaxSize()) { PosScreen(); ProfileModal(true) {} } })
    }
}

/** Същите екрани на много висок „телефон“ — за да се види цялото съдържание на дългите страници. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h2200dp-xxhdpi")
class TallScreensTest : ScreensTest() {
    override val prefix = "tall_"
}
