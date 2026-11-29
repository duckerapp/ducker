package com.github.kr328.clash.ui.subscriptions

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
) {
    val hasError = error.isNotEmpty()
    // The error folding away keeps its words.
    val lastError = remember { arrayOf(error) }
    if (hasError) lastError[0] = error
    val held = remember { booleanArrayOf(false) }
    val showing = hasError || (busy && held[0])
    held[0] = showing
    val dim by animateFloatAsState(if (busy && !hasError) 0.55f else 1f, tween(200), label = "Held subscription error")
    Column {
        AnimatedVisibility(
            visible = showing,
            modifier = Modifier.graphicsLayer { alpha = dim },
            enter = expandVertically(SheetFold, expandFrom = Alignment.Top) + fadeIn(tween(150)),
            exit = shrinkVertically(SheetFold, shrinkTowards = Alignment.Top) + fadeOut(tween(110)),
            label = "Subscription error",
        ) {
            DuckerFieldNotice(
                FieldNoticeSeverity.Error,
                text = lastError[0].substringBefore('\n'),
                detail = lastError[0].substringAfter('\n', ""),
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        AnimatedVisibility(
            visible = usesPlainHttp(address),
            enter = expandVertically(tween(200, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
                fadeIn(tween(150)),
            exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
                fadeOut(tween(110)),
            label = "Unencrypted subscription link",
        ) {
            DuckerFieldNotice(
                FieldNoticeSeverity.Warning,
                text = stringResource(R.string.subscription_http_warning_title),
                detail = stringResource(R.string.subscription_http_warning_detail),
                modifier = Modifier.padding(top = if (hasError) 6.dp else 8.dp),
            )
        }

        if (!hasError) {
            AnimatedVisibility(
                visible = showHint,
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
                    fadeIn(tween(160)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
                    fadeOut(tween(110)),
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
}
