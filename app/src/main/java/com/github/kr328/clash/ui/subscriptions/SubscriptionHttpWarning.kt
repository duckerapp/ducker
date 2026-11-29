package com.github.kr328.clash.ui.subscriptions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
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

@Composable
internal fun AirSubscriptionFieldNotices(
    address: String,
    error: String,
    hint: String,
    showHint: Boolean,
) {
    val hasError = error.isNotEmpty()
    Column {
        if (hasError) {
            DuckerFieldNotice(
                FieldNoticeSeverity.Error,
                text = error.substringBefore('\n'),
                detail = error.substringAfter('\n', ""),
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
