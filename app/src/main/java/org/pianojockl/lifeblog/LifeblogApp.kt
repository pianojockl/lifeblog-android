package org.pianojockl.lifeblog

import android.app.Application
import android.content.Context
import org.pianojockl.lifeblog.data.CacheStore
import org.pianojockl.lifeblog.data.LifeblogApi
import org.pianojockl.lifeblog.data.MediaLoader
import org.pianojockl.lifeblog.data.Settings
import org.pianojockl.lifeblog.data.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settings = SettingsRepository(appContext)
    val cache = CacheStore(appContext)
    val media = MediaLoader(cache, settings)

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
