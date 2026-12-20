package org.pianojockl.lifeblog

import android.app.Application
import android.content.Context
import org.pianojockl.lifeblog.data.CacheStore
import org.pianojockl.lifeblog.data.LifeblogApi
import org.pianojockl.lifeblog.data.MediaLoader
import org.pianojockl.lifeblog.data.Settings
import org.pianojockl.lifeblog.data.SettingsRepository

/** Remembers the currently displayed entry list so the detail view can swipe through it. */
class EntryPager {
    private var ids: List<Int> = emptyList()

    fun setContext(entries: List<Int>, currentId: Int) {
        val cleaned = entries.distinct()
        ids = if (currentId in cleaned) cleaned else cleaned + currentId
    }

    fun position(currentId: Int): Pair<Int, Int>? {
        val idx = ids.indexOf(currentId)
        return if (idx >= 0) (idx + 1) to ids.size else null
    }

    fun previousId(currentId: Int): Int? {
        val idx = ids.indexOf(currentId)
        return if (idx > 0) ids[idx - 1] else null
    }

    fun nextId(currentId: Int): Int? {
        val idx = ids.indexOf(currentId)
        return if (idx >= 0 && idx < ids.size - 1) ids[idx + 1] else null
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settings = SettingsRepository(appContext)
    val cache = CacheStore(appContext)
    val media = MediaLoader(cache, settings)
    val entryPager = EntryPager()

    fun api(settings: Settings): LifeblogApi = LifeblogApi(settings.serverUrl, settings.token, cache)
}

class LifeblogApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
