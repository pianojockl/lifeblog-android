package org.pianojockl.lifeblog.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiException(val statusCode: Int, message: String) : Exception(message)

data class ArchiveStats(
    val entriesTotal: Int,
    val recordsTotal: Int,
    val mergedDuplicates: Int,
    val attachmentsTotal: Int,
    val contactsTotal: Int,
    val threadsTotal: Int,
)

class LifeblogApi(private val baseUrl: String, private val token: String,
                  private val cache: CacheStore? = null) {

    private val base: String = baseUrl.trimEnd('/')

    fun mediaUrl(path: String): String = if (path.startsWith("http")) path else base + path

    private fun getCached(path: String, params: Map<String, String?> = emptyMap(), auth: Boolean = true): String {
        val key = base.hashCode().toString() + "_" + path + "_" + params.entries
            .filter { it.value != null && it.value!!.isNotBlank() }
            .joinToString("&") { "${it.key}=${it.value}" }
        return try {
            val text = get(path, params, auth)
            cache?.write(key, text)
            text
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            val cached = cache?.read(key)
            if (cached != null) cached else throw e
        }
    }

    private fun get(path: String, params: Map<String, String?> = emptyMap(), auth: Boolean = true): String {
        val query = params.entries
            .filter { it.value != null && it.value!!.isNotBlank() }
            .joinToString("&") { (k, v) ->
                URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v ?: "", "UTF-8")
            }
        val url = URL(base + path + if (query.isNotEmpty()) "?$query" else "")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 10_000
        conn.readTimeout = 25_000
        conn.setRequestProperty("Accept", "application/json")
        if (auth && token.isNotBlank()) {
            conn.setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val message = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message")
                }.getOrNull() ?: if (code == 401) "Nicht autorisiert (Token prüfen)" else "HTTP $code"
                throw ApiException(code, message)
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    fun testConnection(): ArchiveStats {
        val json = get("/api/v1/stats")
        val o = JSONObject(json)
        return ArchiveStats(
            entriesTotal = o.optInt("entries_total"),
            recordsTotal = o.optInt("records_total"),
            mergedDuplicates = o.optInt("merged_duplicates"),
            attachmentsTotal = o.optInt("attachments_total"),
            contactsTotal = o.optInt("contacts_total"),
            threadsTotal = o.optInt("threads_total"),
        )
    }

    fun timeline(
        channel: String? = null,
        query: String? = null,
        contactId: Int? = null,
        cursor: String? = null,
        limit: Int = 50,
    ): TimelinePage {
        val path = if (!query.isNullOrBlank()) "/api/v1/search" else "/api/v1/timeline"
        val json = getCached(
            path,
            buildMap {
                put("limit", limit.toString())
                if (!channel.isNullOrBlank()) put("channel", channel)
                if (!query.isNullOrBlank()) put("q", query)
                if (contactId != null) put("contact_id", contactId.toString())
                if (!cursor.isNullOrBlank()) put("cursor", cursor)
            },
        )
        return ApiParser.timelinePage(json)
    }

    fun entryDetail(id: Int): EntryDetail = ApiParser.entryDetail(getCached("/api/v1/entries/$id"))

    fun contacts(query: String? = null, cursor: Int? = null, limit: Int = 100): Pair<List<ContactSummary>, Int?> {
        val json = getCached(
            "/api/v1/contacts",
            buildMap {
                put("limit", limit.toString())
                if (!query.isNullOrBlank()) put("q", query)
                if (cursor != null) put("cursor", cursor.toString())
            },
        )
        val o = JSONObject(json)
        val items = o.optArray("items").objects().map { ApiParser.contactSummary(it) }
        val next = if (o.optBoolean("has_more", false)) o.optInt("next_cursor").takeIf { o.has("next_cursor") && !o.isNull("next_cursor") } else null
        return items to next
    }

    fun contactDetail(id: Int): ContactDetail = ApiParser.contactDetail(getCached("/api/v1/contacts/$id"))
}
