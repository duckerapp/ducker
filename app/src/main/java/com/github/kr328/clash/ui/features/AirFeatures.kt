package com.github.kr328.clash.ui.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.ui.components.FitLabel
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.NetworkKind
import com.github.kr328.clash.service.model.ShareState
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets

/**
 * Air's «Возможности» (D-608): the three tools as cards with their live state, the mobile network across the top and
 * the two others side by side under it. Each card opens its page.
 */
@Composable
internal fun AirFeaturesScreen(
    share: ShareState,
    mobile: MobilePage,
    /** Open connections while the VPN runs; null while it does not. */
    connections: Int?,
    onMobile: () -> Unit,
    onConnections: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val on = stringResource(R.string.features_on)
    val off = stringResource(R.string.features_off)
    val separator = stringResource(R.string.separator)

    Column(
        modifier.fillMaxSize().screenInsets().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navigationRoom()),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
    ) {
        ScreenHeader(stringResource(R.string.features), onBack = onBack, modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap))

        val settings = mobile.settings
        val name = mobile.profileName?.asName()
        val network = when (settings.now) {
            NetworkKind.Wifi -> stringResource(R.string.mobile_wifi)
            NetworkKind.Mobile -> stringResource(R.string.features_lte)
            else -> null
        }
        FeatureCard(
            icon = Symbols.CellWifi,
            title = stringResource(R.string.mobile),
            subtitle = when {
                !settings.on -> stringResource(R.string.features_mobile_pick)
                name == null -> stringResource(R.string.mobile_card_no_profile)
                settings.nodes.isEmpty() -> name
                else -> pluralStringResource(R.plurals.mobile_card_nodes, settings.nodes.size, name, settings.nodes.size)
            },
            badge = if (settings.on) listOfNotNull(on, network).joinToString(separator) else off,
            badgeOn = settings.on,
            wide = true,
            onClick = onMobile,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(FeatureGap)) {
            FeatureCard(
                icon = Symbols.Lan,
                title = stringResource(R.string.connections),
                subtitle = stringResource(R.string.features_connections_short),
                // A count only: before the first reading, or with the VPN off, 0 (the owner, 29.11).
                badge = formatCount(connections ?: 0),
                badgeOn = true,
                onClick = onConnections,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FeatureCard(
                icon = Symbols.WifiTethering,
                title = stringResource(R.string.share),
                subtitle = if (share.on && share.address.isNotEmpty()) "${share.address}:${share.port}"
                else stringResource(R.string.features_share_short),
                // The address on one line (the owner, 29.11): tight figures, shrinking a little if it still does not fit.
                address = share.on && share.address.isNotEmpty(),
                badge = if (share.on) on else off,
                badgeOn = share.on,
                onClick = onShare,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

/** A feature's card: its icon and live badge on top, its name and one line under them; [wide], all on one row. */
@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    badgeOn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    wide: Boolean = false,
    address: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val text: @Composable (Modifier) -> Unit = { textModifier ->
        Column(textModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (address) FitLabel(
                subtitle,
                MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum", letterSpacing = (-0.3).sp),
                color = scheme.onSurfaceVariant,
            )
            else Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = if (wide) 1 else 2, overflow = TextOverflow.Ellipsis)
        }
    }
    val card = modifier.featureCard().clickable(role = Role.Button, onClick = onClick).padding(FeaturePadding)
    if (wide) {
        Row(card.heightIn(min = 84.dp - FeaturePadding * 2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureIcon(icon)
            text(Modifier.weight(1f))
            StatusBadge(badge, Modifier.align(Alignment.Top), on = badgeOn)
        }
    } else {
        Column(card) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                FeatureIcon(icon, 36.dp)
                Spacer(Modifier.weight(1f))
                StatusBadge(badge, on = badgeOn)
            }
            // The titles level across the row, under the icons, whatever their lines below (the owner, 29.11).
            Spacer(Modifier.height(14.dp))
            text(Modifier.fillMaxWidth())
        }
    }
}
