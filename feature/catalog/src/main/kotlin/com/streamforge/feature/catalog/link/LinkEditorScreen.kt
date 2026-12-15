@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.streamforge.feature.catalog.link

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.ui.components.LoadingState

@Composable
fun LinkEditorRoute(
    onDone: () -> Unit,
    viewModel: LinkEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    if (state.loading) {
        LoadingState()
    } else {
        LinkEditorScreen(
            state = state,
            onUrlChange = viewModel::onUrlChange,
            onLabelChange = viewModel::onLabelChange,
            onFormatChange = viewModel::onFormatChange,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
            onCancel = onDone,
        )
    }
}

@Composable
private fun LinkEditorScreen(
    state: LinkEditorUiState,
    onUrlChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onFormatChange: (LinkFormatChoice) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val urlFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { urlFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.overscanVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = if (state.hasExisting) "Modifica link" else "Aggiungi link",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = state.heading,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Usa solo flussi che hai il diritto di riprodurre: il tuo server, file tuoi o contenuti con licenza aperta.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FieldLabel("URL del flusso (.m3u8, .mp4, .mkv…)")
        SfTextField(
            value = state.url,
            onValueChange = onUrlChange,
            placeholder = "https://…",
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
            modifier = Modifier.focusRequester(urlFocus),
        )

        FieldLabel("Etichetta (facoltativa)")
        SfTextField(
            value = state.label,
            onValueChange = onLabelChange,
            placeholder = "Es. Il mio server",
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
        )

        FieldLabel("Formato")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            LinkFormatChoice.entries.forEach { choice ->
                val select = { onFormatChange(choice) }
                FilterChip(
                    selected = choice == state.format,
                    onClick = select,
                    modifier = Modifier.touchClickable(select),
                ) { Text(choice.label) }
            }
        }

        state.error?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            Button(onClick = onSave, modifier = Modifier.touchClickable(onSave)) { Text("Salva") }
            if (state.hasExisting) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.touchClickable(onDelete)) { Text("Elimina") }
            }
            OutlinedButton(onClick = onCancel, modifier = Modifier.touchClickable(onCancel)) { Text("Annulla") }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SfTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onDone = { focusManager.moveFocus(FocusDirection.Down) },
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = if (focused) spacing.focusRing else 1.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.borderVariant,
                shape = MaterialTheme.shapes.medium,
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(horizontal = spacing.md, vertical = spacing.sm + spacing.xs),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            }
        },
    )
}
