package com.github.kr328.clash.ui.subscriptions

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.Layout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFieldNotice
import com.github.kr328.clash.ui.components.FieldNoticeSeverity

@Composable
internal fun SubscriptionHttpWarning(address: String) {
    if (usesPlainHttp(address)) {
        Text(
            text = stringResource(R.string.subscription_http_warning),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun usesPlainHttp(address: String) = address.trim().startsWith("http://", ignoreCase = true)

/**
 * Air's floating sheet has no height animation of its own: a block that comes or goes unfolds on this one curve, so an
 * error arriving as the download's rows leave (or the reverse) moves the sheet once, not up and back down.
 */
internal val SheetFold = tween<IntSize>(200, easing = FastOutSlowInEasing)

@Composable
internal fun AirSubscriptionFieldNotices(
    address: String,
    error: String,
    hint: String,
    showHint: Boolean,
    /** A retry is under way: an error shown when it began stays, dimmed, until the outcome replaces it — no fold. */
    busy: Boolean = false,
    /** The error is shown elsewhere ([AirAddErrorOrActions]); here it only keeps the hint away. */
    errorElsewhere: Boolean = false,
) {
    val hasError = error.isNotEmpty()
    val held = heldError(error, busy)
    val dim by animateFloatAsState(if (busy && !hasError) 0.55f else 1f, tween(200), label = "Held subscription error")
    // Closer under an error, on the error's curve: switched at once, it nudged the sheet before the error unfolded.
    val warningGap by animateDpAsState(
        if (held.showing && !errorElsewhere) 6.dp else 8.dp,
        tween(200, easing = FastOutSlowInEasing),
        label = "Warning gap",
    )
    Column {
        if (!errorElsewhere) AnimatedVisibility(
            visible = held.showing,
            modifier = Modifier.graphicsLayer { alpha = dim },
            enter = expandVertically(SheetFold, expandFrom = Alignment.Top) + fadeIn(tween(150)),
            exit = shrinkVertically(SheetFold, shrinkTowards = Alignment.Top) + fadeOut(tween(110)),
            label = "Subscription error",
        ) {
            DuckerFieldNotice(
                FieldNoticeSeverity.Error,
                text = held.text.substringBefore('\n'),
                detail = held.text.substringAfter('\n', ""),
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        AnimatedVisibility(
            visible = usesPlainHttp(address),
            enter = expandVertically(SheetFold, expandFrom = Alignment.Top) + fadeIn(tween(150)),
            exit = shrinkVertically(SheetFold, shrinkTowards = Alignment.Top) + fadeOut(tween(110)),
            label = "Unencrypted subscription link",
        ) {
            DuckerFieldNotice(
                FieldNoticeSeverity.Warning,
                text = stringResource(R.string.subscription_http_warning_title),
                detail = stringResource(R.string.subscription_http_warning_detail),
                modifier = Modifier.padding(top = warningGap),
            )
        }

        // Not with an error, held ones included: it came in as the error dimmed, and went again when the error
        // returned. Folded, not dropped, and on the error's own curve, so the two trade their room in one move: dropped
        // at once (or on a shorter curve), the hint went first and the sheet dipped before it rose (the owner, 01.12).
        AnimatedVisibility(
            visible = showHint && !held.showing,
            enter = expandVertically(SheetFold, expandFrom = Alignment.Top) + fadeIn(tween(160)),
            exit = shrinkVertically(SheetFold, shrinkTowards = Alignment.Top) + fadeOut(tween(110)),
            label = "Subscription link hint",
        ) {
            Text(
                hint,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** An error as the subscription sheets show it: [text] keeps its words as it leaves and through a retry begun with it. */
private class HeldError(val showing: Boolean, val text: String)

@Composable
private fun heldError(error: String, busy: Boolean): HeldError {
    val hasError = error.isNotEmpty()
    // The error folding away keeps its words.
    val lastError = remember { arrayOf(error) }
    if (hasError) lastError[0] = error
    val held = remember { booleanArrayOf(false) }
    val showing = hasError || (busy && held[0])
    held[0] = showing
    return HeldError(showing, lastError[0])
}

/**
 * Air's add sheet: an error stands in the place of the paste, QR and file row, which returns once the link is edited, so
 * the sheet keeps its height. Unfolded under the field, it raised the sheet just after a leaving keyboard had lowered it
 * (the owner, 01.12: the error «на месте ряда кнопок»). The slot keeps the row's height, the card stretched to it, and
 * grows only for an error longer than the row; the row stays composed under the card, faded and taking no touch. A
 * retry begun with an error keeps it, dimmed, as under the field.
 */
@Composable
internal fun AirAddErrorOrActions(error: String, busy: Boolean, actions: @Composable () -> Unit) {
    val held = heldError(error, busy)
    val dim by animateFloatAsState(if (busy && error.isEmpty()) 0.55f else 1f, tween(200), label = "Held add error")
    val shown by animateFloatAsState(if (held.showing) 1f else 0f, tween(180), label = "Add error or actions")
    Layout(
        content = {
            Box(
                Modifier.graphicsLayer { alpha = 1f - shown }.then(
                    if (held.showing) Modifier.clearAndSetSemantics {}.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    } else Modifier,
                ),
            ) { actions() }
            if (held.showing || shown > 0f) {
                DuckerFieldNotice(
                    FieldNoticeSeverity.Error,
                    text = held.text.substringBefore('\n'),
                    detail = held.text.substringAfter('\n', ""),
                    modifier = Modifier.padding(vertical = 4.dp).graphicsLayer { alpha = shown * dim },
                    centered = true,
                )
            }
        },
    ) { measurables, constraints ->
        val row = measurables[0].measure(constraints)
        val notice = measurables.getOrNull(1)?.measure(
            constraints.copy(minHeight = row.height.coerceIn(constraints.minHeight, constraints.maxHeight)),
        )
        layout(row.width, maxOf(row.height, notice?.height ?: 0)) {
            row.place(0, 0)
            notice?.place(0, 0)
        }
    }
}
