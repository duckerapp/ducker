package com.github.kr328.clash.ui.components

import com.github.kr328.clash.ui.theme.tone
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.ui.theme.AirTravelColorSpring
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark

/** Same setting and typography in the proxy tab and the quick picker. */
@Composable
internal fun ProxySortToggle(sort: ProxySort, onSort: (ProxySort) -> Unit) {
    val byDelay = sort == ProxySort.Delay
    GlassTextButton(
        onClick = { onSort(if (byDelay) ProxySort.Default else ProxySort.Delay) },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Text(
            stringResource(if (byDelay) R.string.sort_delay else R.string.sort_default),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
internal fun AirProxySortButton(sort: ProxySort, enabled: Boolean, onSort: (ProxySort) -> Unit) {
    val ink = checkNotNull(LocalAirPalette.current).graphite
    val byDelay = sort == ProxySort.Delay
    val selected = LocalAirPalette.current.tone(if (LocalThemeDark.current) Color(0xFF272727) else Color(0xFFE6E6E6))
    val fill by animateColorAsState(
        targetValue = selected.copy(alpha = if (byDelay) 1f else 0f),
        animationSpec = AirTravelColorSpring,
        label = "Proxy sort fill",
    )

    Box(
        Modifier.minimumInteractiveComponentSize().size(36.dp)
            .clip(CircleShape).background(fill)
            .toggleable(
                value = byDelay,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { onSort(if (it) ProxySort.Delay else ProxySort.Default) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ArrowUpDown,
            contentDescription = stringResource(R.string.sort_delay),
            modifier = Modifier.size(20.dp),
            tint = ink.copy(alpha = if (enabled) 1f else 0.38f),
        )
    }
}

internal val ArrowUpDown = ImageVector.Builder("ArrowUpDown", 20.dp, 20.dp, 24f, 24f).path(
    stroke = SolidColor(Color.Black),
    // Air's one icon stroke at 20 dp (D-611), was 1.83 dp.
    strokeLineWidth = AirIconStroke.value * 24f / 20f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
) {
    moveTo(8f, 20f)
    lineTo(8f, 4f)
    moveTo(4f, 8f)
    lineTo(8f, 4f)
    lineTo(12f, 8f)
    moveTo(16f, 4f)
    lineTo(16f, 20f)
    moveTo(12f, 16f)
    lineTo(16f, 20f)
    lineTo(20f, 16f)
}.build()

/** Group latency check, with its existing TV focus behavior and progress state. */
@Composable
internal fun ProxyCheckButton(
    checking: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    compact: Boolean = false,
) {
    val label = stringResource(if (checking) R.string.checking else R.string.check_delay)
    val active = enabled && !checking
    val backdrop = LocalGlassBackdrop.current
    val fill = MaterialTheme.colorScheme.surfaceContainer
    val container = if (backdrop != null) Color.Transparent else fill
    // The pane glass: the round check swells under a finger as Home's buttons do.
    val swell = rememberGlassPress()
    val press = if (compact) {
        Modifier
            .glassPress(swell?.takeIf { active }, own = true)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (swell != null) null else ripple(bounded = false, radius = 24.dp),
                enabled = keepFocus(active), role = Role.Button, onClickLabel = label,
            ) { if (active) onClick() }
    } else {
        Modifier
            .glassPress(swell?.takeIf { active }, own = true)
            .glass(backdrop, GlassMaterial.Control, CircleShape, press = swell)
            .clip(CircleShape)
            .background(container)
            // Keep focus on the remote while a check is running. The pane glass answers with its swell, not a ripple.
            .clickable(
                interactionSource = null,
                indication = if (swell != null) null else LocalIndication.current,
                enabled = keepFocus(active), role = Role.Button, onClickLabel = label,
            ) { if (active) onClick() }
    }
    val indicator: @Composable () -> Unit = {
        ProxyCheckIndicator(
            checking = checking,
            icon = Symbols.VitalSigns,
            iconSize = if (compact) 18.dp else 20.dp,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled || checking) 1f else 0.4f),
        )
    }
    Box(
        modifier = modifier.size(size).then(press)
            .semantics(mergeDescendants = compact) {
                contentDescription = label
                if (!active) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (compact) {
            Box(
                Modifier.size(44.dp)
                    .then(
                        if (backdrop != null) Modifier.glass(backdrop, GlassMaterial.Control, CircleShape, press = swell)
                        else Modifier.airShadow(CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                    ),
                contentAlignment = Alignment.Center,
            ) { indicator() }
        } else {
            indicator()
        }
    }
}

@Composable
internal fun ProxyCheckIndicator(checking: Boolean, icon: ImageVector, iconSize: Dp, tint: Color) {
    if (checking) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
    } else {
        Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
    }
}
