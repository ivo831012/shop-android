package bg.ivo.shop.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

typealias Row = Map<String, Any?>

/** Грешка с код като в уеб версията (400, 403, 404, 409…). */
class ShopError(val code: Int, message: String) : Exception(message)

fun fail(code: Int, msg: String): Nothing = throw ShopError(code, msg)

fun Row.s(k: String): String? = this[k]?.let { if (it is Double && it == Math.floor(it)) it.toLong().toString() else it.toString() }
fun Row.str(k: String): String = s(k) ?: ""
fun Row.d(k: String): Double = when (val v = this[k]) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull() ?: 0.0; else -> 0.0 }
fun Row.i(k: String): Long = when (val v = this[k]) { is Number -> v.toLong(); is String -> v.toLongOrNull() ?: 0L; else -> 0L }

/** Тънка обвивка над SQLite в паметта — същата схема като в уеб версията. */
class Db {
    val raw: SQLiteDatabase = SQLiteDatabase.create(null)

    init {
        raw.setForeignKeyConstraintsEnabled(true)
        for (stmt in SCHEMA.split(";").map { it.trim() }.filter { it.isNotEmpty() }) raw.execSQL(stmt)
        for ((k, v) in DEFAULT_SETTINGS) run("INSERT OR IGNORE INTO settings(key, value) VALUES (?, ?)", k, v)
    }

    private fun bind(args: Array<out Any?>): Array<Any?> = args.map {
        when (it) {
            is Boolean -> if (it) 1L else 0L
            is Int -> it.toLong()
            is Float -> it.toDouble()
            else -> it
        }
    }.toTypedArray()

    fun run(sql: String, vararg args: Any?): Int {
        val st = raw.compileStatement(sql)
        try {
            bind(args).forEachIndexed { i, v ->
                when (v) {
                    null -> st.bindNull(i + 1)
                    is Long -> st.bindLong(i + 1, v)
                    is Double -> st.bindDouble(i + 1, v)
                    is ByteArray -> st.bindBlob(i + 1, v)
                    else -> st.bindString(i + 1, v.toString())
                }
            }
            val u = sql.trimStart().uppercase()
            return if (u.startsWith("UPDATE") || u.startsWith("DELETE")) st.executeUpdateDelete() else { st.executeInsert(); 1 }
        } finally { st.close() }
    }

    fun all(sql: String, vararg args: Any?): List<Row> {
        // rawQuery приема само текстови параметри, затова числата ги подаваме през bindAllArgsAsStrings-съвместим вид
        val c = raw.rawQueryWithFactory({ _, driver, table, query ->
            bind(args).forEachIndexed { i, v ->
                when (v) {
                    null -> query.bindNull(i + 1)
                    is Long -> query.bindLong(i + 1, v)
                    is Double -> query.bindDouble(i + 1, v)
                    else -> query.bindString(i + 1, v.toString())
                }
            }
            android.database.sqlite.SQLiteCursor(driver, table, query)
        }, sql, null, null)
        return c.use { readAll(it) }
    }

    fun get(sql: String, vararg args: Any?): Row? = all(sql, *args).firstOrNull()

    private fun readAll(c: Cursor): List<Row> {
        val out = ArrayList<Row>(c.count)
        val names = c.columnNames
        while (c.moveToNext()) {
            val m = LinkedHashMap<String, Any?>(names.size)
            for (i in names.indices) {
                m[names[i]] = when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> null
                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                    Cursor.FIELD_TYPE_BLOB -> c.getBlob(i)
                    else -> c.getString(i)
                }
            }
            out.add(m)
        }
        return out
    }

    fun <T> tx(fn: () -> T): T {
        raw.beginTransaction()
        try {
            val r = fn()
            raw.setTransactionSuccessful()
            return r
        } finally { raw.endTransaction() }
    }

    fun close() = raw.close()

    companion object {
        val DEFAULT_SETTINGS = linkedMapOf(
            "company_name" to "Моят обект", "company_eik" to "", "company_address" to "", "mode" to "both",
            "currency" to "EUR", "receipt_footer" to "Благодарим ви!", "fiscal_driver" to "none", "card_terminal" to "none",
        )

        // Същата схема като core/schema.js
        const val SCHEMA = """
CREATE TABLE IF NOT EXISTS settings (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY, name TEXT NOT NULL,
  role TEXT NOT NULL CHECK (role IN ('admin','manager','cashier','stock')),
  pin_hash TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1, created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS categories (
  id TEXT PRIMARY KEY, name TEXT NOT NULL, color TEXT NOT NULL DEFAULT 'stone',
  icon TEXT NOT NULL DEFAULT 'box', sort INTEGER NOT NULL DEFAULT 0, active INTEGER NOT NULL DEFAULT 1
);
CREATE TABLE IF NOT EXISTS products (
  id TEXT PRIMARY KEY, name TEXT NOT NULL,
  category_id TEXT REFERENCES categories(id) ON DELETE SET NULL,
  type TEXT NOT NULL DEFAULT 'goods' CHECK (type IN ('goods','recipe','combo','service')),
  unit TEXT NOT NULL DEFAULT 'бр.', barcode TEXT, code TEXT,
  price REAL NOT NULL DEFAULT 0, vat_group TEXT NOT NULL DEFAULT 'Б', cost REAL NOT NULL DEFAULT 0,
  min_stock REAL NOT NULL DEFAULT 0, sellable INTEGER NOT NULL DEFAULT 1, on_pos INTEGER NOT NULL DEFAULT 1,
  image TEXT, sort INTEGER NOT NULL DEFAULT 0, active INTEGER NOT NULL DEFAULT 1, updated_at TEXT NOT NULL DEFAULT ''
);
CREATE INDEX IF NOT EXISTS products_barcode ON products(barcode);
CREATE TABLE IF NOT EXISTS product_components (
  product_id TEXT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  component_id TEXT NOT NULL REFERENCES products(id),
  qty REAL NOT NULL, PRIMARY KEY (product_id, component_id)
);
CREATE TABLE IF NOT EXISTS stock (product_id TEXT PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE, qty REAL NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS stock_moves (
  id INTEGER PRIMARY KEY, product_id TEXT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  qty REAL NOT NULL, reason TEXT NOT NULL, ref_type TEXT, ref_id TEXT, created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS documents (
  id TEXT PRIMARY KEY, type TEXT NOT NULL CHECK (type IN ('delivery','writeoff','revision')),
  number TEXT NOT NULL, partner TEXT, invoice_no TEXT, date TEXT NOT NULL, note TEXT,
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','posted')),
  user_id TEXT REFERENCES users(id), created_at TEXT NOT NULL, posted_at TEXT
);
CREATE TABLE IF NOT EXISTS document_lines (
  id INTEGER PRIMARY KEY, document_id TEXT NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
  product_id TEXT NOT NULL REFERENCES products(id), qty REAL NOT NULL, price REAL NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS tables (
  id TEXT PRIMARY KEY, name TEXT NOT NULL, zone TEXT NOT NULL DEFAULT 'Зала',
  sort INTEGER NOT NULL DEFAULT 0, active INTEGER NOT NULL DEFAULT 1
);
CREATE TABLE IF NOT EXISTS orders (
  id TEXT PRIMARY KEY, number TEXT NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('open','paid','void')),
  kind TEXT NOT NULL DEFAULT 'here' CHECK (kind IN ('here','takeaway','delivery')),
  table_id TEXT REFERENCES tables(id), user_id TEXT REFERENCES users(id),
  payment TEXT CHECK (payment IN ('cash','card')), total REAL NOT NULL DEFAULT 0, tendered REAL,
  note TEXT, fiscal_ref TEXT, opened_at TEXT NOT NULL, closed_at TEXT
);
CREATE INDEX IF NOT EXISTS orders_status ON orders(status);
CREATE INDEX IF NOT EXISTS orders_closed ON orders(closed_at);
CREATE TABLE IF NOT EXISTS order_lines (
  id INTEGER PRIMARY KEY, order_id TEXT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  product_id TEXT NOT NULL REFERENCES products(id), name TEXT NOT NULL,
  qty REAL NOT NULL, price REAL NOT NULL, vat_group TEXT NOT NULL
)
"""
    }
}
