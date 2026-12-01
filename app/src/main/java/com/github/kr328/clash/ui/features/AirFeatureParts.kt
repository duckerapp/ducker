package com.github.kr328.clash.ui.features

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.github.kr328.clash.ui.components.Icon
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
import com.github.kr328.clash.ui.components.drawDuckerSoftShadow
import com.github.kr328.clash.ui.theme.LocalThemeDark
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.github.kr328.clash.ui.theme.AirFieldNoticeColors
import com.github.kr328.clash.ui.theme.AirOledEdge
import com.github.kr328.clash.ui.theme.LocalAirPalette

/** The Air features pages' card: Home's and Settings' surface at a 24 dp corner. */
internal val FeatureCardCorner = 24.dp
internal val FeatureCardShape = RoundedCornerShape(FeatureCardCorner)

/** Gap between the cards of a features page and between the tiles of a row. */
internal val FeatureGap = 10.dp

/** Inside a card or a tile. */
internal val FeaturePadding = 14.dp

/** [shape] — a smaller card's own corner, as the log's export tiles (D-621). */
@Composable
internal fun Modifier.featureCard(shape: Shape = FeatureCardShape): Modifier {
    val oled = LocalAirPalette.current?.oled == true
    return duckerSoftShadow(shape).clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
        .then(if (oled) Modifier.border(1.dp, AirOledEdge, shape) else Modifier)
}

/**
 * One row's slice of a [featureCard] that a lazy list draws row by row, so hundreds of rows stay lazy: the first slice
 * takes the top corners, the last the bottom ones. Each draws its share of the card's shadow from a card that runs
 * past its own edges, so the slices join into one card without seams.
 */
@Composable
internal fun Modifier.featureCardPart(first: Boolean, last: Boolean): Modifier {
    val air = LocalAirPalette.current
    val shadow = air != null && !LocalThemeDark.current
    val oled = air?.oled == true
    val fill = MaterialTheme.colorScheme.surfaceContainer
    val shape = when {
        first && last -> FeatureCardShape
        first -> RoundedCornerShape(topStart = FeatureCardCorner, topEnd = FeatureCardCorner)
        last -> RoundedCornerShape(bottomStart = FeatureCardCorner, bottomEnd = FeatureCardCorner)
        else -> RectangleShape
    }
    return drawBehind {
        val corner = FeatureCardCorner.toPx()
        // Past the shadow's blur, so a middle slice's sides are as dark as the card's.
        val reach = 64.dp.toPx()
        val card = Rect(0f, if (first) 0f else -reach, size.width, if (last) size.height else size.height + reach)
        val far = size.width + reach
        if (shadow) clipRect(-reach, if (first) -reach else 0f, far, if (last) size.height + reach else size.height) {
            drawDuckerSoftShadow(card, corner)
        }
        clipRect(-reach, 0f, far, size.height) {
            drawRoundRect(fill, card.topLeft, card.size, CornerRadius(corner))
            if (oled) {
                val edge = 1.dp.toPx()
                drawRoundRect(
                    AirOledEdge, card.topLeft + Offset(edge / 2, edge / 2), Size(card.width - edge, card.height - edge),
                    CornerRadius(corner - edge / 2), style = Stroke(edge),
                )
            }
        }
    }.clip(shape)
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
internal fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    on: Boolean = false,
    /** A warning's or an error's hue ([airFieldNoticeColors]) in place of the gray, without the dot. */
    tint: AirFieldNoticeColors? = null,
    /** Only the green dot on the gray badge: a state beside values, as the update sheet's «Через VPN». */
    dot: Boolean = false,
    /** The value in the text's own ink: the badge that names the thing, as the update sheet's version. */
    strong: Boolean = false,
) {
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    val ink = tint?.ink ?: if (on && air != null) air.positive else if (strong) scheme.onSurface else scheme.onSurfaceVariant
    val fill = tint?.fill ?: if (on && air != null) air.positive.copy(alpha = 0.12f) else scheme.surfaceContainerHigh
    Row(
        modifier.heightIn(min = 24.dp).background(fill, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (on || dot) Box(Modifier.size(6.dp).background(if (dot && !on && air != null) air.positive else ink, CircleShape))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
    }
}

/** The round «?» at the right of an Air page's title: the page's explanation in a sheet. */
@Composable
internal fun AirHelpButton(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.minimumInteractiveComponentSize().size(36.dp).duckerSoftShadow(CircleShape).clip(CircleShape)
            .background(scheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text("?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
    }
}
