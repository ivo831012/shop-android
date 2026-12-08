package bg.ivo.shop.data

import org.json.JSONArray
import org.json.JSONObject

/** Примерни данни за кафе — същите като core/seed.js, плюс администратор с ПИН 0000. */
object Seed {
    fun demo(e: Engine) {
        fun call(m: String, p: String, b: JSONObject = JSONObject()) = e.mutate(m, p, b, null)
        fun o(vararg kv: Pair<String, Any?>) = JSONObject().apply { kv.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }

        call("POST", "/users", o("name" to "Администратор", "role" to "admin", "pin" to "0000"))
        call("PUT", "/settings", o("company_name" to "Кафе „Ъгъла“"))
        for ((n, r, pin) in listOf(Triple("Мария Петрова", "cashier", "1111"), Triple("Георги Иванов", "manager", "2222"), Triple("Деси Колева", "stock", "3333")))
            call("POST", "/users", o("name" to n, "role" to r, "pin" to pin))

        val c = HashMap<String, String>()
        for ((n, color, icon, sort) in listOf(
            listOf("Кафе", "latte", "cup", 1), listOf("Напитки", "sage", "glass", 2), listOf("Закуски", "wheat", "bread", 3), listOf("Десерти", "rose", "cake", 4),
            listOf("Менюта", "slate", "set", 5), listOf("Магазин", "stone", "box", 6), listOf("Суровини", "stone", "box", 9),
        )) c[n as String] = call("POST", "/categories", o("name" to n, "color" to color, "icon" to icon, "sort" to sort)) as String

        val p = HashMap<String, String>()
        fun add(key: String, name: String, cat: String, type: String, unit: String, barcode: String?, price: Double, min: Int = 0, sellable: Int = 1, sort: Int = 0) {
            p[key] = call("POST", "/products", o("name" to name, "category_id" to c[cat], "type" to type, "unit" to unit, "barcode" to barcode, "price" to price,
                "vat_group" to "Б", "min_stock" to min, "sellable" to sellable, "on_pos" to sellable, "sort" to sort)) as String
        }
        for ((k, n, u, min) in listOf(
            listOf("beans", "Кафе на зърна Арабика", "кг", 3), listOf("milk", "Прясно мляко 3,5%", "л", 20), listOf("cup", "Чаша 12 oz с капак", "бр.", 200),
            listOf("sugar", "Захар на пакетче 5 г", "бр.", 300), listOf("tea", "Чай пакетче", "бр.", 30), listOf("honey", "Мед", "кг", 1),
            listOf("orange", "Портокали", "кг", 10), listOf("lemon", "Лимони", "кг", 3), listOf("bread", "Хляб за тост", "бр.", 4),
            listOf("avocado", "Авокадо", "бр.", 6), listOf("turkey", "Пуешко филе", "кг", 1),
        )) add(k as String, n as String, "Суровини", "goods", u as String, null, 0.0, min as Int, 0)

        val items = listOf(
            listOf("espresso", "Еспресо", "Кафе", "recipe", "3800501000011", 1.6, 0), listOf("cappuccino", "Капучино", "Кафе", "recipe", "3800501000028", 2.4, 0),
            listOf("latte", "Лате", "Кафе", "recipe", "3800501000035", 2.6, 0), listOf("flatwhite", "Флат уайт", "Кафе", "recipe", "3800501000042", 2.8, 0),
            listOf("teacup", "Чай с мед", "Кафе", "recipe", "3800501000059", 1.8, 0),
            listOf("fresh", "Фреш портокал", "Напитки", "recipe", "3800501000066", 3.2, 0), listOf("lemonade", "Домашна лимонада", "Напитки", "recipe", "3800501000073", 2.9, 0),
            listOf("water", "Минерална вода 0,5 л", "Напитки", "goods", "3800048200118", 1.2, 24), listOf("cola", "Кока-Кола 0,33 л", "Напитки", "goods", "5449000000996", 1.8, 24),
            listOf("icetea", "Студен чай 0,5 л", "Напитки", "goods", "5449000234636", 2.1, 12),
            listOf("croissant", "Кроасан с масло", "Закуски", "goods", "3800501000103", 1.9, 20), listOf("sandwich", "Сандвич с пуешко", "Закуски", "recipe", "3800501000110", 4.5, 0),
            listOf("banitsa", "Баничка със сирене", "Закуски", "goods", "3800501000127", 1.7, 10), listOf("avotoast", "Авокадо тост", "Закуски", "recipe", "3800501000134", 5.4, 0),
            listOf("cheesecake", "Чийзкейк", "Десерти", "goods", "3800501000141", 3.8, 6), listOf("muffin", "Шоколадов мъфин", "Десерти", "goods", "3800501000158", 2.2, 8),
            listOf("cookie", "Бисквитка с шоколад", "Десерти", "goods", "3800501000165", 1.1, 20),
            listOf("beans250", "Кафе на зърна 250 г", "Магазин", "goods", "3800501000202", 8.9, 5), listOf("mug", "Термочаша 350 мл", "Магазин", "goods", "3800501000219", 14.9, 3),
            listOf("combo1", "Закуска комбо", "Менюта", "combo", "3800501000172", 6.9, 0), listOf("combo2", "Обедно меню", "Менюта", "combo", "3800501000189", 8.9, 0),
        )
        var sort = 0
        for (it in items) add(it[0] as String, it[1] as String, it[2] as String, it[3] as String, "бр.", it[4] as String, it[5] as Double, it[6] as Int, 1, ++sort)

        val rec = mapOf(
            "espresso" to listOf("beans" to 0.009, "cup" to 1.0, "sugar" to 1.0), "cappuccino" to listOf("beans" to 0.018, "milk" to 0.15, "cup" to 1.0, "sugar" to 1.0),
            "latte" to listOf("beans" to 0.018, "milk" to 0.22, "cup" to 1.0, "sugar" to 1.0), "flatwhite" to listOf("beans" to 0.027, "milk" to 0.13, "cup" to 1.0),
            "teacup" to listOf("tea" to 1.0, "honey" to 0.015, "cup" to 1.0), "fresh" to listOf("orange" to 0.45, "cup" to 1.0),
            "lemonade" to listOf("lemon" to 0.08, "sugar" to 3.0, "cup" to 1.0), "sandwich" to listOf("bread" to 0.25, "turkey" to 0.06),
            "avotoast" to listOf("bread" to 0.15, "avocado" to 1.0),
            "combo1" to listOf("croissant" to 1.0, "cappuccino" to 1.0, "fresh" to 1.0), "combo2" to listOf("sandwich" to 1.0, "lemonade" to 1.0, "cookie" to 1.0),
        )
        for ((k, comps) in rec) call("PUT", "/products/${p[k]}", o("components" to JSONArray(comps.map { (ck, q) -> o("id" to p[ck], "qty" to q) })))

        for (i in 1..8) call("POST", "/tables", o("name" to "Маса $i", "zone" to "Зала"))
        for (i in 1..4) call("POST", "/tables", o("name" to "Тераса $i", "zone" to "Тераса"))

        val lines = listOf(
            Triple("beans", 6.0, 18.5), Triple("milk", 24.0, 1.15), Triple("cup", 500.0, 0.06), Triple("sugar", 1000.0, 0.012), Triple("tea", 100.0, 0.09),
            Triple("honey", 2.0, 9.8), Triple("orange", 20.0, 1.6), Triple("lemon", 4.0, 2.9), Triple("bread", 10.0, 1.4), Triple("avocado", 12.0, 0.95),
            Triple("turkey", 2.0, 14.5), Triple("water", 48.0, 0.42), Triple("cola", 48.0, 0.78), Triple("icetea", 24.0, 0.95), Triple("croissant", 60.0, 0.55),
            Triple("banitsa", 30.0, 0.65), Triple("cheesecake", 12.0, 1.6), Triple("muffin", 24.0, 0.8), Triple("cookie", 40.0, 0.35),
            Triple("beans250", 15.0, 4.2), Triple("mug", 6.0, 7.5),
        ).map { (k, q, pr) -> o("product_id" to p[k], "qty" to q, "price" to pr) }
        val doc = call("POST", "/documents", o("type" to "delivery", "partner" to "Кафе Импорт ООД", "invoice_no" to "0000038817", "lines" to JSONArray(lines))) as String
        call("POST", "/documents/$doc/post")
    }
}
