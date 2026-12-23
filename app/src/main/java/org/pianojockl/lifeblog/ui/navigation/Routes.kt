package org.pianojockl.lifeblog.ui.navigation

/** Central navigation routes for the app. */
object Routes {
    const val HOME = "home"
    const val ARCHIVE = "archive"
    const val PEOPLE = "people"
    const val CALENDAR = "calendar"
    const val MORE = "more"
    const val THREADS = "threads"
    const val SETTINGS = "settings"
    const val COLLECTIONS = "collections"
    const val REVIEW = "review"
    const val MEDIA = "media"

    fun thread(id: Int) = "thread/$id"
    fun entry(id: Int) = "entry/$id"
    fun contact(id: Int) = "contact/$id"
    fun contactTimeline(id: Int) = "contactTimeline/$id"
    fun batchArchive(slug: String) = "batchArchive/$slug"
    fun batchMedia(slug: String) = "batchMedia/$slug"
    fun contactMedia(id: Int) = "mediaContact/$id"
}
