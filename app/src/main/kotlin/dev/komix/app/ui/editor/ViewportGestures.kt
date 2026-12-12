package dev.komix.app.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

internal fun Modifier.pageViewportGestures(onTransform: (focus: Offset, zoom: Float, pan: Offset) -> Unit): Modifier =
    pointerInput(onTransform) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var transforming = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressedTouches = event.changes.count { it.pressed && it.type == PointerType.Touch }
                if (pressedTouches >= 2) {
                    transforming = true
                    val zoom = event.calculateZoom()
                    val pan = event.calculatePan()
                    if (zoom != 1f || pan != Offset.Zero) {
                        onTransform(event.calculateCentroid(), zoom, pan)
                    }
                }
                if (transforming) {
                    event.changes.forEach { change ->
                        if (change.positionChanged()) change.consume()
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
