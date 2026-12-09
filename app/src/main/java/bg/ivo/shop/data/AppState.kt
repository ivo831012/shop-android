package bg.ivo.shop.data

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Config(
    val mode: String, // "github" | "demo"
    val owner: String = "", val repo: String = "", val token: String = "", val branch: String = "main",
    val deviceId: String, val deviceName: String = "",
) {
    val folder get() = if (mode == "demo") "demo" else "gh_${owner}_$repo".replace(Regex("[^A-Za-z0-9_.-]"), "_")
}

data class SyncStatus(val state: String = "idle", val message: String = "", val at: Long = 0L, val pending: Int = 0)

/** Състоянието на приложението: връзка, база, вход, синхронизация. */
class AppState(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("shop", Context.MODE_PRIVATE)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mutex = Mutex()

    var config by mutableStateOf(loadConfig()); private set
    var engine by mutableStateOf<Engine?>(null); private set
    var user by mutableStateOf(loadUser()); private set
    var themeId by mutableStateOf(prefs.getString("theme", "original") ?: "original"); private set
    var sync by mutableStateOf(SyncStatus()); private set
    /** Расте при всяка промяна на данните — екраните се презареждат по него. */
    var version by mutableIntStateOf(0); private set
    var loading by mutableStateOf(false); private set

    private var syncJob: Job? = null

    init { config?.let { open(it) } }

    private fun loadConfig(): Config? {
        val s = prefs.getString("config", null) ?: return null
        return runCatching {
            val o = JSONObject(s)
            Config(o.getString("mode"), o.optString("owner"), o.optString("repo"), o.optString("token"), o.optString("branch", "main"),
                o.getString("deviceId"), o.optString("deviceName"))
        }.getOrNull()
    }

    private fun saveConfig(c: Config?) {
        prefs.edit().apply {
            if (c == null) remove("config") else putString("config", JSONObject().put("mode", c.mode).put("owner", c.owner).put("repo", c.repo)
                .put("token", c.token).put("branch", c.branch).put("deviceId", c.deviceId).put("deviceName", c.deviceName).toString())
        }.apply()
        config = c
    }

    private fun loadUser(): User? = prefs.getString("user", null)?.let { s ->
        runCatching { JSONObject(s).let { User(it.getString("id"), it.getString("name"), it.getString("role")) } }.getOrNull()
    }

    fun setTheme(id: String) { themeId = id; prefs.edit().putString("theme", id).apply() }

    private fun dirOf(c: Config) = File(ctx.filesDir, "data/${c.folder}/${c.deviceId}")

    private fun open(c: Config) {
        loading = true
        scope.launch {
            val e = withContext(Dispatchers.IO) { Engine(dirOf(c), c.deviceId) }
            e.onChange = { what ->
                scope.launch {
                    version++
                    if (what == "local" && c.mode == "github") { delay(1500); syncNow() }
                }
            }
            engine = e
            if (user != null && !e.userActive(user!!.id)) logout()
            loading = false
            version++
            if (c.mode == "github") startSyncLoop()
        }
    }

    // ---------- връзка ----------
    /** Проверява хранилището и ключа и свързва устройството. Хвърля SyncError при проблем. */
    suspend fun connectGitHub(repoFull: String, token: String, deviceName: String) {
        val m = Regex("^\\s*(?:https?://github\\.com/)?([\\w.-]+)/([\\w.-]+?)(?:\\.git)?/?\\s*$").find(repoFull)
            ?: throw SyncError("Въведете хранилището като собственик/име, напр. ivo831012/shop-data", 400)
        val (owner, repo) = m.destructured
        val gh = GitHub(owner, repo, token.trim())
        val info = withContext(Dispatchers.IO) { gh.info() }
        if (!info.canPush) throw SyncError("Ключът няма право да пише в хранилището", 403)
        val c = Config("github", owner, repo, token.trim(), info.branch, UUID.randomUUID().toString(), deviceName.trim().ifEmpty { android.os.Build.MODEL ?: "Телефон" })
        saveConfig(c)
        logoutLocal()
        engine = null
        loading = true
        val e = withContext(Dispatchers.IO) { Engine(dirOf(c), c.deviceId) }
        e.onChange = { what -> scope.launch { version++; if (what == "local") { delay(1500); syncNow() } } }
        engine = e
        runCatching { withContext(Dispatchers.IO) { syncOnce(gh, e, c.branch, SyncState(File(dirOf(c), "sync.json")), c.deviceName) } }
            .onSuccess { sync = SyncStatus("ok", at = System.currentTimeMillis()) }
            .onFailure { sync = SyncStatus("error", it.message ?: "") }
        loading = false
        version++
        startSyncLoop()
    }

    suspend fun startDemo() {
        val c = Config("demo", deviceId = UUID.randomUUID().toString(), deviceName = "Пробно")
        File(ctx.filesDir, "data/demo").deleteRecursively()
        saveConfig(c)
        logoutLocal()
        loading = true
        val e = withContext(Dispatchers.IO) {
            Engine(dirOf(c), c.deviceId).also { en ->
                val id = en.mutate("POST", "/users", JSONObject().put("name", "Администратор").put("role", "admin").put("pin", "0000"), null) as String
                Seed.demo(en, User(id, "Администратор", "admin"))
            }
        }
        e.onChange = { scope.launch { version++ } }
        engine = e
        loading = false
        version++
    }

    /** Връзка за друго устройство: shop://connect?r=собственик/хранилище&t=ключ */
    fun connectLink(): String? {
        val c = config ?: return null
        if (c.mode != "github") return null
        val payload = JSONObject().put("r", "${c.owner}/${c.repo}").put("t", c.token).toString()
        return "shopconnect:" + Base64.encodeToString(payload.toByteArray(), Base64.NO_WRAP or Base64.URL_SAFE)
    }

    fun parseLink(s: String): Pair<String, String>? = runCatching {
        val raw = s.trim().substringAfter("shopconnect:", "")
        if (raw.isEmpty()) return null
        val o = JSONObject(String(Base64.decode(raw, Base64.NO_WRAP or Base64.URL_SAFE)))
        o.getString("r") to o.getString("t")
    }.getOrNull()

    /** Прекъсва връзката на това устройство. Данните в GitHub остават. */
    fun disconnect() {
        syncJob?.cancel()
        config?.let { File(ctx.filesDir, "data/${it.folder}").deleteRecursively() }
        engine = null
        logoutLocal()
        saveConfig(null)
        sync = SyncStatus()
    }

    // ---------- вход ----------
    suspend fun login(userId: String, pin: String) {
        val e = engine ?: return
        val u = withContext(Dispatchers.Default) { e.login(userId, pin) }
        user = u
        prefs.edit().putString("user", JSONObject().put("id", u.id).put("name", u.name).put("role", u.role).toString()).apply()
    }

    private fun logoutLocal() { user = null; prefs.edit().remove("user").apply() }
    fun logout() = logoutLocal()

    suspend fun createFirstAdmin(name: String, pin: String, demo: Boolean = false) {
        val e = engine ?: return
        withContext(Dispatchers.Default) {
            val id = e.mutate("POST", "/users", JSONObject().put("name", name).put("role", "admin").put("pin", pin), null) as String
            val u = e.login(id, pin)
            if (demo) Seed.demo(e, u)
            u
        }.let { u ->
            user = u
            prefs.edit().putString("user", JSONObject().put("id", u.id).put("name", u.name).put("role", u.role).toString()).apply()
        }
    }

    // ---------- промени ----------
    /** Изпълнява промяна от името на влезлия потребител. */
    suspend fun act(method: String, path: String, body: JSONObject = JSONObject()): Any? {
        val e = engine ?: throw ShopError(500, "Няма база")
        return mutex.withLock { withContext(Dispatchers.Default) { e.mutate(method, path, body, user) } }
    }

    fun <T> read(fn: (Core) -> T): T? = engine?.read(fn)

    // ---------- синхронизация ----------
    private fun startSyncLoop() {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (true) {
                syncNow()
                delay(20_000)
            }
        }
    }

    private val syncMutex = Mutex()

    fun syncNow() {
        val c = config ?: return
        val e = engine ?: return
        if (c.mode != "github") return
        scope.launch {
            if (syncMutex.isLocked) return@launch
            syncMutex.withLock {
                sync = sync.copy(state = "syncing")
                runCatching {
                    withContext(Dispatchers.IO) {
                        syncOnce(GitHub(c.owner, c.repo, c.token), e, c.branch, SyncState(File(dirOf(c), "sync.json")), c.deviceName)
                    }
                }.onSuccess { sync = SyncStatus("ok", at = System.currentTimeMillis(), pending = pending(c, e)) }
                    .onFailure { sync = SyncStatus(if ((it as? SyncError)?.status == 0) "offline" else "error", it.message ?: "Грешка", sync.at, pending(c, e)) }
            }
        }
    }

    private fun pending(c: Config, e: Engine): Int {
        val st = SyncState(File(dirOf(c), "sync.json"))
        return e.ownFiles().sumOf { (p, ops) -> maxOf(0, ops.size - (st.pushed[p] ?: 0)) }
    }
}
