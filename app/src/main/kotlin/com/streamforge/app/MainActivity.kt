package com.streamforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.core.designsystem.theme.StreamForgeTheme
import com.streamforge.core.network.ApiConfig
import com.streamforge.provider.api.StreamProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var apiConfig: ApiConfig
    @Inject lateinit var providers: Set<@JvmSuppressWildcards StreamProvider>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StreamForgeTheme {
                BootstrapScreen(
                    tmdbReady = apiConfig.hasTmdbCredentials,
                    providerCount = providers.size,
                )
            }
        }
    }
}

@Composable
private fun BootstrapScreen(tmdbReady: Boolean, providerCount: Int) {
    val spacing = LocalSpacing.current
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstFocus.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.overscanVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = "StreamForge",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "TMDB: ${if (tmdbReady) "configurato" else "chiave mancante in local.properties"} - Provider registrati: $providerCount",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            Button(onClick = {}, modifier = Modifier.focusRequester(firstFocus)) { Text("Focus D-pad") }
            OutlinedButton(onClick = {}) { Text("Secondo target") }
        }
    }
}