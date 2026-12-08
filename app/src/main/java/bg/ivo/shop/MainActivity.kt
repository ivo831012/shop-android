package bg.ivo.shop

import android.app.Application
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import bg.ivo.shop.data.AppState
import bg.ivo.shop.screens.ConnectScreen
import bg.ivo.shop.screens.LoginScreen
import bg.ivo.shop.screens.SetupAdminScreen
import bg.ivo.shop.screens.Shell
import bg.ivo.shop.ui.LocalPalette
import bg.ivo.shop.ui.Palettes
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class ShopApplication : Application() {
    val state: AppState by lazy { AppState(this) }
}

val LocalApp = staticCompositionLocalOf<AppState> { error("no app") }

fun Context.toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

/** Сканиране на баркод или QR с камерата (Google Code Scanner — без разрешение за камера). */
fun Context.scan(onResult: (String) -> Unit) {
    val opts = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS).enableAutoZoom().build()
    GmsBarcodeScanning.getClient(this, opts).startScan()
        .addOnSuccessListener { b -> b.rawValue?.let(onResult) }
        .addOnFailureListener { toast("Скенерът не можа да се отвори") }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = (application as ShopApplication).state
        setContent {
            val dark = app.themeId == "original"
            androidx.compose.runtime.LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                )
            }
            CompositionLocalProvider(LocalApp provides app, LocalPalette provides Palettes.of(app.themeId)) {
                Root(app)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as ShopApplication).state.syncNow()
    }
}

@Composable
private fun Root(app: AppState) {
    val p = LocalPalette.current
    @Suppress("UNUSED_VARIABLE") val v = app.version
    val screen = when {
        app.config == null -> "connect"
        app.engine == null || app.loading -> "loading"
        app.engine!!.isEmpty() -> "setup"
        app.user == null -> "login"
        else -> "shell"
    }
    Box(Modifier.fillMaxSize().background(p.bg)) {
        AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "root") { s ->
            when (s) {
                "connect" -> ConnectScreen()
                "loading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { bg.ivo.shop.screens.Loader() }
                "setup" -> SetupAdminScreen()
                "login" -> LoginScreen()
                else -> Shell()
            }
        }
    }
}
