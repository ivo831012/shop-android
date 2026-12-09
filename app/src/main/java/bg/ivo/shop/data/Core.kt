package bg.ivo.shop.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class User(val id: String, val name: String, val role: String)

val ROLES = listOf("admin", "manager", "cashier", "stock")
val ROLE_NAME = mapOf("admin" to "Администратор", "manager" to "Управител", "cashier" to "Касиер", "stock" to "Склад")
val VAT = mapOf("А" to 0.0, "Б" to 20.0, "В" to 20.0, "Г" to 9.0)
private val DOC_PREFIX = mapOf("delivery" to "Д", "writeoff" to "Б", "revision" to "Р")
private val PRODUCT_FIELDS = listOf("name", "category_id", "type", "unit", "barcode", "code", "price", "vat_group", "min_stock", "sellable", "on_pos", "image", "sort")

fun money(n: Double) = Math.round(n * 100) / 100.0
fun round4(n: Double) = Math.round(n * 10000) / 10000.0

fun sqlNow(ts: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ts))
fun localDate(ts: Long = System.currentTimeMillis()): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))

// ---------- помощни за JSON (поведение като в JavaScript) ----------
fun JSONObject.has2(k: String) = has(k)
fun JSONObject.v(k: String): Any? = if (!has(k) || isNull(k)) null else get(k)
fun JSONObject.sv(k: String): String? = v(k)?.let { jsString(it) }
fun jsString(x: Any): String = when (x) {
    is Double -> if (x == Math.floor(x) && !x.isInfinite() && Math.abs(x) < 1e15) x.toLong().toString() else x.toString()
    is Float -> jsString(x.toDouble())
    else -> x.toString()
}
fun jsNum(x: Any?): Double = when (x) {
    null -> 0.0
    is Number -> x.toDouble()
    is Boolean -> if (x) 1.0 else 0.0
    is String -> if (x.isBlank()) 0.0 else x.trim().toDoubleOrNull() ?: Double.NaN
    else -> Double.NaN
}
fun truthy(x: Any?): Boolean = when (x) {
    null -> false
    is Boolean -> x
    is Number -> x.toDouble() != 0.0 && !x.toDouble().isNaN()
    is String -> x.isNotEmpty()
    else -> true
}
fun jsonValue(x: Any?): Any? = if (x == null || x == JSONObject.NULL) null else x

class Ctx(
    val body: JSONObject,
    val params: List<String>,
    val user: User?,
    val now: String,
    val replay: Boolean,
) {
    fun newId() = UUID.randomUUID().toString()
    val uid: String? get() = user?.id?.takeIf { it.isNotEmpty() }
}

/** Цялата бизнес логика — превод на core/handlers.js. Всяка промяна е детерминирана. */
class Core(val db: Db) {

    private fun need(c: Ctx, vararg roles: String) {
        val role = c.user?.role
        if (c.replay || role == "admin" || (role != null && roles.contains(role))) return
        fail(403, "Нямате права за това действие")
    }

    // ================= ПРОМЕНИ (прилагат се и при повторение) =================

    private fun r(m: String, p: String, fn: (Ctx) -> Any?): Triple<String, Regex, (Ctx) -> Any?> = Triple(m, Regex(p), fn)

    private val routes: List<Triple<String, Regex, (Ctx) -> Any?>> = listOf(
        r("POST", "^/users$") { createUser(it) },
        r("PUT", "^/users/([^/]+)$") { updateUser(it) },
        r("PUT", "^/settings$") { putSettings(it) },
        r("POST", "^/categories$") { createCategory(it) },
        r("PUT", "^/categories/([^/]+)$") { updateCategory(it) },
        r("DELETE", "^/categories/([^/]+)$") { deleteCategory(it) },
        r("POST", "^/products$") { c -> saveProduct(c, null) },
        r("PUT", "^/products/([^/]+)$") { c -> saveProduct(c, c.params[0]) },
        r("DELETE", "^/products/([^/]+)$") { deleteProduct(it) },
        r("POST", "^/tables$") { createTable(it) },
        r("DELETE", "^/tables/([^/]+)$") { deleteTable(it) },
        r("POST", "^/documents$") { c -> saveDoc(c, null) },
        r("PUT", "^/documents/([^/]+)$") { c -> saveDoc(c, c.params[0]) },
        r("POST", "^/documents/([^/]+)/post$") { postDoc(it) },
        r("DELETE", "^/documents/([^/]+)$") { deleteDoc(it) },
        r("POST", "^/orders/pay$") { payOrder(it) },
        r("POST", "^/orders$") { saveOrder(it) },
        r("POST", "^/orders/([^/]+)/void$") { voidOrder(it) },
    )

    fun handle(method: String, path: String, body: JSONObject, user: User?, now: String, replay: Boolean): Any? {
        val p = path.substringBefore('?')
        for ((m, re, fn) in routes) {
            if (m != method) continue
            val match = re.find(p) ?: continue
            val params = match.groupValues.drop(1).map { java.net.URLDecoder.decode(it, "UTF-8") }
            val c = Ctx(body, params, user, now, replay)
            return db.tx { fn(c) }
        }
        fail(404, "Няма такъв адрес")
    }

    // ---------- потребители ----------
    private fun createUser(c: Ctx): Any? {
        need(c)
        val name = c.body.sv("name")?.trim().orEmpty()
        val role = c.body.sv("role")
        val pinHash = c.body.sv("pin_hash")
        if (name.isEmpty()) fail(400, "Въведете име")
        if (role !in ROLES) fail(400, "Изберете роля")
        if (pinHash.isNullOrEmpty()) fail(400, "Въведете ПИН код")
        val uid = c.body.sv("id") ?: c.newId()
        db.run("INSERT INTO users(id, name, role, pin_hash, created_at) VALUES (?,?,?,?,?)", uid, name, role, pinHash, c.now)
        return uid
    }

    private fun updateUser(c: Ctx): Any? {
        need(c)
        val id = c.params[0]
        val role = c.body.sv("role")
        if (role != null && role !in ROLES) fail(400, "Невалидна роля")
        val activeRaw = if (c.body.has("active")) jsonValue(c.body.get("active")) else Unit
        val deactivating = c.body.has("active") && !truthy(activeRaw)
        if (!c.replay && (deactivating || (role != null && role != "admin")) && id == c.uid) fail(400, "Не можете да отнемете собствените си права")
        val active: Any? = if (!c.body.has("active")) null else if (truthy(activeRaw)) 1L else 0L
        db.run("UPDATE users SET name = COALESCE(?, name), role = COALESCE(?, role), active = COALESCE(?, active) WHERE id = ?",
            c.body.sv("name"), role, active, id)
        c.body.sv("pin_hash")?.takeIf { it.isNotEmpty() }?.let { db.run("UPDATE users SET pin_hash = ? WHERE id = ?", it, id) }
        return id
    }

    // ---------- настройки ----------
    private fun putSettings(c: Ctx): Any? {
        need(c)
        for (k in c.body.keys()) db.run("INSERT OR REPLACE INTO settings(key, value) VALUES (?, ?)", k, c.body.sv(k) ?: "")
        return null
    }

    // ---------- категории ----------
    private fun createCategory(c: Ctx): Any? {
        need(c, "manager")
        val name = c.body.sv("name")?.trim().orEmpty()
        if (name.isEmpty()) fail(400, "Въведете име на категорията")
        val cid = c.body.sv("id") ?: c.newId()
        db.run("INSERT INTO categories(id, name, color, icon, sort) VALUES (?,?,?,?,?)", cid, name,
            c.body.sv("color") ?: "stone", c.body.sv("icon") ?: "box", c.body.v("sort") ?: 0L)
        return cid
    }

    private fun updateCategory(c: Ctx): Any? {
        need(c, "manager")
        db.run("UPDATE categories SET name = COALESCE(?, name), color = COALESCE(?, color), icon = COALESCE(?, icon), sort = COALESCE(?, sort) WHERE id = ?",
            c.body.sv("name"), c.body.sv("color"), c.body.sv("icon"), c.body.v("sort"), c.params[0])
        return c.params[0]
    }

    private fun deleteCategory(c: Ctx): Any? {
        need(c, "manager")
        db.run("UPDATE categories SET active = 0 WHERE id = ?", c.params[0])
        db.run("UPDATE products SET category_id = NULL WHERE category_id = ?", c.params[0])
        return null
    }

    // ---------- артикули ----------
    private fun saveProduct(c: Ctx, pid: String?): Any? {
        need(c, "manager", "stock")
        val body = c.body
        val data = LinkedHashMap<String, Any?>()
        for (f in PRODUCT_FIELDS) if (body.has(f)) {
            val raw = jsonValue(body.get(f))
            data[f] = if (raw == "") null else raw
        }
        if ("name" in data && (data["name"]?.toString()?.trim().isNullOrEmpty())) fail(400, "Въведете име на артикула")
        if ("vat_group" in data && data["vat_group"]?.toString() !in VAT) fail(400, "Невалидна ДДС група")
        for (b in listOf("sellable", "on_pos")) if (b in data) data[b] = if (truthy(data[b])) 1L else 0L
        data["barcode"]?.let { data["barcode"] = jsString(it) }
        val bc = data["barcode"] as String?
        if (!bc.isNullOrEmpty() && !c.replay) {
            db.get("SELECT name FROM products WHERE barcode = ? AND active = 1 AND id != ?", bc, pid ?: "")?.let {
                fail(409, "Баркодът вече е на „${it.str("name")}“")
            }
        }
        var id = pid
        if (id == null) {
            if (!truthy(data["name"])) fail(400, "Въведете име на артикула")
            id = body.sv("id") ?: c.newId()
            data["id"] = id
            data["updated_at"] = c.now
            val keys = data.keys.toList()
            db.run("INSERT INTO products(${keys.joinToString(",")}) VALUES (${keys.joinToString(",") { "?" }})", *keys.map { data[it] }.toTypedArray())
        } else {
            if (db.get("SELECT id FROM products WHERE id = ?", id) == null) fail(404, "Няма такъв артикул")
            val keys = data.keys.toList()
            if (keys.isNotEmpty()) db.run("UPDATE products SET ${keys.joinToString(", ") { "$it = ?" }}, updated_at = ? WHERE id = ?",
                *(keys.map { data[it] } + listOf(c.now, id)).toTypedArray())
        }
        val comps = body.optJSONArray("components")
        if (comps != null) {
            db.run("DELETE FROM product_components WHERE product_id = ?", id)
            for (i in 0 until comps.length()) {
                val comp = comps.optJSONObject(i) ?: continue
                val cid = comp.sv("id")
                if (cid == id) fail(400, "Артикулът не може да съдържа себе си")
                val q = jsNum(comp.v("qty"))
                if (q > 0 && db.get("SELECT id FROM products WHERE id = ?", cid) != null)
                    db.run("INSERT OR REPLACE INTO product_components(product_id, component_id, qty) VALUES (?,?,?)", id, cid, q)
            }
        }
        return id
    }

    private fun deleteProduct(c: Ctx): Any? {
        need(c, "manager")
        db.run("UPDATE products SET active = 0, barcode = NULL, updated_at = ? WHERE id = ?", c.now, c.params[0])
        return null
    }

    // ---------- маси ----------
    private fun createTable(c: Ctx): Any? {
        need(c, "manager")
        val name = c.body.sv("name")?.trim().orEmpty()
        if (name.isEmpty()) fail(400, "Въведете име на масата")
        val tid = c.body.sv("id") ?: c.newId()
        val max = db.get("SELECT COALESCE(MAX(sort), 0) m FROM tables")!!.i("m")
        db.run("INSERT INTO tables(id, name, zone, sort) VALUES (?,?,?,?)", tid, name, c.body.sv("zone") ?: "Зала", max + 1)
        return tid
    }

    private fun deleteTable(c: Ctx): Any? {
        need(c, "manager")
        db.run("UPDATE tables SET active = 0 WHERE id = ?", c.params[0])
        return null
    }

    // ---------- склад ----------
    fun addMove(now: String, productId: String, qty: Double, reason: String, refType: String? = null, refId: String? = null) {
        if (qty == 0.0 || qty.isNaN()) return
        db.run("INSERT OR IGNORE INTO stock(product_id, qty) VALUES (?, 0)", productId)
        db.run("UPDATE stock SET qty = round(qty + ?, 4) WHERE product_id = ?", qty, productId)
        db.run("INSERT INTO stock_moves(product_id, qty, reason, ref_type, ref_id, created_at) VALUES (?,?,?,?,?,?)",
            productId, round4(qty), reason, refType, refId, now)
    }

    fun expandForStock(productId: String, qty: Double, out: LinkedHashMap<String, Double> = LinkedHashMap(), depth: Int = 0): LinkedHashMap<String, Double> {
        if (depth > 8) fail(400, "Рецептата съдържа сама себе си")
        val p = db.get("SELECT id, type FROM products WHERE id = ?", productId) ?: return out
        if (p.str("type") == "service") return out
        if (p.str("type") == "goods") { out[p.str("id")] = round4((out[p.str("id")] ?: 0.0) + qty); return out }
        for (comp in db.all("SELECT component_id, qty FROM product_components WHERE product_id = ?", p.str("id")))
            expandForStock(comp.str("component_id"), comp.d("qty") * qty, out, depth + 1)
        return out
    }

    fun costOf(productId: String, depth: Int = 0): Double {
        if (depth > 8) return 0.0
        val p = db.get("SELECT id, type, cost FROM products WHERE id = ?", productId) ?: return 0.0
        if (p.str("type") == "goods" || p.str("type") == "service") return p.d("cost")
        return round4(db.all("SELECT component_id, qty FROM product_components WHERE product_id = ?", p.str("id"))
            .sumOf { it.d("qty") * costOf(it.str("component_id"), depth + 1) })
    }

    private fun postSale(now: String, orderId: String) {
        val need = LinkedHashMap<String, Double>()
        for (l in db.all("SELECT product_id, qty FROM order_lines WHERE order_id = ?", orderId)) expandForStock(l.str("product_id"), l.d("qty"), need)
        for ((pid, q) in need) addMove(now, pid, -q, "sale", "order", orderId)
    }

    private fun reverseSale(now: String, orderId: String) {
        for (m in db.all("SELECT product_id, qty FROM stock_moves WHERE ref_type = 'order' AND ref_id = ? AND reason = 'sale'", orderId))
            addMove(now, m.str("product_id"), -m.d("qty"), "void", "order", orderId)
    }

    private fun saveDoc(c: Ctx, docId: String?): Any? {
        need(c, "manager", "stock")
        val type = c.body.sv("type") ?: "delivery"
        if (type !in DOC_PREFIX) fail(400, "Невалиден вид документ")
        val partner = c.body.sv("partner"); val invoice = c.body.sv("invoice_no"); val note = c.body.sv("note"); val date = c.body.sv("date")
        var id = docId
        if (id != null) {
            val d = db.get("SELECT status FROM documents WHERE id = ?", id) ?: fail(404, "Няма такъв документ")
            if (d.str("status") == "posted") fail(409, "Заприходен документ не може да се променя")
            db.run("UPDATE documents SET partner = ?, invoice_no = ?, date = COALESCE(?, date), note = ? WHERE id = ?", partner, invoice, date, note, id)
        } else {
            id = c.body.sv("id") ?: c.newId()
            val number = c.body.sv("number") ?: "${DOC_PREFIX[type]}-${(db.get("SELECT COUNT(*) n FROM documents WHERE type = ?", type)!!.i("n") + 1).toString().padStart(6, '0')}"
            db.run("INSERT INTO documents(id, type, number, partner, invoice_no, date, note, user_id, created_at) VALUES (?,?,?,?,?,?,?,?,?)",
                id, type, number, partner, invoice, if (date.isNullOrEmpty()) c.now.take(10) else date, note, c.uid, c.now)
        }
        val lines = c.body.optJSONArray("lines")
        if (lines != null) {
            db.run("DELETE FROM document_lines WHERE document_id = ?", id)
            for (i in 0 until lines.length()) {
                val l = lines.optJSONObject(i) ?: continue
                val pid = l.sv("product_id")
                if (db.get("SELECT id FROM products WHERE id = ?", pid) == null) continue
                val q = jsNum(l.v("qty")).let { if (it.isNaN()) 0.0 else it }
                val pr = jsNum(l.v("price")).let { if (it.isNaN()) 0.0 else it }
                if (q != 0.0 || type == "revision") db.run("INSERT INTO document_lines(document_id, product_id, qty, price) VALUES (?,?,?,?)", id, pid, q, pr)
            }
        }
        return id
    }

    private fun postDoc(c: Ctx): Any? {
        need(c, "manager", "stock")
        val docId = c.params[0]
        val doc = db.get("SELECT * FROM documents WHERE id = ?", docId) ?: fail(404, "Няма такъв документ")
        if (doc.str("status") == "posted") fail(409, "Документът вече е заприходен")
        val lines = db.all("SELECT * FROM document_lines WHERE document_id = ?", docId)
        if (lines.isEmpty()) fail(400, "Документът няма редове")
        for (l in lines) if (db.get("SELECT type FROM products WHERE id = ?", l.str("product_id"))?.str("type") != "goods")
            fail(400, "В склада се водят само стоки, не рецепти и менюта")
        for (l in lines) {
            val pid = l.str("product_id")
            val cur = db.get("SELECT qty FROM stock WHERE product_id = ?", pid)?.d("qty") ?: 0.0
            when (doc.str("type")) {
                "delivery" -> {
                    val pc = db.get("SELECT cost FROM products WHERE id = ?", pid)!!.d("cost")
                    val base = maxOf(cur, 0.0)
                    val cost = if (base + l.d("qty") > 0) (base * pc + l.d("qty") * l.d("price")) / (base + l.d("qty")) else l.d("price")
                    db.run("UPDATE products SET cost = ?, updated_at = ? WHERE id = ?", round4(cost), c.now, pid)
                    addMove(c.now, pid, l.d("qty"), "delivery", "document", docId)
                }
                "writeoff" -> addMove(c.now, pid, -l.d("qty"), "writeoff", "document", docId)
                else -> addMove(c.now, pid, round4(l.d("qty") - cur), "revision", "document", docId)
            }
        }
        db.run("UPDATE documents SET status = 'posted', posted_at = ? WHERE id = ?", c.now, docId)
        return docId
    }

    private fun deleteDoc(c: Ctx): Any? {
        need(c, "manager", "stock")
        if (db.get("SELECT status FROM documents WHERE id = ?", c.params[0])?.str("status") == "posted") fail(409, "Заприходен документ не може да се изтрие")
        db.run("DELETE FROM documents WHERE id = ?", c.params[0])
        return null
    }

    // ---------- поръчки ----------
    /** Връща (id, done). */
    private fun upsertOrder(c: Ctx): Pair<String, Boolean> {
        val uid = c.body.sv("uid") ?: fail(400, "Липсва идентификатор на поръчката")
        val kind = c.body.sv("kind") ?: "here"
        if (kind !in listOf("here", "takeaway", "delivery")) fail(400, "Невалиден вид поръчка")
        val o = db.get("SELECT * FROM orders WHERE id = ?", uid)
        if (o != null && o.str("status") != "open") return uid to true
        val tIn = c.body.sv("table_id")
        val tableId = if (tIn != null && db.get("SELECT id FROM tables WHERE id = ?", tIn) != null) tIn else null
        val note = c.body.sv("note")
        if (o == null) {
            val number = c.body.sv("number") ?: (db.get("SELECT COUNT(*) n FROM orders")!!.i("n") + 1).toString()
            db.run("INSERT INTO orders(id, number, status, kind, table_id, user_id, note, opened_at) VALUES (?,?,?,?,?,?,?,?)",
                uid, number, "open", kind, tableId, c.uid, note, c.body.sv("opened_at") ?: c.now)
        } else {
            db.run("UPDATE orders SET kind = ?, table_id = ?, note = ? WHERE id = ?", kind, tableId, note, uid)
        }
        db.run("DELETE FROM order_lines WHERE order_id = ?", uid)
        var total = 0.0
        val lines = c.body.optJSONArray("lines") ?: JSONArray()
        for (i in 0 until lines.length()) {
            val l = lines.optJSONObject(i) ?: continue
            val p = db.get("SELECT id, name, price, vat_group FROM products WHERE id = ?", l.sv("product_id"))
            if (p == null) { if (c.replay) continue; fail(400, "Поръчката съдържа несъществуващ артикул") }
            val qty = jsNum(l.v("qty"))
            if (!(qty > 0)) continue
            val price = if (l.v("price") != null) jsNum(l.v("price")) else p.d("price")
            db.run("INSERT INTO order_lines(order_id, product_id, name, qty, price, vat_group) VALUES (?,?,?,?,?,?)",
                uid, p.str("id"), l.sv("name")?.takeIf { it.isNotEmpty() } ?: p.str("name"), qty, price, l.sv("vat_group")?.takeIf { it.isNotEmpty() } ?: p.str("vat_group"))
            total += qty * price
        }
        db.run("UPDATE orders SET total = ? WHERE id = ?", money(total), uid)
        return uid to false
    }

    private fun saveOrder(c: Ctx): Any? = upsertOrder(c).first

    private fun payOrder(c: Ctx): Any? {
        val payment = c.body.sv("payment")
        if (payment !in listOf("cash", "card")) fail(400, "Изберете начин на плащане")
        val (id, done) = upsertOrder(c)
        if (done) return id
        if (db.get("SELECT COUNT(*) n FROM order_lines WHERE order_id = ?", id)!!.i("n") == 0L) fail(400, "Поръчката е празна")
        val closed = c.body.v("closed_at")?.let { v -> parseJsDate(v)?.let { sqlNow(it) } } ?: c.now
        db.run("UPDATE orders SET status = 'paid', payment = ?, tendered = ?, closed_at = ? WHERE id = ?", payment, c.body.v("tendered"), closed, id)
        postSale(c.now, id)
        return id
    }

    private fun voidOrder(c: Ctx): Any? {
        val o = db.get("SELECT * FROM orders WHERE id = ?", c.params[0]) ?: fail(404, "Няма такава поръчка")
        if (o.str("status") == "paid") need(c, "manager")
        if (o.str("status") == "void") return null
        if (o.str("status") == "paid") reverseSale(c.now, o.str("id"))
        db.run("UPDATE orders SET status = 'void', closed_at = COALESCE(closed_at, ?) WHERE id = ?", c.now, o.str("id"))
        return null
    }

    private fun parseJsDate(v: Any): Long? = when (v) {
        is Number -> v.toLong()
        is String -> runCatching { java.time.Instant.parse(v).toEpochMilli() }.getOrNull()
            ?: runCatching { java.time.OffsetDateTime.parse(v).toInstant().toEpochMilli() }.getOrNull()
        else -> null
    }

    // ================= ЧЕТЕНЕ (за екраните) =================

    fun settings(): Map<String, String> = db.all("SELECT key, value FROM settings").associate { it.str("key") to it.str("value") }
    fun users(all: Boolean = false): List<Row> =
        if (all) db.all("SELECT id, name, role, active, created_at FROM users ORDER BY active DESC, name")
        else db.all("SELECT id, name, role FROM users WHERE active = 1 ORDER BY role = 'admin', name")
    fun categories(): List<Row> = db.all("SELECT * FROM categories WHERE active = 1 ORDER BY sort, name")
    fun products(where: String = "p.active = 1", vararg args: Any?): List<Row> =
        db.all("SELECT p.*, COALESCE(s.qty, 0) AS stock FROM products p LEFT JOIN stock s ON s.product_id = p.id WHERE $where ORDER BY p.sort, p.name", *args)
    fun product(id: String): Row? = products("p.id = ?", id).firstOrNull()
    fun components(id: String): List<Row> =
        db.all("SELECT c.component_id, c.qty, p.name, p.unit FROM product_components c JOIN products p ON p.id = c.component_id WHERE c.product_id = ?", id)
    fun byBarcode(code: String): Row? = products("p.active = 1 AND (p.barcode = ? OR p.code = ?)", code, code).firstOrNull()
    fun moves(id: String): List<Row> = db.all("SELECT * FROM stock_moves WHERE product_id = ? ORDER BY id DESC LIMIT 200", id)

    fun documents(): List<Row> = db.all("""SELECT d.*, u.name AS user_name,
        (SELECT COALESCE(SUM(qty * price), 0) FROM document_lines WHERE document_id = d.id) AS total,
        (SELECT COUNT(*) FROM document_lines WHERE document_id = d.id) AS line_count
        FROM documents d LEFT JOIN users u ON u.id = d.user_id ORDER BY d.created_at DESC LIMIT 300""")
    fun documentLines(id: String): List<Row> = db.all("""SELECT l.*, p.name, p.unit FROM document_lines l JOIN products p ON p.id = l.product_id
        WHERE l.document_id = ? ORDER BY l.id""", id)

    fun ordersOfDay(date: String): List<Row> = db.all("""SELECT o.*, u.name AS user_name FROM orders o LEFT JOIN users u ON u.id = o.user_id
        WHERE o.status != 'open' AND date(o.closed_at, 'localtime') = ? ORDER BY o.closed_at DESC LIMIT 500""", date)
    fun orderLines(id: String): List<Row> = db.all("SELECT product_id, name, qty, price, vat_group FROM order_lines WHERE order_id = ? ORDER BY id", id)

    data class Report(
        val count: Long, val total: Double, val cash: Double, val card: Double, val cost: Double,
        val byHour: List<Row>, val byDay: List<Row>, val byKind: List<Row>, val top: List<Row>, val byUser: List<Row>, val vat: List<Row>,
        val lowStock: Long, val voids: Long, val openOrders: Long, val openTotal: Double,
    ) {
        val vatTotal get() = vat.sumOf { it.d("vat") }
        val profit get() = total - vatTotal - cost
    }

    /** Отчет за период [from, to] включително, по местно време. */
    fun report(from: String, to: String): Report {
        val w = "o.status = 'paid' AND date(o.closed_at, 'localtime') BETWEEN ? AND ?"
        val sum = db.get("""SELECT COUNT(*) AS count, COALESCE(SUM(total), 0) AS total,
            COALESCE(SUM(CASE WHEN payment = 'cash' THEN total END), 0) AS cash,
            COALESCE(SUM(CASE WHEN payment = 'card' THEN total END), 0) AS card FROM orders o WHERE $w""", from, to)!!
        val byHour = db.all("SELECT CAST(strftime('%H', o.closed_at, 'localtime') AS INTEGER) AS hour, SUM(total) AS total, COUNT(*) AS count FROM orders o WHERE $w GROUP BY hour ORDER BY hour", from, to)
        val byDay = db.all("SELECT date(o.closed_at, 'localtime') AS day, SUM(total) AS total, COUNT(*) AS count FROM orders o WHERE $w GROUP BY day ORDER BY day", from, to)
        val top = db.all("SELECT l.product_id, l.name, SUM(l.qty) AS qty, SUM(l.qty * l.price) AS total FROM order_lines l JOIN orders o ON o.id = l.order_id WHERE $w GROUP BY l.product_id ORDER BY total DESC LIMIT 10", from, to)
        val byKind = db.all("SELECT o.kind, COUNT(*) AS count, SUM(o.total) AS total, COALESCE(SUM(CASE WHEN payment = 'cash' THEN total END), 0) AS cash, COALESCE(SUM(CASE WHEN payment = 'card' THEN total END), 0) AS card FROM orders o WHERE $w GROUP BY o.kind", from, to)
        val byUser = db.all("SELECT u.name, COUNT(*) AS count, SUM(o.total) AS total FROM orders o JOIN users u ON u.id = o.user_id WHERE $w GROUP BY u.id ORDER BY total DESC", from, to)
        val vat = db.all("SELECT l.vat_group, SUM(l.qty * l.price) AS total FROM order_lines l JOIN orders o ON o.id = l.order_id WHERE $w GROUP BY l.vat_group ORDER BY l.vat_group", from, to)
            .map { r -> val p = VAT[r.str("vat_group")] ?: 0.0; r + ("vat" to money(r.d("total") * p / (100 + p))) }
        val cost = db.all("SELECT l.product_id, SUM(l.qty) AS qty FROM order_lines l JOIN orders o ON o.id = l.order_id WHERE $w GROUP BY l.product_id", from, to)
            .sumOf { it.d("qty") * costOf(it.str("product_id")) }
        val low = db.get("""SELECT COUNT(*) c FROM products p LEFT JOIN stock s ON s.product_id = p.id
            WHERE p.active = 1 AND p.type = 'goods' AND p.min_stock > 0 AND COALESCE(s.qty, 0) < p.min_stock""")!!.i("c")
        val voids = db.get("SELECT COUNT(*) c FROM orders o WHERE o.status = 'void' AND date(o.closed_at, 'localtime') BETWEEN ? AND ?", from, to)!!.i("c")
        val open = db.get("SELECT COUNT(*) c, COALESCE(SUM(total), 0) t FROM orders WHERE status = 'open'")!!
        return Report(sum.i("count"), sum.d("total"), sum.d("cash"), sum.d("card"), money(cost), byHour, byDay, byKind, top, byUser, vat, low, voids, open.i("c"), open.d("t"))
    }

    /** Поръчки с редовете им (като /orders в уеб версията). */
    fun orders(where: String, vararg args: Any?): List<Row> =
        db.all("""SELECT o.*, t.name AS table_name, u.name AS user_name FROM orders o
            LEFT JOIN tables t ON t.id = o.table_id LEFT JOIN users u ON u.id = o.user_id
            WHERE $where ORDER BY o.opened_at DESC LIMIT 500""", *args)
    fun openOrders() = orders("o.status = 'open'")
    fun ordersInRange(from: String, to: String) = db.all("""SELECT o.*, t.name AS table_name, u.name AS user_name FROM orders o
            LEFT JOIN tables t ON t.id = o.table_id LEFT JOIN users u ON u.id = o.user_id
            WHERE o.status != 'open' AND date(o.closed_at, 'localtime') BETWEEN ? AND ? ORDER BY o.closed_at DESC LIMIT 1000""", from, to)
    fun tables(): List<Row> = db.all("SELECT * FROM tables WHERE active = 1 ORDER BY sort, name")
}
