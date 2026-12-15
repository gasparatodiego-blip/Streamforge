package com.streamforge.core.designsystem.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * I componenti androidx.tv.material3 reagiscono solo a DPAD_CENTER/ENTER.
 * Questo modificatore aggiunge il tap su telefono e tablet, chiamando lo stesso onClick.
 * Non consuma i drag: lo scroll di LazyRow/LazyColumn continua a funzionare.
 */
fun Modifier.touchClickable(onClick: () -> Unit): Modifier = composed {
    val latest by rememberUpdatedState(onClick)
    pointerInput(Unit) {
        detectTapGestures(onTap = { latest() })
    }
}