package com.voyagersquare.chess.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Reliable action button supporting BOTH single tap AND press-and-hold auto-repeat.
 * Tracks pointer pressed state directly so small finger wobble on touchscreens (e.g. Honor X8)
 * never accidentally cancels the hold-repeat loop.
 */
@Composable
fun HoldRepeatActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnStep by rememberUpdatedState(onStep)
    var isPressed by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isPressed && enabled) GoldSoft else Color.Transparent)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    if (!currentEnabled) {
                        // Wait until finger lifts
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                        return@awaitEachGesture
                    }

                    isPressed = true
                    // Step immediately on touch down
                    currentOnStep()

                    val repeatJob = scope.launch {
                        delay(300L)
                        while (isActive && currentEnabled) {
                            currentOnStep()
                            delay(105L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val stillPressed = event.changes.any { it.id == down.id && it.pressed }
                            if (!stillPressed) break
                            event.changes.forEach { if (it.id == down.id) it.consume() }
                        }
                    } finally {
                        repeatJob.cancel()
                        isPressed = false
                    }
                }
            }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) IvoryText else MutedText.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = if (enabled) MutedText else MutedText.copy(alpha = 0.35f),
            fontSize = 10.sp
        )
    }
}
