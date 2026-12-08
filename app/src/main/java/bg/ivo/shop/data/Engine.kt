package bg.ivo.shop.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Двигател на устройството — превод на core/engine.js.
 * Всяка промяна е операция {id, d, s, ts, u, m, p, b}. Базата е резултатът от
 * прилагането на всички операции в един и същ ред, така всички устройства стигат до едно и също.
 * Операциите се пазят като файлове ops/<устройство>/<ден>.json — същите като в GitHub.
 */
class Engine(private val dir: File, val deviceId: String) {
    val code: String = deviceId.replace("-", "").take(3).uppercase()
    private val files = LinkedHashMap<String, MutableList<JSONObject>>()
    private val known = HashSet<String>()
    private var log: List<JSONObject> = emptyList()
    private var lastKey = ""
    lateinit var db: Db; private set
    lateinit var core: Core; private set
    private var counters = JSONObject().put("seq", 0).put("order", 0).put("doc", 0)

    var onChange: ((String) -> Unit)? = null

    init {
        dir.mkdirs()
        File(dir, "counters.json").takeIf { it.exists() }?.let { runCatching { counters = JSONObject(it.readText()) } }
        val opsDir = File(dir, "ops")
        opsDir.walkTopDown().filter { it.isFile && it.name.endsWith(".json") }.forEach { f ->
            runCatching { addToLog(toList(JSONArray(f.readText()))) }
        }
        rebuild()
    }

    companion object {
        fun opKey(op: JSONObject) = "${op.getLong("ts").toString().padStart(15, '0')}|${op.getString("d")}|${op.getLong("s").toString().padStart(9, '0')}"
        fun opFile(op: JSONObject): String {
            val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(op.getLong("ts")))
            return "ops/${op.getString("d")}/$day.json"
        }
        fun toList(a: JSONArray) = (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }

    private fun fresh() {
        if (::db.isInitialized) db.close()
        db = Db()
        core = Core(db)
    }

    private fun userOf(op: JSONObject): User? = op.optJSONObject("u")?.let { User(it.sv("id") ?: "", "", it.sv("role") ?: "") }

    private fun applyOp(op: JSONObject) {
        try {
            core.handle(op.getString("m"), op.getString("p"), JSONObject(op.optJSONObject("b")?.toString() ?: "{}"), userOf(op), sqlNow(op.getLong("ts")), true)
        } catch (_: Exception) {
            // операцията е отказана еднакво на всички устройства — продължаваме
        }
        lastKey = opKey(op)
    }

    private fun rebuild() {
        fresh()
        lastKey = ""
        for (op in log) applyOp(op)
    }

    private fun addToLog(ops: List<JSONObject>): List<JSONObject> {
        val added = ArrayList<JSONObject>()
        for (op in ops) {
            val id = op.optString("id"); if (id.isEmpty() || !known.add(id)) continue
            files.getOrPut(opFile(op)) { ArrayList() }.add(op)
            added.add(op)
        }
        if (added.isNotEmpty()) log = (log + added).sortedBy { opKey(it) }
        return added
    }

    private fun persist(paths: Collection<String>) {
        for (p in paths) {
            val f = File(dir, p); f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(JSONArray(files[p] ?: emptyList<JSONObject>()).toString())
            tmp.renameTo(f)
        }
    }

    private fun saveCounters() = File(dir, "counters.json").writeText(counters.toString())

    // ---------- локални промени ----------
    private fun prepare(method: String, path: String, body: JSONObject): JSONObject {
        val b = JSONObject(body.toString())
        if (path.startsWith("/users") && b.has("pin")) {
            val pin = b.sv("pin")
            b.remove("pin")
            if (!pin.isNullOrEmpty()) {
                if (!Pin.valid(pin)) fail(400, "ПИН кодът трябва да е от 4 до 8 цифри")
                b.put("pin_hash", Pin.hash(pin))
            }
        }
        if (method == "POST" && path in listOf("/users", "/categories", "/products", "/tables", "/documents") && b.sv("id").isNullOrEmpty())
            b.put("id", UUID.randomUUID().toString())
        if (method == "POST" && path == "/documents" && b.sv("number").isNullOrEmpty()) {
            counters.put("doc", counters.optInt("doc") + 1)
            val pre = mapOf("delivery" to "Д", "writeoff" to "Б", "revision" to "Р")[b.sv("type") ?: "delivery"] ?: "Д"
            b.put("number", "$pre-$code-${counters.optInt("doc").toString().padStart(4, '0')}")
        }
        if (method == "POST" && (path == "/orders" || path == "/orders/pay") && !b.sv("uid").isNullOrEmpty()) {
            val exists = db.get("SELECT number FROM orders WHERE id = ?", b.sv("uid"))
            if (exists != null) b.put("number", exists.str("number"))
            else if (b.sv("number").isNullOrEmpty()) { counters.put("order", counters.optInt("order") + 1); b.put("number", "$code-${counters.optInt("order")}") }
        }
        return b
    }

    @Synchronized
    fun mutate(method: String, path: String, body: JSONObject = JSONObject(), user: User?): Any? {
        val b = prepare(method, path, body)
        val last = lastKey.take(15).toLongOrNull()?.plus(1) ?: 0L
        val ts = maxOf(System.currentTimeMillis(), last)
        counters.put("seq", counters.optLong("seq") + 1)
        val op = JSONObject()
            .put("id", UUID.randomUUID().toString()).put("d", deviceId).put("s", counters.optLong("seq")).put("ts", ts)
            .put("u", if (user != null) JSONObject().put("id", user.id).put("role", user.role) else JSONObject.NULL)
            .put("m", method).put("p", path).put("b", b)
        val result = core.handle(method, path, JSONObject(b.toString()), user ?: User("", "", "admin"), sqlNow(ts), false)
        lastKey = opKey(op)
        addToLog(listOf(op))
        persist(listOf(opFile(op)))
        saveCounters()
        onChange?.invoke("local")
        return result
    }

    /** Приема операции от другите устройства. Връща броя на новите. */
    @Synchronized
    fun merge(ops: List<JSONObject>): Int {
        val added = addToLog(ops.filter { it.optString("d") != deviceId })
        if (added.isEmpty()) return 0
        persist(added.map { opFile(it) }.toSet())
        val minKey = added.minOf { opKey(it) }
        if (minKey > lastKey) added.sortedBy { opKey(it) }.forEach { applyOp(it) } else rebuild()
        onChange?.invoke("remote")
        return added.size
    }

    @Synchronized
    fun ownFiles(): List<Pair<String, List<JSONObject>>> =
        files.filter { it.key.startsWith("ops/$deviceId/") }.map { it.key to it.value.toList() }

    @Synchronized
    fun <T> read(fn: (Core) -> T): T = fn(core)

    fun login(userId: String, pin: String): User {
        val u = read { it.db.get("SELECT * FROM users WHERE id = ? AND active = 1", userId) }
        if (u == null || !Pin.verify(pin, u.str("pin_hash"))) fail(401, "Грешен ПИН код")
        return User(u.str("id"), u.str("name"), u.str("role"))
    }

    fun isEmpty(): Boolean = read { it.db.get("SELECT COUNT(*) n FROM users")!!.i("n") == 0L }
    fun userActive(id: String): Boolean = read { it.db.get("SELECT id FROM users WHERE id = ? AND active = 1", id) != null }
    val size get() = log.size
}
