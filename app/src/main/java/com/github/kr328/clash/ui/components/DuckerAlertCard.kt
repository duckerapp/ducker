package com.github.kr328.clash.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airAlertColors
import kotlinx.coroutines.delay

internal enum class AlertSeverity { Error, Warning, Info }

internal class AlertAction(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * The Air phone's one card for errors, warnings and tips: a status capsule, the text across the card's width, the
 * core's text folded under «Подробнее», then the actions. Air only: TV and glass keep their own cards.
 *
 * [primary] spans the card when [secondary] actions follow it, otherwise it is a compact capsule. [detail] must already
 * be scrubbed of node addresses: it is shown and copied as given (invariant 4).
 */
@Composable
internal fun DuckerAlertCard(
    severity: AlertSeverity,
    title: String?,
    text: String?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    primary: AlertAction? = null,
    secondary: List<AlertAction> = emptyList(),
    onDismiss: (() -> Unit)? = null,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val air = LocalAirPalette.current ?: return
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val dark = LocalThemeDark.current

    val (fill, ink) = when (severity) {
        AlertSeverity.Info -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
        else -> airAlertColors(dark, warning = severity == AlertSeverity.Warning).let { it.fill to it.ink }
    }
    val label = stringResource(
        when (severity) {
            AlertSeverity.Error -> R.string.alert_error
            AlertSeverity.Warning -> R.string.alert_warning
            AlertSeverity.Info -> R.string.alert_tip
        },
    )

    DuckerCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.height(24.dp).clip(CircleShape).background(fill).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(6.dp).background(ink, CircleShape))
                    Text(label, style = type.labelMedium, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                if (onDismiss != null) {
                    // 28 dp drawn; Compose widens a small target's touch area to 48 dp by itself.
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.dismiss), onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Symbols.Close, contentDescription = stringResource(R.string.dismiss),
                            tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (title != null) {
                Text(
                    title,
                    modifier = Modifier.padding(top = 10.dp),
                    style = type.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
            }
            if (text != null) {
                Text(
                    text,
                    modifier = Modifier.padding(top = if (title != null) 4.dp else 10.dp),
                    style = type.bodyMedium,
                    // A card without a title reads its text as the headline.
                    color = if (title != null) scheme.onSurfaceVariant else scheme.onSurface,
                )
            }
            extra()

            if (!detail.isNullOrBlank()) AlertDetail(detail)

            if (primary != null || secondary.isNotEmpty()) {
                Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    primary?.let {
                        AlertButton(
                            it, air.proxySelectionBadge, air.onProxySelectionBadge, 44.dp, type.labelLarge,
                            if (secondary.isEmpty()) Modifier else Modifier.fillMaxWidth(),
                        )
                    }
                    if (secondary.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            secondary.forEach {
                                AlertButton(
                                    it, scheme.surfaceContainerHigh, scheme.onSurface, 42.dp,
                                    type.labelMedium.copy(fontWeight = FontWeight.Medium), Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertDetail(detail: String) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var open by rememberSaveable(detail) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(200), label = "alertDetailChevron")

    Row(
        Modifier.padding(top = 8.dp).clip(CircleShape)
            .clickable(role = Role.Button) { open = !open }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.announcement_read_more), style = type.labelMedium, color = scheme.onSurfaceVariant)
        Icon(
            Symbols.KeyboardArrowDown, contentDescription = null, tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = turn },
        )
    }

    AnimatedVisibility(
        visible = open,
        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(100)),
    ) {
        Column(
            Modifier.padding(top = 6.dp).fillMaxWidth()
                .clip(RoundedCornerShape(14.dp)).background(scheme.surfaceContainerHigh).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(detail, style = type.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp, fontFamily = FontFamily.Monospace), color = scheme.onSurfaceVariant)
            CopyButton(detail, Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun CopyButton(text: String, modifier: Modifier) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    Row(
        modifier.clip(CircleShape)
            .clickable(role = Role.Button) {
                // A clip the system refuses is no reason to fall: the label just stays.
                copied = runCatching {
                    context.getSystemService(ClipboardManager::class.java)!!.setPrimaryClip(ClipData.newPlainText("ducker", text))
                }.isSuccess
            }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Symbols.ContentCopy, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(
            stringResource(if (copied) R.string.share_copied else R.string.config_menu_copy),
            style = MaterialTheme.typography.labelMedium, color = scheme.onSurface,
        )
    }
}

@Composable
private fun AlertButton(
    action: AlertAction,
    container: Color,
    content: Color,
    height: androidx.compose.ui.unit.Dp,
    style: androidx.compose.ui.text.TextStyle,
    modifier: Modifier,
) {
    Box(
        modifier.heightIn(min = height).clip(CircleShape).background(container)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .padding(horizontal = if (height == 44.dp) 20.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitLabel(action.label, style, color = content)
    }
}

