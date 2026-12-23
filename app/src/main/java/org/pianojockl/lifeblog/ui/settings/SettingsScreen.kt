@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.AppThemeMode

@Composable
fun SettingsScreen(
    serverUrl: String,
    token: String,
    themeMode: AppThemeMode,
    testing: Boolean,
    message: String?,
    onSave: (String, String) -> Unit,
    onTest: (String, String) -> Unit,
    onThemeMode: (AppThemeMode) -> Unit,
    onClearMessage: () -> Unit,
    onBack: () -> Unit,
) {
    var url by remember { mutableStateOf(serverUrl) }
    var tok by remember { mutableStateOf(token) }
    LaunchedEffect(serverUrl) { url = serverUrl }
    LaunchedEffect(token) { tok = token }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(stringResource(R.string.settings_server), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; onClearMessage() },
                label = { Text(stringResource(R.string.settings_url)) },
                placeholder = { Text("http://192.168.5.100:8765") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = tok,
                onValueChange = { tok = it; onClearMessage() },
                label = { Text(stringResource(R.string.settings_token)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onSave(url, tok) }) { Text(stringResource(R.string.settings_save)) }
                OutlinedButton(onClick = { onTest(url, tok) }, enabled = !testing) {
                    if (testing) CircularProgressIndicator(modifier = Modifier.height(18.dp))
                    else Text(stringResource(R.string.settings_test))
                }
            }
            if (message != null) {
                Text(
                    message,
                    color = if (message.startsWith("Fehler")) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.settings_display), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.values().forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeMode(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    AppThemeMode.SYSTEM -> "System"
                                    AppThemeMode.LATTE -> "Latte"
                                    AppThemeMode.MOCHA -> "Mocha"
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "Die App ist ein read-only Client für die Lifeblog-Server-API im LAN/VPN. " +
                    "Einträge, Personen mit ihrer Namens- und Kontakthistorie sowie zuletzt " +
                    "geladene Ansichten werden lokal zwischengespeichert.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
