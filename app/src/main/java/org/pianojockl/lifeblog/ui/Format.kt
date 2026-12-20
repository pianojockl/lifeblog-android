package org.pianojockl.lifeblog.ui

import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.GERMAN)
private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN)

fun formatDateTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "unbekannt"
    return runCatching { OffsetDateTime.parse(iso).format(dateTimeFormatter) }.getOrDefault(iso)
}

fun formatTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "??:??"
    return runCatching { OffsetDateTime.parse(iso).format(timeFormatter) }.getOrDefault("")
}

fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "unbekannt"
    return runCatching { OffsetDateTime.parse(iso).format(dateFormatter) }.getOrDefault(iso)
}

fun formatTimeRange(first: String?, last: String?): String {
    val f = first?.let { formatDate(it) }
    val l = last?.let { formatDate(it) }
    return when {
        f == null && l == null -> "Zeitraum unbekannt"
        f == l || l == null -> "seit $f"
        f == null -> "bis $l"
        else -> "$f – $l"
    }
}

fun formatSize(bytes: Long?): String {
    if (bytes == null) return ""
    val kb = bytes / 1024.0
    return when {
        kb >= 1024 * 1024 -> String.format(Locale.GERMAN, "%.1f GB", kb / (1024 * 1024))
        kb >= 1024 -> String.format(Locale.GERMAN, "%.1f MB", kb / 1024)
        else -> String.format(Locale.GERMAN, "%.0f KB", kb)
    }
}

fun channelLabel(channel: String): String = when (channel) {
    "sms" -> "SMS"
    "mms" -> "MMS"
    "email" -> "E-Mail"
    "media" -> "Medien"
    "whatsapp" -> "WhatsApp"
    "skype" -> "Skype"
    "calendar" -> "Kalender"
    "pcsuite" -> "PC Suite"
    "unknown" -> "Unbekannt"
    else -> channel.replaceFirstChar { it.uppercase(Locale.GERMAN) }
}

fun subtypeLabel(subtype: String?): String = when (subtype) {
    null, "" -> ""
    "sms" -> "SMS"
    "mms" -> "MMS"
    "email" -> "E-Mail"
    "text" -> "Text"
    "chat" -> "Chat"
    "image" -> "Bild"
    "video" -> "Video"
    "audio" -> "Audio"
    "document" -> "Dokument"
    "sticker" -> "Sticker"
    "location" -> "Ort"
    "live_location" -> "Live-Ort"
    "contact" -> "Kontakt"
    "contacts" -> "Kontakte"
    "call", "skype_call", "whatsapp_call" -> "Anruf"
    "voicemail" -> "Mailbox"
    "system" -> "System"
    "calendar_event" -> "Termin"
    "note" -> "Notiz"
    "bookmark" -> "Lesezeichen"
    "file" -> "Datei"
    "skype_file" -> "Datei"
    "photo" -> "Foto"
    "event" -> "Termin"
    else -> subtype.replace('_', ' ')
}

fun schemeLabel(scheme: String): String = when (scheme) {
    "phone" -> "Telefon"
    "email" -> "E-Mail"
    "skype" -> "Skype"
    "jid" -> "WhatsApp-ID"
    "name" -> "Name"
    else -> scheme
}

fun nameKindLabel(kind: String): String = when (kind) {
    "display" -> "Anzeigename"
    "full" -> "Vollname"
    "nickname" -> "Spitzname"
    "first" -> "Vorname"
    "last" -> "Nachname"
    "wa_name" -> "WhatsApp-Name"
    "skype_name" -> "Skype-Name"
    "alias" -> "Alias"
    "calendar" -> "Kalender"
    else -> kind
}

fun directionLabel(direction: String?): String = when (direction) {
    "in" -> "eingehend"
    "out" -> "ausgehend"
    "draft" -> "Entwurf"
    "failed" -> "fehlgeschlagen"
    else -> ""
}
