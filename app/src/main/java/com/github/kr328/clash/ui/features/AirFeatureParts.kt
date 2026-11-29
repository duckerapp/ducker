package com.github.kr328.clash.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.theme.AirOledEdge
import com.github.kr328.clash.ui.theme.LocalAirPalette

/** The Air features pages' card: Home's and Settings' surface at a 24 dp corner. */
internal val FeatureCardShape = RoundedCornerShape(24.dp)

/** Gap between the cards of a features page and between the tiles of a row. */
internal val FeatureGap = 10.dp

/** Inside a card or a tile. */
internal val FeaturePadding = 14.dp

@Composable
internal fun Modifier.featureCard(): Modifier {
    val oled = LocalAirPalette.current?.oled == true
    return duckerSoftShadow(FeatureCardShape).clip(FeatureCardShape).background(MaterialTheme.colorScheme.surfaceContainer)
        .then(if (oled) Modifier.border(1.dp, AirOledEdge, FeatureCardShape) else Modifier)
}

/** A card's icon on its own small circle, as the concept's tiles have it. */
@Composable
internal fun FeatureIcon(icon: ImageVector, size: Dp = 40.dp) {
    Box(Modifier.size(size).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * A live state on a card: «Вкл · LTE», a count. [on] — in Air's positive green with a dot, as a running thing;
 * otherwise the quiet gray of a value.
 */
@Composable
internal fun StatusBadge(text: String, modifier: Modifier = Modifier, on: Boolean = false) {
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    val ink = if (on && air != null) air.positive else scheme.onSurfaceVariant
    val fill = if (on && air != null) air.positive.copy(alpha = 0.12f) else scheme.surfaceContainerHigh
    Row(
        modifier.heightIn(min = 24.dp).background(fill, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (on) Box(Modifier.size(6.dp).background(ink, CircleShape))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
    }
}
