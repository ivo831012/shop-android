package bg.ivo.shop.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class SyncError(message: String, val status: Int) : Exception(message)

/** Синхронизация с частното хранилище в GitHub — превод на core/github.js. */
class GitHub(private val owner: String, private val repo: String, private val token: String) {
    private val base = "https://api.github.com/repos/$owner/$repo"

    private class Res(val status: Int, val data: Any?, val error: String?, val etag: String?)

    private fun req(path: String, method: String = "GET", body: JSONObject? = null, etag: String? = null): Res {
        val c: HttpURLConnection
        try {
            c = URL(base + path).openConnection() as HttpURLConnection
            c.requestMethod = method
            c.connectTimeout = 15000; c.readTimeout = 30000
            c.useCaches = false
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            c.setRequestProperty("User-Agent", "Shop-Android")
            if (etag != null) c.setRequestProperty("If-None-Match", etag)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            if (code == 304) return Res(304, null, null, null)
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val data: Any? = text.trim().let { if (it.startsWith("{")) JSONObject(it) else if (it.startsWith("[")) JSONArray(it) else null }
            val tag = c.getHeaderField("ETag")
            c.disconnect()
            return if (code in 200..299) Res(code, data, null, tag)
            else Res(code, data, (data as? JSONObject)?.optString("message") ?: text, null)
        } catch (e: IOException) {
            throw SyncError("Няма интернет", 0)
        }
    }

    private fun explain(status: Int, text: String) = when {
        status == 401 -> "Ключът за достъп е невалиден или е изтекъл"
        status == 403 && text.contains("rate limit", true) -> "GitHub временно ограничи заявките. Ще опитаме пак след малко"
        status == 403 -> "Ключът няма право да пише в хранилището. Провери в GitHub: Contents → Read and write (GitHub: $text)"
        status == 404 -> "Хранилището не е намерено или ключът няма достъп до него"
        else -> "GitHub отговори с грешка $status"
    }

    private fun must(r: Res): Res { if (r.error != null) throw SyncError(explain(r.status, r.error), r.status); return r }

    class Info(val isPrivate: Boolean, val branch: String, val canPush: Boolean)

    fun info(): Info {
        val d = must(req("")).data as JSONObject
        return Info(d.optBoolean("private"), d.optString("default_branch", "main").ifEmpty { "main" }, d.optJSONObject("permissions")?.optBoolean("push") == true)
    }

    /** null = празно хранилище; "" = нищо не е променено. */
    fun head(branch: String, etag: String?): Pair<String?, String?> {
        val r = req("/git/ref/heads/$branch", etag = etag)
        if (r.status == 304) return "" to etag
        if (r.status == 409 || r.status == 404) return null to null
        must(r)
        return (r.data as JSONObject).getJSONObject("object").getString("sha") to r.etag
    }

    fun tree(sha: String): List<Pair<String, String>> {
        val t = (must(req("/git/trees/$sha?recursive=1")).data as JSONObject).getJSONArray("tree")
        return (0 until t.length()).map { t.getJSONObject(it) }.filter { it.optString("type") == "blob" }.map { it.getString("path") to it.getString("sha") }
    }

    fun blob(sha: String): String {
        val d = must(req("/git/blobs/$sha")).data as JSONObject
        return String(Base64.decode(d.getString("content").replace(Regex("\\s"), ""), Base64.DEFAULT), Charsets.UTF_8)
    }

    fun put(path: String, content: String, shaIn: String?, branch: String, message: String): String {
        var sha = shaIn
        repeat(4) { attempt ->
            val body = JSONObject().put("message", message).put("branch", branch)
                .put("content", Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            if (sha != null) body.put("sha", sha)
            val r = req("/contents/$path", "PUT", body)
            if (r.error == null) return (r.data as JSONObject).getJSONObject("content").getString("sha")
            if (r.status == 409 || r.status == 422) {
                sha = (req("/contents/$path?ref=$branch").data as? JSONObject)?.optString("sha")?.takeIf { it.isNotEmpty() }
                Thread.sleep(400L * (attempt + 1))
            } else must(r)
        }
        throw SyncError("GitHub не прие записа. Ще опитаме пак", 409)
    }
}

/** Състояние между синхронизациите: etag, sha на всеки файл, колко операции са качени. */
class SyncState(private val file: File) {
    var etag: String? = null
    val shas = HashMap<String, String>()
    val pushed = HashMap<String, Int>()

    init {
        runCatching {
            val o = JSONObject(file.readText())
            etag = o.optString("etag").ifEmpty { null }
            o.optJSONObject("shas")?.let { s -> s.keys().forEach { shas[it] = s.getString(it) } }
            o.optJSONObject("pushed")?.let { s -> s.keys().forEach { pushed[it] = s.getInt(it) } }
        }
    }

    fun save() {
        file.writeText(JSONObject().put("etag", etag ?: "").put("shas", JSONObject(shas as Map<*, *>)).put("pushed", JSONObject(pushed as Map<*, *>)).toString())
    }
}

fun syncOnce(gh: GitHub, engine: Engine, branch: String, state: SyncState, deviceName: String): Pair<Int, Int> {
    var pulled = 0; var pushed = 0
    val (sha, etag) = gh.head(branch, state.etag)
    if (sha != null && sha.isNotEmpty()) {
        for ((path, fsha) in gh.tree(sha)) {
            if (!path.startsWith("ops/") || !path.endsWith(".json")) continue
            if (state.shas[path] == fsha) continue
            if (!path.startsWith("ops/${engine.deviceId}/")) {
                pulled += engine.merge(Engine.toList(JSONArray(gh.blob(fsha))))
            }
            state.shas[path] = fsha
        }
        state.etag = etag
    }
    for ((path, ops) in engine.ownFiles()) {
        if ((state.pushed[path] ?: 0) >= ops.size) continue
        state.shas[path] = gh.put(path, JSONArray(ops).toString(), state.shas[path], branch, "${deviceName.ifBlank { engine.code }}: ${ops.size} операции")
        pushed += ops.size - (state.pushed[path] ?: 0)
        state.pushed[path] = ops.size
        state.etag = null
    }
    state.save()
    return pulled to pushed
}
