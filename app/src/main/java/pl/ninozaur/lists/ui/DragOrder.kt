package pl.ninozaur.lists.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import pl.ninozaur.lists.R

/**
 * Rows the user reorders by dragging: by the handle at once, or anywhere after a long press.
 * Meant to sit in one item of [listState]'s LazyColumn, which scrolls when the dragged row
 * nears its top or bottom edge. [onMoved] gets the new order when the row is let go.
 */
@Composable
fun <T> DragOrder(
  items: List<T>,
  key: (T) -> Any,
  listState: LazyListState,
  /** The list's top and bottom on screen, for scrolling at the edges. */
  viewport: Rect,
  onMoved: (List<T>) -> Unit,
  /** Tapping a row, if rows do something when tapped. */
  onClick: ((T) -> Unit)? = null,
  /** Drawn before the label, like a logo. */
  leading: (@Composable (T) -> Unit)? = null,
  label: @Composable (T) -> String,
) {
  val rows = remember(items) { items.toMutableStateList() }
  var dragged by remember { mutableStateOf<Any?>(null) }
  var offset by remember { mutableFloatStateOf(0f) }
  var pointerY by remember { mutableFloatStateOf(0f) }
  val rowTops = remember { mutableMapOf<Any, Float>() }
  val rowHeight = with(LocalDensity.current) { 52.dp.toPx() }
  val edge = with(LocalDensity.current) { 72.dp.toPx() }
  val haptics = LocalHapticFeedback.current

  // Moves the dragged row by dy, swapping it past neighbours it crosses halfway.
  fun dragBy(dy: Float) {
    val k = dragged ?: return
    offset += dy
    var i = rows.indexOfFirst { key(it) == k }
    while (offset > rowHeight / 2 && i < rows.lastIndex) {
      rows.add(i + 1, rows.removeAt(i)); i++; offset -= rowHeight
      haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    while (offset < -rowHeight / 2 && i > 0) {
      rows.add(i - 1, rows.removeAt(i)); i--; offset += rowHeight
      haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
  }

  // Near an edge of the screen, scroll and keep the row under the finger.
  LaunchedEffect(dragged != null) {
    while (dragged != null) {
      val top = viewport.top; val bottom = viewport.bottom
      val speed = when {
        pointerY < top + edge -> -((top + edge - pointerY) / edge).coerceIn(0f, 1f) * 24f
        pointerY > bottom - edge -> ((pointerY - bottom + edge) / edge).coerceIn(0f, 1f) * 24f
        else -> 0f
      }
      if (speed != 0f) dragBy(listState.scrollBy(speed))
      delay(16)
    }
  }

  Column {
    for (item in rows) {
      key(key(item)) {
        val k = key(item)
        val isDragged = dragged == k
        fun start(at: Offset) {
          dragged = k; offset = 0f; pointerY = (rowTops[k] ?: 0f) + at.y
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val gestures: suspend PointerInputScope.(Boolean) -> Unit = { longPress ->
          val onDrag = { change: androidx.compose.ui.input.pointer.PointerInputChange, d: Offset ->
            change.consume(); pointerY = (rowTops[k] ?: 0f) + change.position.y; dragBy(d.y)
          }
          val end = { dragged = null; offset = 0f; onMoved(rows.toList()) }
          if (longPress) detectDragGesturesAfterLongPress(::start, end, end, onDrag)
          else detectDragGestures(::start, end, end, onDrag)
        }
        Surface(
          Modifier.fillMaxWidth().height(52.dp)
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer { translationY = if (isDragged) offset else 0f }
            .then(if (isDragged) Modifier.shadow(6.dp, RoundedCornerShape(12.dp)) else Modifier)
            .onGloballyPositioned { rowTops[k] = it.positionInRoot().y }
            .then(if (onClick != null) Modifier.clickable { onClick(item) } else Modifier)
            .pointerInput(k) { gestures(true) },
          shape = RoundedCornerShape(12.dp),
          color = if (isDragged) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        ) {
          Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.let { it(item); Spacer(Modifier.width(12.dp)) }
            Text(label(item), Modifier.weight(1f))
            Box(Modifier.size(52.dp).pointerInput(k) { gestures(false) }, contentAlignment = Alignment.Center) {
              Icon(Icons.Default.DragIndicator, stringResource(R.string.drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}
