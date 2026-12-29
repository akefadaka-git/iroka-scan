package com.iroka.scan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

data class AutoHideChromeState(
    val visible: Boolean,
    val onActivity: () -> Unit,
)

/** Transient workspace chrome that reappears on touch without consuming child gestures. */
@Composable
fun rememberAutoHideChrome(timeoutMillis: Long = 2_800L): AutoHideChromeState {
    var visible by rememberSaveable { mutableStateOf(true) }
    var activityCount by remember { mutableIntStateOf(0) }
    val onActivity = remember {
        {
            visible = true
            activityCount += 1
        }
    }

    LaunchedEffect(activityCount, timeoutMillis) {
        visible = true
        delay(timeoutMillis)
        visible = false
    }
    return AutoHideChromeState(visible = visible, onActivity = onActivity)
}

fun Modifier.observeAutoHideChrome(onActivity: () -> Unit): Modifier =
    pointerInput(onActivity) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed && !it.previousPressed }) onActivity()
            }
        }
    }
