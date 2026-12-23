package org.pianojockl.lifeblog.data

import org.json.JSONObject
import java.io.ByteArrayOutputStream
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
    val entriesWithoutTime: Int = 0,
    val sourcesTotal: Int = 0,
    val collectionsTotal: Int = 0,
    val feedbackTotal: Int = 0,
)

class LifeblogApi(private val baseUrl: String, private val token: String,
                  private val cache: CacheStore? = null) {

    private val base: String = baseUrl.trimEnd('/')

    fun mediaUrl(path: String): String = if (path.startsWith("http")) path else base + path

    private fun buildUrl(path: String, params: Map<String, String?>): URL {
        val query = params.entries
            .filter { it.value != null && it.value!!.isNotBlank() }
            .joinToString("&") { (k, v) ->
                URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v ?: "", "UTF-8")
            }
        return URL(base + path + if (query.isNotEmpty()) "?$query" else "")
    }

    private fun openConnection(url: URL, method: String, hasBody: Boolean): HttpURLConnection {
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 10_000
        conn.readTimeout = 25_000
        conn.setRequestProperty("Accept", "application/json")
        if (hasBody) conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        if (token.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
        return conn
    }

    private fun errorMessage(conn: HttpURLConnection, text: String): String {
        val code = conn.responseCode
        return runCatching {
            JSONObject(text).optJSONObject("error")?.optString("message")
        }.getOrNull() ?: if (code == 401) "Nicht autorisiert (Token prüfen)" else "HTTP $code"
    }

    private fun get(path: String, params: Map<String, String?> = emptyMap()): String {
        val url = buildUrl(path, params)
        val conn = openConnection(url, "GET", false)
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw ApiException(code, errorMessage(conn, text))
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun getCached(path: String, params: Map<String, String?> = emptyMap()): String {
        val key = base.hashCode().toString() + "_" + path + "_" + params.entries
            .filter { it.value != null && it.value!!.isNotBlank() }
            .joinToString("&") { "${it.key}=${it.value}" }
        return try {
            val text = get(path, params)
            cache?.write(key, text)
            text
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            val cached = cache?.read(key)
            if (cached != null) cached else throw e
        }
    }

    private fun sendJson(method: String, path: String, payload: JSONObject): String {
        val url = buildUrl(path, emptyMap())
        val body = payload.toString().toByteArray(Charsets.UTF_8)
        val conn = openConnection(url, method, true)
        try {
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw ApiException(code, errorMessage(conn, text))
            return text
        } finally {
            conn.disconnect()
        }
    }

    fun fetchMediaBytes(pathOrUrl: String): ByteArray {
        val url = URL(mediaUrl(pathOrUrl))
        val conn = openConnection(url, "GET", false)
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (code !in 200..299) {
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                throw ApiException(code, errorMessage(conn, text))
            }
            val out = ByteArrayOutputStream()
            stream?.use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                }
            }
            return out.toByteArray()
        } finally {
            conn.disconnect()
        }
    }

    private fun parseStats(text: String): ArchiveStats {
        val o = JSONObject(text)
        return ArchiveStats(
            entriesTotal = o.optInt("entries_total"),
            recordsTotal = o.optInt("records_total"),
            mergedDuplicates = o.optInt("merged_duplicates"),
            attachmentsTotal = o.optInt("attachments_total"),
            contactsTotal = o.optInt("contacts_total"),
            threadsTotal = o.optInt("threads_total"),
            entriesWithoutTime = o.optInt("entries_without_time", 0),
            sourcesTotal = o.optInt("sources_total", 0),
            collectionsTotal = o.optInt("collections_total", 0),
            feedbackTotal = o.optInt("feedback_total", 0),
        )
    }

    fun testConnection(): ArchiveStats = parseStats(get("/api/v1/stats"))

    fun stats(): ArchiveStats = parseStats(getCached("/api/v1/stats"))

    fun timeline(
        channel: String? = null,
        query: String? = null,
        contactId: Int? = null,
        threadId: Int? = null,
        sourceKey: String? = null,
        collections: Set<String> = emptySet(),
        from: String? = null,
        to: String? = null,
        entryType: String? = null,
        direction: String? = null,
        hideUndated: Boolean = false,
        years: Set<Int> = emptySet(),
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
                if (threadId != null) put("thread_id", threadId.toString())
                if (!sourceKey.isNullOrBlank()) put("source_key", sourceKey)
                if (collections.isNotEmpty()) put("collection", collections.sorted().joinToString(","))
                if (!from.isNullOrBlank()) put("from", from)
                if (!to.isNullOrBlank()) put("to", to)
                if (!entryType.isNullOrBlank()) put("type", entryType)
                if (!direction.isNullOrBlank()) put("direction", direction)
                if (hideUndated) put("undated", "exclude")
                if (years.isNotEmpty()) put("year", years.sorted().joinToString(","))
                if (!cursor.isNullOrBlank()) put("cursor", cursor)
            },
        )
        return ApiParser.timelinePage(json)
    }

    fun entryDetail(id: Int): EntryDetail = ApiParser.entryDetail(getCached("/api/v1/entries/$id"))

    fun sources(): List<SourceInfo> = ApiParser.sources(getCached("/api/v1/sources"))

    fun collections(): List<CollectionInfo> =
        ApiParser.collections(getCached("/api/v1/collections"))

    fun years(): List<YearInfo> = ApiParser.years(getCached("/api/v1/years"))

    fun saveFeedback(
        entryId: Int,
        body: String,
        status: String? = null,
        category: String? = null,
    ): EntryFeedback? {
        val payload = JSONObject().put("body", body)
        if (status != null) payload.put("status", status)
        if (category != null) payload.put("category", category)
        return ApiParser.feedback(sendJson("PUT", "/api/v1/entries/$entryId/feedback", payload))
    }

    fun feedbackList(status: String? = null): List<FeedbackItem> {
        val json = getCached(
            "/api/v1/feedback",
            buildMap { if (!status.isNullOrBlank()) put("status", status) },
        )
        return ApiParser.feedbackList(json)
    }

    fun reviewSummary(): ReviewSummary = ApiParser.reviewSummary(getCached("/api/v1/review/summary"))

    fun gallery(
        kind: String? = null,
        collections: Set<String> = emptySet(),
        years: Set<Int> = emptySet(),
        channel: String? = null,
        contactId: Int? = null,
        limit: Int = 60,
        offset: Int = 0,
    ): GalleryPage {
        val json = getCached(
            "/api/v1/gallery",
            buildMap {
                if (!kind.isNullOrBlank()) put("kind", kind)
                if (collections.isNotEmpty()) put("collection", collections.sorted().joinToString(","))
                if (years.isNotEmpty()) put("year", years.sorted().joinToString(","))
                if (!channel.isNullOrBlank()) put("channel", channel)
                if (contactId != null) put("contact_id", contactId.toString())
                put("limit", limit.toString())
                put("offset", offset.toString())
            },
        )
        return ApiParser.galleryPage(json)
    }

    fun reviewDuplicateGroups(): List<DuplicateGroup> {
        val json = getCached("/api/v1/review", mapOf("kind" to "fuzzy"))
        return ApiParser.duplicateGroups(json)
    }

    fun reviewContacts(): List<ContactSummary> {
        val json = getCached("/api/v1/review", mapOf("kind" to "contacts", "limit" to "100"))
        return ApiParser.contactList(json)
    }

    fun reviewEntries(kind: String, limit: Int = 100): List<EntrySummary> {
        val json = getCached(
            "/api/v1/review",
            mapOf("kind" to kind, "limit" to limit.toString()),
        )
        return ApiParser.reviewEntries(json)
    }

    fun deleteFeedback(entryId: Int): Boolean {
        val text = sendJson("DELETE", "/api/v1/entries/$entryId/feedback", JSONObject())
        return runCatching { JSONObject(text).optBoolean("deleted", false) }.getOrDefault(false)
    }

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

    fun setContactNotes(id: Int, notes: String?): ContactDetail {
        val payload = JSONObject()
        if (notes == null) payload.put("notes", JSONObject.NULL)
        else payload.put("notes", notes)
        return ApiParser.contactDetail(sendJson("PATCH", "/api/v1/contacts/$id", payload))
    }

    fun setDisplayNameOverride(id: Int, value: String?): ContactDetail {
        val payload = JSONObject()
        if (value == null) payload.put("display_name_override", JSONObject.NULL)
        else payload.put("display_name_override", value)
        return ApiParser.contactDetail(sendJson("PATCH", "/api/v1/contacts/$id", payload))
    }

    fun mergeContacts(keepId: Int, otherId: Int, reason: String? = null): ContactDetail {
        val payload = JSONObject().put("other_id", otherId)
        if (!reason.isNullOrBlank()) payload.put("reason", reason)
        return ApiParser.contactDetail(sendJson("POST", "/api/v1/contacts/$keepId/merge", payload))
    }

    fun splitContact(id: Int, identifiers: List<Pair<String, String>>, newName: String?): ContactDetail {
        val payload = JSONObject()
        val arr = org.json.JSONArray()
        identifiers.forEach { (scheme, value) ->
            arr.put(JSONObject().put("scheme", scheme).put("value", value))
        }
        payload.put("identifiers", arr)
        if (!newName.isNullOrBlank()) payload.put("display_name", newName)
        return ApiParser.contactDetail(sendJson("POST", "/api/v1/contacts/$id/split", payload))
    }

    fun threads(channel: String? = null, query: String? = null, cursor: Int? = null,
                limit: Int = 100): Pair<List<ThreadSummary>, Int?> {
        val json = getCached(
            "/api/v1/threads",
            buildMap {
                put("limit", limit.toString())
                if (!channel.isNullOrBlank()) put("channel", channel)
                if (!query.isNullOrBlank()) put("q", query)
                if (cursor != null) put("cursor", cursor.toString())
            },
        )
        val o = JSONObject(json)
        val items = o.optArray("items").objects().map { ApiParser.threadSummary(it) }
        val next = if (o.optBoolean("has_more", false)) o.optInt("next_cursor").takeIf { o.has("next_cursor") && !o.isNull("next_cursor") } else null
        return items to next
    }

    fun threadDetail(id: Int): ThreadDetail = ApiParser.threadDetail(getCached("/api/v1/threads/$id"))

    fun calendar(from: String, to: String, cursor: String? = null, limit: Int = 200): CalendarPage {
        val json = getCached(
            "/api/v1/calendar",
            buildMap {
                put("from", from)
                put("to", to)
                put("limit", limit.toString())
                if (!cursor.isNullOrBlank()) put("cursor", cursor)
            },
        )
        return ApiParser.calendarPage(json)
    }
}
