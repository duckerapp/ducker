package com.github.kr328.clash.ui.features

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.github.kr328.clash.ui.components.FitLabel
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.indication
import androidx.compose.material3.ripple
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.ShareState
import com.github.kr328.clash.ui.components.DuckerSwitch
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airHairline
import kotlinx.coroutines.delay

/**
 * Air's «Раздача по Wi-Fi» (D-608): the switch with what sharing gives, then the address as two tiles to copy and the
 * login as values to copy, and the long explanation folded under «Как подключить другое устройство».
 */
@Composable
internal fun AirShareScreen(
    state: ShareState,
    onTurn: (Boolean) -> Unit,
    onPassword: (Boolean) -> Unit,
    onNewPassword: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val usable = state.running && !state.closed
    // Which value was copied last, shown as «Скопировано» for a moment; a count, so a second copy restarts it.
    var copied by remember { mutableStateOf<String?>(null) }
    var copies by remember { mutableIntStateOf(0) }
    LaunchedEffect(copies) {
        if (copies == 0) return@LaunchedEffect
        delay(COPIED_MS)
        copied = null
    }
    val context = LocalContext.current
    val copy: (String, String) -> Unit = { label, value ->
        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, value))
        copied = label
        copies++
    }

    Column(
        modifier.fillMaxSize().screenInsets().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navigationRoom()),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
    ) {
        ScreenHeader(stringResource(R.string.share), onBack = onBack, modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap))

        // Under the title a few words: why it is grey or stopped, or how it shares; off and ready, what it gives goes
        // under the card in gray, so the title and «Через VPN» stay one line each (the owner, 29.11).
        val note = when {
            !state.running -> R.string.share_needs_vpn
            state.closed -> R.string.share_closed
            state.on -> if (state.own) R.string.share_own else R.string.share_wifi
            state.stopped == ShareState.Stop.NetworkChanged -> R.string.share_network_changed
            state.stopped == ShareState.Stop.NoNetwork -> R.string.share_no_network
            state.stopped == ShareState.Stop.Failed -> R.string.share_failed
            else -> R.string.share_wifi
        }
        ToggleCard(
            icon = Symbols.WifiTethering,
            title = stringResource(R.string.share_switch),
            subtitle = stringResource(note),
            subtitleError = state.stopped != null && !state.on,
            checked = state.on,
            enabled = usable,
            onChange = onTurn,
        )

        if (usable && !state.on) Text(
            stringResource(R.string.share_hint),
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )

        if (state.on) {
            Column(Modifier.fillMaxWidth().featureCard().padding(FeaturePadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val address = stringResource(R.string.share_address)
                val port = stringResource(R.string.share_port)
                // The values alone: «Скопировать IP:Порт» under them says which is which (the owner, 29.11).
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyTile(address, state.address, copied == address, Modifier.weight(1.8f)) { copy(address, state.address) }
                    CopyTile(port, state.port.toString(), copied == port, Modifier.weight(1f)) { copy(port, state.port.toString()) }
                }
                val both = stringResource(R.string.share_copy_both)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
                        .clickable(role = Role.Button) { copy(both, "${state.address}:${state.port}") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(if (copied == both) Symbols.Check else Symbols.ContentCopy, null, Modifier.size(16.dp), tint = scheme.onSurface)
                    Text(
                        if (copied == both) stringResource(R.string.share_copied) else both,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = scheme.onSurface,
                    )
                }
            }

            if (!state.own) Column(Modifier.fillMaxWidth().featureCard()) {
                ToggleRow(
                    icon = Symbols.Lock,
                    title = stringResource(R.string.share_password),
                    subtitle = stringResource(if (state.password) R.string.share_password_hint else R.string.share_password_off),
                    subtitleError = !state.password,
                    checked = state.password,
                    enabled = true,
                    onChange = onPassword,
                )
                if (state.locked) {
                    val divider = airHairline(LocalThemeDark.current)
                    val login = stringResource(R.string.share_login)
                    val secret = stringResource(R.string.share_secret)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = divider)
                    ValueRow(login, state.login, copied == login) { copy(login, state.login) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = divider)
                    ValueRow(secret, state.secret, copied == secret, onRefresh = onNewPassword) { copy(secret, state.secret) }
                }
            }

            HowToConnect(state.locked)
        }
    }
}

@Composable
private fun ToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleError: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxWidth().featureCard()) {
        ToggleRow(icon, title, subtitle, subtitleError, checked, enabled, onChange)
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleError: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = FeaturePadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FeatureIcon(icon, 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (subtitleError) scheme.error else scheme.onSurfaceVariant)
        }
        DuckerSwitch(checked = checked, enabled = enabled)
    }
}

/** A value to enter on the other device as a tile, its copy mark beside it: a tap copies it, a check says so for a moment. */
@Composable
private fun CopyTile(label: String, value: String, copied: Boolean, modifier: Modifier, onCopy: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.heightIn(min = 44.dp).clip(TileShape).background(scheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.share_copy), onClick = onCopy)
            .semantics { contentDescription = "$label $value" }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        FitLabel(value, MachineValue.copy(fontWeight = FontWeight.SemiBold), Modifier.weight(1f, fill = false), color = scheme.onSurface)
        Icon(if (copied) Symbols.Check else Symbols.ContentCopy, null, Modifier.size(15.dp), tint = scheme.onSurfaceVariant)
    }
}

/** «Логин» and «Пароль»: the value on a capsule to copy, the password with a round «Новый пароль» before it (the owner, 29.11). */
@Composable
private fun ValueRow(label: String, value: String, copied: Boolean, onRefresh: (() -> Unit)? = null, onCopy: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        if (onRefresh != null) Box(
            Modifier.size(32.dp).clip(CircleShape).background(scheme.surfaceContainerHigh).clickable(role = Role.Button, onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Symbols.Refresh, stringResource(R.string.share_new_password), Modifier.size(18.dp), tint = scheme.onSurface)
        }
        Row(
            Modifier.heightIn(min = 32.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.share_copy), onClick = onCopy)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(if (copied) stringResource(R.string.share_copied) else value, style = MachineValue.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1)
            Icon(if (copied) Symbols.Check else Symbols.ContentCopy, null, Modifier.size(15.dp), tint = scheme.onSurfaceVariant)
        }
    }
}

/** The second device's setup, folded: the page is short until it is wanted. */
@Composable
private fun HowToConnect(locked: Boolean) {
    val scheme = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(220), label = "How chevron")
    // The press as a group's header on «Прокси» shows it: a neat oval inset from the card's edges, not the whole plate.
    val press = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().featureCard()) {
        Box {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    .clickable(interactionSource = press, indication = null, role = Role.Button) { open = !open }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Symbols.Info, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                Text(stringResource(R.string.share_how_title), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = scheme.onSurface)
                Icon(Symbols.KeyboardArrowDown, null, Modifier.size(14.dp).graphicsLayer { rotationZ = turn }, tint = scheme.onSurfaceVariant)
            }
            Box(Modifier.matchParentSize().padding(horizontal = 6.dp, vertical = 4.dp).clip(CircleShape).indication(press, ripple()))
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(220)) + fadeIn(tween(160, delayMillis = 40)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(90)),
            label = "How to connect",
        ) {
            Column(Modifier.padding(start = 44.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.share_how), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                // Android's proxy settings hold only an address and a port; apps give up on the login (D-463).
                if (locked) Text(stringResource(R.string.share_browser_only), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

private val TileShape = RoundedCornerShape(18.dp)
/** Monospace digits centred in their line, without the font's padding: centred in a capsule to the eye (the owner, 29.11). */
private val MachineValue @Composable get() = MaterialTheme.typography.bodyLarge.copy(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
    fontSize = 14.sp,
    lineHeight = 18.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)
private const val COPIED_MS = 1_500L
