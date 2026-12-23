package org.pianojockl.lifeblog.data

import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.str(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key, "").takeIf { it.isNotEmpty() }

internal fun JSONObject.longOrNull(key: String): Long? =
    if (!has(key) || isNull(key)) null else optLong(key)

internal fun JSONObject.doubleOrNull(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key)

internal fun JSONObject.optArray(key: String): JSONArray =
    if (!has(key) || isNull(key)) JSONArray() else optJSONArray(key) ?: JSONArray()

internal fun JSONObject?.idOrNull(): Int? =
    if (this != null && has("id") && !isNull("id")) optInt("id") else null

internal fun JSONArray.objects(): List<JSONObject> =
    (0 until length()).mapNotNull { optJSONObject(it) }

data class Attachment(
    val id: Int,
    val sha256: String,
    val kind: String,
    val mimeType: String?,
    val size: Long?,
    val width: Int?,
    val height: Int?,
    val durationMs: Long?,
    val role: String?,
    val filename: String?,
    val caption: String?,
    val url: String?,
)

data class LocationInfo(
    val kind: String?,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val label: String?,
    val address: String?,
    val role: String?,
)

data class MissingMedia(
    val mediaName: String?,
    val mimeType: String?,
    val size: Long?,
    val filePath: String?,
    val reason: String?,
)

data class YearInfo(val year: Int, val count: Int)

data class EntrySummary(
    val id: Int,
    val channel: String,
    val entryType: String,
    val subtype: String?,
    val timestampUtc: String?,
    val timestampLocal: String?,
    val direction: String?,
    val title: String?,
    val subject: String?,
    val body: String?,
    val contactId: Int?,
    val contactName: String?,
    val threadId: Int?,
    val threadTitle: String?,
    val threadKind: String?,
    val attachments: List<Attachment>,
    val location: LocationInfo?,
    val snippet: String?,
    val timestampPrecision: String?,
    val timestampSource: String?,
    val missingMedia: List<MissingMedia> = emptyList(),
)

data class TimelinePage(
    val items: List<EntrySummary>,
    val nextCursor: String?,
    val hasMore: Boolean,
)

data class ContactIdentifier(
    val scheme: String,
    val value: String,
    val rawValue: String?,
    val label: String?,
    val firstSeenUtc: String?,
    val lastSeenUtc: String?,
    val observationCount: Int,
    val isPrimary: Boolean,
)

data class ContactName(
    val name: String,
    val normalized: String?,
    val kind: String,
    val firstSeenUtc: String?,
    val lastSeenUtc: String?,
    val observationCount: Int,
)

data class ContactSummary(
    val id: Int,
    val displayName: String?,
    val storedDisplayName: String?,
    val displayNameOverride: String?,
    val notes: String?,
    val names: List<ContactName>,
    val aliases: List<ContactName>,
    val identifiers: List<ContactIdentifier>,
    val suspectReason: String? = null,
)

data class NameObservation(
    val name: String,
    val kind: String,
    val observedAtUtc: String?,
    val sourceKind: String?,
    val recordId: Int?,
)

data class IdentifierObservation(
    val scheme: String,
    val value: String,
    val rawValue: String?,
    val observedAtUtc: String?,
    val sourceKind: String?,
    val nameSeen: String?,
)

data class ContactThreadRef(val id: Int, val channel: String, val title: String?, val kind: String?)

data class ContactDetail(
    val summary: ContactSummary,
    val nameObservations: List<NameObservation>,
    val identifierObservations: List<IdentifierObservation>,
    val groups: List<String>,
    val threads: List<ContactThreadRef>,
    val entryCounts: Map<String, Int>,
    val newContactId: Int? = null,
)

data class ThreadParticipant(
    val role: String,
    val rawIdentifier: String?,
    val contactId: Int?,
    val name: String?,
)

data class ThreadSummary(
    val id: Int,
    val channel: String,
    val externalId: String?,
    val kind: String?,
    val title: String?,
    val participants: List<ThreadParticipant>,
    val entryCount: Int,
    val lastTimestampUtc: String?,
)

data class ThreadDetail(
    val id: Int,
    val channel: String,
    val externalId: String?,
    val kind: String?,
    val title: String?,
    val participants: List<ThreadParticipant>,
    val entryCounts: Map<String, Int>,
    val lastTimestampUtc: String?,
)

data class CalendarOccurrenceItem(
    val occurrenceId: Int,
    val entryId: Int,
    val recurrenceId: String?,
    val startUtc: String?,
    val endUtc: String?,
    val startLocalIso: String?,
    val endLocalIso: String?,
    val allDay: Boolean,
    val title: String?,
    val description: String?,
    val location: LocationInfo?,
    val uid: String?,
    val rrule: String?,
    val calendarName: String?,
    val status: String?,
    val organizer: String?,
)

data class CalendarPage(
    val items: List<CalendarOccurrenceItem>,
    val nextCursor: String?,
    val hasMore: Boolean,
)

data class SourceInfo(
    val id: Int,
    val sourceKey: String,
    val channel: String,
    val sourceKind: String?,
    val title: String?,
    val displayName: String?,
    val collectionSlug: String?,
    val collectionName: String?,
    val status: String?,
    val recordCount: Int,
    val originalPath: String?,
    val archivedPath: String?,
    val notes: String?,
)

data class CollectionInfo(
    val id: Int,
    val slug: String,
    val displayName: String,
    val description: String?,
    val archivedRoot: String?,
    val sourceCount: Int,
    val recordCount: Int,
    val entryCount: Int,
    val firstUtc: String?,
    val lastUtc: String?,
    val channels: Map<String, Int>,
)

data class MediaRequest(
    val url: String,
    val headers: Map<String, String>,
)

data class Participant(
    val role: String,
    val rawIdentifier: String?,
    val contactId: Int?,
    val name: String?,
)

data class Keyword(val keyword: String, val type: Int?)

data class CalendarInfo(
    val uid: String?,
    val recurrenceId: String?,
    val rrule: String?,
    val allDay: Boolean,
    val startLocal: String?,
    val endLocal: String?,
    val location: String?,
    val status: String?,
    val organizer: String?,
    val occurrences: List<CalendarOccurrence>,
)

data class CalendarOccurrence(
    val recurrenceId: String?,
    val startUtc: String?,
    val endUtc: String?,
    val startLocal: String?,
    val endLocal: String?,
    val allDay: Boolean,
)

data class ProvenanceSource(
    val role: String?,
    val matchMethod: String?,
    val recordId: Int?,
    val locator: String?,
    val recordType: String?,
    val sourceKey: String?,
    val sourceKind: String?,
    val sourceDisplayName: String?,
    val collectionSlug: String?,
    val collectionName: String?,
    val originalPath: String?,
    val archivedPath: String?,
)

data class EntryFeedback(
    val body: String,
    val createdAtUtc: String?,
    val updatedAtUtc: String?,
    val status: String = "open",
    val category: String? = null,
)

data class FeedbackItem(
    val id: Int,
    val entryId: Int,
    val body: String,
    val status: String,
    val category: String?,
    val updatedAtUtc: String?,
    val channel: String?,
    val entryBody: String?,
    val timestampUtc: String?,
    val contactName: String?,
    val threadTitle: String?,
    val sourceLabels: List<String>,
)

data class GalleryItem(
    val attachmentId: Int,
    val sha256: String,
    val kind: String,
    val mimeType: String?,
    val size: Long?,
    val width: Int?,
    val height: Int?,
    val durationMs: Long?,
    val filename: String?,
    val caption: String?,
    val url: String,
    val thumbnailUrl: String?,
    val entryId: Int,
    val channel: String?,
    val timestampUtc: String?,
    val contactName: String?,
    val threadTitle: String?,
)

data class GalleryPage(
    val items: List<GalleryItem>,
    val hasMore: Boolean,
    val nextOffset: Int?,
)

data class ReviewSummary(
    val feedbackOpen: Int,
    val feedbackDone: Int,
    val missingMedia: Int,
    val undated: Int,
    val emptyMessages: Int,
    val contactsNameless: Int,
    val fuzzyGroups: Int = 0,
)

data class DuplicateMember(
    val id: Int,
    val channel: String?,
    val subtype: String?,
    val direction: String?,
    val timestampUtc: String?,
    val body: String?,
    val sourceKey: String?,
    val sourceDisplayName: String?,
    val collectionName: String?,
)

data class DuplicateGroup(
    val counterpartKey: String?,
    val bodyNorm: String?,
    val members: List<DuplicateMember>,
)

data class EntryDetail(
    val summary: EntrySummary,
    val participants: List<Participant>,
    val keywords: List<Keyword>,
    val locations: List<LocationInfo>,
    val calendar: CalendarInfo?,
    val sources: List<ProvenanceSource>,
    val attributesPreview: String?,
    val feedback: EntryFeedback? = null,
    val missingMedia: List<MissingMedia> = emptyList(),
)

object ApiParser {
    fun attachment(o: JSONObject): Attachment = Attachment(
        id = o.optInt("id"),
        sha256 = o.str("sha256") ?: "",
        kind = o.str("kind") ?: "file",
        mimeType = o.str("mime_type"),
        size = o.longOrNull("size"),
        width = if (o.has("width") && !o.isNull("width")) o.optInt("width") else null,
        height = if (o.has("height") && !o.isNull("height")) o.optInt("height") else null,
        durationMs = o.longOrNull("duration_ms"),
        role = o.str("role"),
        filename = o.str("filename"),
        caption = o.str("caption"),
        url = o.str("url"),
    )

    fun location(o: JSONObject?): LocationInfo? {
        if (o == null) return null
        return LocationInfo(
            kind = o.str("kind"),
            latitude = o.doubleOrNull("latitude"),
            longitude = o.doubleOrNull("longitude"),
            altitude = o.doubleOrNull("altitude"),
            label = o.str("label"),
            address = o.str("address"),
            role = o.str("role"),
        )
    }

    fun missingMedia(o: JSONObject): MissingMedia = MissingMedia(
        mediaName = o.str("media_name"),
        mimeType = o.str("mime_type"),
        size = o.longOrNull("size"),
        filePath = o.str("file_path"),
        reason = o.str("reason"),
    )

    fun entry(o: JSONObject): EntrySummary {
        val contact = o.optJSONObject("contact")
        val thread = o.optJSONObject("thread")
        val attachments = o.optArray("attachments").objects().map { attachment(it) }
        val locations = o.optArray("locations").objects().mapNotNull { location(it) }
        val missing = o.optArray("missing_media").objects().map { missingMedia(it) }
        return EntrySummary(
            id = o.getInt("id"),
            channel = o.str("channel") ?: "",
            entryType = o.str("entry_type") ?: "",
            subtype = o.str("subtype"),
            timestampUtc = o.str("timestamp_utc"),
            timestampLocal = o.str("timestamp_local"),
            direction = o.str("direction"),
            title = o.str("title"),
            subject = o.str("subject"),
            body = o.str("body"),
            contactId = contact.idOrNull(),
            contactName = contact?.str("name"),
            threadId = thread.idOrNull(),
            threadTitle = thread?.str("title"),
            threadKind = thread?.str("kind"),
            attachments = attachments,
            location = location(o.optJSONObject("location")) ?: locations.firstOrNull(),
            snippet = o.str("snippet"),
            timestampPrecision = o.str("timestamp_precision"),
            timestampSource = o.str("timestamp_source"),
            missingMedia = missing,
        )
    }

    fun timelinePage(json: String): TimelinePage {
        val o = JSONObject(json)
        return TimelinePage(
            items = o.optArray("items").objects().map { entry(it) },
            nextCursor = o.str("next_cursor"),
            hasMore = o.optBoolean("has_more", false),
        )
    }

    fun contactIdentifier(o: JSONObject) = ContactIdentifier(
        scheme = o.str("scheme") ?: "other",
        value = o.str("value") ?: "",
        rawValue = o.str("raw_value"),
        label = o.str("label"),
        firstSeenUtc = o.str("first_seen_utc"),
        lastSeenUtc = o.str("last_seen_utc"),
        observationCount = o.optInt("observation_count", 0),
        isPrimary = o.optBoolean("is_primary", false),
    )

    fun contactName(o: JSONObject) = ContactName(
        name = o.str("name") ?: "",
        normalized = o.str("normalized"),
        kind = o.str("kind") ?: "display",
        firstSeenUtc = o.str("first_seen_utc"),
        lastSeenUtc = o.str("last_seen_utc"),
        observationCount = o.optInt("observation_count", 0),
    )

    fun contactSummary(o: JSONObject): ContactSummary {
        val names = o.optArray("names").objects().map { contactName(it) }
        val aliases = o.optArray("aliases").objects().map { contactName(it) }
        val identifiers = o.optArray("identifiers").objects().map { contactIdentifier(it) }
        return ContactSummary(
            id = o.getInt("id"),
            displayName = o.str("display_name"),
            storedDisplayName = o.str("stored_display_name"),
            displayNameOverride = o.str("display_name_override"),
            notes = o.str("notes"),
            names = names,
            aliases = aliases,
            identifiers = identifiers,
            suspectReason = o.str("suspect_reason"),
        )
    }

    fun contactDetail(json: String): ContactDetail {
        val o = JSONObject(json)
        val summary = contactSummary(o)
        val nameObs = o.optArray("name_observations").objects().map {
            NameObservation(
                name = it.str("name") ?: "",
                kind = it.str("kind") ?: "display",
                observedAtUtc = it.str("observed_at_utc"),
                sourceKind = it.str("source_kind"),
                recordId = it.longOrNull("record_id")?.toInt(),
            )
        }
        val identObs = o.optArray("identifier_observations").objects().map {
            IdentifierObservation(
                scheme = it.str("scheme") ?: "other",
                value = it.str("value") ?: "",
                rawValue = it.str("raw_value"),
                observedAtUtc = it.str("observed_at_utc"),
                sourceKind = it.str("source_kind"),
                nameSeen = it.str("name_seen"),
            )
        }
        val groups = o.optArray("groups").objects().mapNotNull { it.str("name") }
        val threads = o.optArray("threads").objects().map {
            ContactThreadRef(
                id = it.optInt("id"),
                channel = it.str("channel") ?: "",
                title = it.str("title"),
                kind = it.str("kind"),
            )
        }
        val counts = mutableMapOf<String, Int>()
        val countsObj = o.optJSONObject("entry_counts")
        if (countsObj != null) {
            for (key in countsObj.keys()) counts[key] = countsObj.optInt(key, 0)
        }
        return ContactDetail(
            summary = summary,
            nameObservations = nameObs,
            identifierObservations = identObs,
            groups = groups,
            threads = threads,
            entryCounts = counts,
            newContactId = o.longOrNull("new_contact_id")?.toInt(),
        )
    }

    fun threadParticipant(o: JSONObject): ThreadParticipant {
        val contact = o.optJSONObject("contact")
        return ThreadParticipant(
            role = o.str("role") ?: "",
            rawIdentifier = o.str("raw_identifier"),
            contactId = contact.idOrNull() ?: if (o.has("contact_id") && !o.isNull("contact_id")) o.optInt("contact_id") else null,
            name = contact?.str("name") ?: o.str("name"),
        )
    }

    fun threadSummary(o: JSONObject): ThreadSummary = ThreadSummary(
        id = o.optInt("id"),
        channel = o.str("channel") ?: "",
        externalId = o.str("external_id"),
        kind = o.str("kind"),
        title = o.str("title"),
        participants = o.optArray("participants").objects().map { threadParticipant(it) },
        entryCount = o.optInt("entry_count", 0),
        lastTimestampUtc = o.str("last_timestamp_utc"),
    )

    fun threadDetail(json: String): ThreadDetail {
        val o = JSONObject(json)
        val counts = mutableMapOf<String, Int>()
        o.optJSONObject("entry_counts")?.let { countsObj ->
            for (key in countsObj.keys()) counts[key] = countsObj.optInt(key, 0)
        }
        return ThreadDetail(
            id = o.optInt("id"),
            channel = o.str("channel") ?: "",
            externalId = o.str("external_id"),
            kind = o.str("kind"),
            title = o.str("title"),
            participants = o.optArray("participants").objects().map { threadParticipant(it) },
            entryCounts = counts,
            lastTimestampUtc = o.str("last_timestamp_utc"),
        )
    }

    fun years(json: String): List<YearInfo> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map {
            YearInfo(year = it.optInt("year"), count = it.optInt("count", 0))
        }
    }

    fun sources(json: String): List<SourceInfo> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map {
            val collection = it.optJSONObject("collection")
            SourceInfo(
                id = it.optInt("id"),
                sourceKey = it.str("source_key") ?: "",
                channel = it.str("channel") ?: "",
                sourceKind = it.str("source_kind"),
                title = it.str("title"),
                displayName = it.str("display_name") ?: it.str("title") ?: it.str("source_key"),
                collectionSlug = collection?.str("slug"),
                collectionName = collection?.str("display_name"),
                status = it.str("status"),
                recordCount = it.optInt("record_count", 0),
                originalPath = it.str("original_path"),
                archivedPath = it.str("archived_path"),
                notes = it.str("notes"),
            )
        }
    }

    fun collections(json: String): List<CollectionInfo> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map { c ->
            val channels = mutableMapOf<String, Int>()
            c.optJSONObject("channels")?.let { ch ->
                for (key in ch.keys()) channels[key] = ch.optInt(key, 0)
            }
            CollectionInfo(
                id = c.optInt("id"),
                slug = c.str("slug") ?: "",
                displayName = c.str("display_name") ?: c.str("slug") ?: "",
                description = c.str("description"),
                archivedRoot = c.str("archived_root"),
                sourceCount = c.optInt("source_count", 0),
                recordCount = c.optInt("record_count", 0),
                entryCount = c.optInt("entry_count", 0),
                firstUtc = c.str("first_utc"),
                lastUtc = c.str("last_utc"),
                channels = channels,
            )
        }
    }

    fun calendarPage(json: String): CalendarPage {
        val o = JSONObject(json)
        val items = o.optArray("items").objects().map { it ->
            CalendarOccurrenceItem(
                occurrenceId = it.optInt("occurrence_id"),
                entryId = it.optInt("entry_id"),
                recurrenceId = it.str("recurrence_id"),
                startUtc = it.str("start_utc"),
                endUtc = it.str("end_utc"),
                startLocalIso = it.str("start_local_iso"),
                endLocalIso = it.str("end_local_iso"),
                allDay = it.optBoolean("all_day", false),
                title = it.str("title"),
                description = it.str("description"),
                location = location(it.optJSONObject("location")),
                uid = it.str("uid"),
                rrule = it.str("rrule"),
                calendarName = it.str("calendar_name"),
                status = it.str("status"),
                organizer = it.str("organizer"),
            )
        }
        return CalendarPage(
            items = items,
            nextCursor = o.str("next_cursor"),
            hasMore = o.optBoolean("has_more", false),
        )
    }

    fun entryDetail(json: String): EntryDetail {
        val o = JSONObject(json)
        val summary = entry(o)
        val participants = o.optArray("participants").objects().map {
            val contact = it.optJSONObject("contact")
            Participant(
                role = it.str("role") ?: "",
                rawIdentifier = it.str("raw_identifier"),
                contactId = contact.idOrNull(),
                name = contact?.str("name"),
            )
        }
        val keywords = o.optArray("keywords").objects().map {
            Keyword(
                keyword = it.str("keyword") ?: "",
                type = if (it.has("type") && !it.isNull("type")) it.optInt("type") else null,
            )
        }
        val locations = o.optArray("locations").objects().mapNotNull { location(it) }
        val calendarObj = o.optJSONObject("calendar")
        val calendar = calendarObj?.let { c ->
            CalendarInfo(
                uid = c.str("uid"),
                recurrenceId = c.str("recurrence_id"),
                rrule = c.str("rrule"),
                allDay = c.optBoolean("all_day", false),
                startLocal = c.str("start_local"),
                endLocal = c.str("end_local"),
                location = c.str("location"),
                status = c.str("status"),
                organizer = c.str("organizer"),
                occurrences = c.optArray("occurrences").objects().map { occ ->
                    CalendarOccurrence(
                        recurrenceId = occ.str("recurrence_id"),
                        startUtc = occ.str("start_utc"),
                        endUtc = occ.str("end_utc"),
                        startLocal = occ.str("start_local"),
                        endLocal = occ.str("end_local"),
                        allDay = occ.optBoolean("all_day", false),
                    )
                },
            )
        }
        val sources = o.optArray("sources").objects().map {
            val collection = it.optJSONObject("collection")
            ProvenanceSource(
                role = it.str("role"),
                matchMethod = it.str("match_method"),
                recordId = it.longOrNull("record_id")?.toInt(),
                locator = it.str("locator"),
                recordType = it.str("record_type"),
                sourceKey = it.str("source_key"),
                sourceKind = it.str("source_kind"),
                sourceDisplayName = it.str("source_display_name") ?: it.str("source_title") ?: it.str("source_key"),
                collectionSlug = collection?.str("slug"),
                collectionName = collection?.str("display_name"),
                originalPath = it.str("original_path"),
                archivedPath = it.str("archived_path"),
            )
        }
        val attrs = o.optJSONObject("attributes")
        val feedback = o.optJSONObject("feedback")?.let {
            EntryFeedback(
                body = it.str("body") ?: "",
                createdAtUtc = it.str("created_at_utc"),
                updatedAtUtc = it.str("updated_at_utc"),
                status = it.str("status") ?: "open",
                category = it.str("category"),
            )
        }
        val missing = o.optArray("missing_media").objects().map { missingMedia(it) }
        return EntryDetail(
            summary = summary,
            participants = participants,
            keywords = keywords,
            locations = locations,
            calendar = calendar,
            sources = sources,
            attributesPreview = attrs?.toString(),
            feedback = feedback,
            missingMedia = missing,
        )
    }

    fun feedback(json: String): EntryFeedback? {
        val o = JSONObject(json)
        val body = o.str("body") ?: return null
        return EntryFeedback(
            body = body,
            createdAtUtc = o.str("created_at_utc"),
            updatedAtUtc = o.str("updated_at_utc"),
            status = o.str("status") ?: "open",
            category = o.str("category"),
        )
    }

    fun feedbackList(json: String): List<FeedbackItem> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map { item ->
            val entry = item.optJSONObject("entry")
            val labels = entry?.optArray("source_labels")?.objects()?.mapNotNull {
                it.str("display_name") ?: it.str("source_key")
            } ?: emptyList()
            FeedbackItem(
                id = item.optInt("id"),
                entryId = item.optInt("entry_id"),
                body = item.str("body") ?: "",
                status = item.str("status") ?: "open",
                category = item.str("category"),
                updatedAtUtc = item.str("updated_at_utc"),
                channel = entry?.str("channel"),
                entryBody = entry?.str("body"),
                timestampUtc = entry?.str("timestamp_utc"),
                contactName = entry?.optJSONObject("contact")?.str("name"),
                threadTitle = entry?.optJSONObject("thread")?.str("title"),
                sourceLabels = labels,
            )
        }
    }

    fun galleryPage(json: String): GalleryPage {
        val o = JSONObject(json)
        val items = o.optArray("items").objects().map { item ->
            val entry = item.optJSONObject("entry")
            GalleryItem(
                attachmentId = item.optInt("attachment_id"),
                sha256 = item.str("sha256") ?: "",
                kind = item.str("kind") ?: "image",
                mimeType = item.str("mime_type"),
                size = item.longOrNull("size"),
                width = if (item.has("width") && !item.isNull("width")) item.optInt("width") else null,
                height = if (item.has("height") && !item.isNull("height")) item.optInt("height") else null,
                durationMs = item.longOrNull("duration_ms"),
                filename = item.str("filename"),
                caption = item.str("caption"),
                url = item.str("url") ?: "",
                thumbnailUrl = item.str("thumbnail_url"),
                entryId = entry?.optInt("id") ?: 0,
                channel = entry?.str("channel"),
                timestampUtc = entry?.str("timestamp_utc"),
                contactName = entry?.optJSONObject("contact")?.str("name"),
                threadTitle = entry?.optJSONObject("thread")?.str("title"),
            )
        }
        return GalleryPage(
            items = items,
            hasMore = o.optBoolean("has_more", false),
            nextOffset = if (o.has("next_offset") && !o.isNull("next_offset")) o.optInt("next_offset") else null,
        )
    }

    fun reviewSummary(json: String): ReviewSummary {
        val o = JSONObject(json)
        return ReviewSummary(
            feedbackOpen = o.optInt("feedback_open", 0),
            feedbackDone = o.optInt("feedback_done", 0),
            missingMedia = o.optInt("missing_media", 0),
            undated = o.optInt("undated", 0),
            emptyMessages = o.optInt("empty_messages", 0),
            contactsNameless = o.optInt("contacts_nameless", 0),
            fuzzyGroups = o.optInt("fuzzy_groups", 0),
        )
    }

    fun duplicateGroups(json: String): List<DuplicateGroup> {
        val o = JSONObject(json)
        val arr = if (o.has("items")) o.optArray("items") else o.optArray("groups")
        return arr.objects().map { g ->
            DuplicateGroup(
                counterpartKey = g.str("counterpart_key"),
                bodyNorm = g.str("body_norm"),
                members = g.optArray("members").objects().map { m ->
                    DuplicateMember(
                        id = m.optInt("id"),
                        channel = m.str("channel"),
                        subtype = m.str("subtype"),
                        direction = m.str("direction"),
                        timestampUtc = m.str("timestamp_utc"),
                        body = m.str("body"),
                        sourceKey = m.str("source_key"),
                        sourceDisplayName = m.str("source_display_name"),
                        collectionName = m.str("collection_name"),
                    )
                },
            )
        }
    }

    fun contactList(json: String): List<ContactSummary> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map { contactSummary(it) }
    }

    fun reviewEntries(json: String): List<EntrySummary> {
        val o = JSONObject(json)
        return o.optArray("items").objects().map { entry(it) }
    }
}
