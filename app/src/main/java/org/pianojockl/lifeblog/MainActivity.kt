package org.pianojockl.lifeblog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.pianojockl.lifeblog.data.AppThemeMode
import org.pianojockl.lifeblog.ui.navigation.LifeblogNavHost
import org.pianojockl.lifeblog.ui.theme.LifeblogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LifeblogApp).container
        setContent {
            val themeMode by container.settings.themeMode.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.SYSTEM,
            )
            LifeblogTheme(mode = themeMode, systemDark = isSystemInDarkTheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LifeblogNavHost(container = container)
                }
            }
        }
    }
}
