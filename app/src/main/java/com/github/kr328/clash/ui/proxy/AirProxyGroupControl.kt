package com.github.kr328.clash.ui.proxy

import com.github.kr328.clash.ui.theme.tone
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.github.kr328.clash.ui.components.AirIconStroke
import com.github.kr328.clash.ui.components.AirIconFullSize
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.ProxyCheckIndicator
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark

private val ControlHeight = 32.dp
private val GlyphSize = 15.dp
private const val Damping = 0.80f
private const val Stiffness = 380f
private val SpringFloat = spring<Float>(dampingRatio = Damping, stiffness = Stiffness)
private val SpringSize = spring<IntSize>(dampingRatio = Damping, stiffness = Stiffness)

@Composable
internal fun AirProxyGroupControl(
    open: Boolean,
    checking: Boolean,
    checkEnabled: Boolean,
    onExpand: () -> Unit,
    onCheck: () -> Unit,
) {
    val ink = checkNotNull(LocalAirPalette.current).graphite
    val fill = LocalAirPalette.current.tone(if (LocalThemeDark.current) Color(0xFF272727) else Color(0xFFF1F1F1))
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = SpringFloat,
        label = "Proxy group chevron",
    )

    Row(Modifier.height(ControlHeight).clip(CircleShape).background(fill), verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(
            visible = open,
            enter = expandHorizontally(SpringSize, expandFrom = Alignment.End) +
                fadeIn(SpringFloat) + scaleIn(SpringFloat, initialScale = 0.85f),
            exit = shrinkHorizontally(SpringSize, shrinkTowards = Alignment.End) + fadeOut(SpringFloat),
        ) {
            val label = stringResource(if (checking) R.string.checking else R.string.check_delay)
            val tapping = if (open) {
                Modifier.clickable(
                    interactionSource = null,
                    indication = ripple(bounded = true),
                    enabled = checkEnabled && !checking,
                    role = Role.Button,
                    onClick = onCheck,
                ).semantics { contentDescription = label }
            } else Modifier
            Row {
                Box(
                    Modifier.size(ControlHeight).clip(CircleShape).then(tapping),
                    contentAlignment = Alignment.Center,
                ) {
                    ProxyCheckIndicator(
                        checking = checking,
                        icon = PingGlyph,
                        iconSize = GlyphSize,
                        tint = ink.copy(alpha = if (checkEnabled || checking) 1f else 0.4f),
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }
        // A direct target beats the ping's expanded touch bounds. The header supplies the accessible action.
        Box(
            Modifier.size(ControlHeight).clip(CircleShape).focusProperties { canFocus = false }
                .clickable(interactionSource = null, indication = ripple(bounded = true), onClick = onExpand)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ChevronGlyph,
                contentDescription = null,
                modifier = Modifier.size(GlyphSize).graphicsLayer { rotationZ = rotation },
                tint = ink,
            )
        }
    }
}

private val ChevronGlyph = controlGlyph("Proxy chevron") {
    moveTo(6.5f, 9.25f)
    lineTo(12f, 14.75f)
    lineTo(17.5f, 9.25f)
}

private val PulsePath: PathBuilder.() -> Unit = {
    moveTo(2f, 12f)
    lineTo(6.5f, 12f)
    lineTo(9.5f, 6.5f)
    lineTo(14f, 17.5f)
    lineTo(17f, 12f)
    lineTo(22f, 12f)
}

private val PingGlyph = controlGlyph("Proxy pulse", PulsePath)

/**
 * The same pulse as an 18 dp symbol: «Все узлы» on Home draws it where its lightning was, at the stroke an Air symbol
 * of that size gets (D-611, scaled below [AirIconFullSize]).
 */
internal val PingSymbol: ImageVector = ImageVector.Builder("Ping", 18.dp, 18.dp, 24f, 24f).path(
    stroke = SolidColor(Color.Black),
    strokeLineWidth = AirIconStroke.value * 24f / AirIconFullSize.value,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = PulsePath,
).build()

private fun controlGlyph(name: String, nodes: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, GlyphSize, GlyphSize, 24f, 24f).path(
        stroke = SolidColor(Color.Black),
        // Air's one icon stroke (D-611) at the glyph's size, was 1.5 dp.
        strokeLineWidth = AirIconStroke.value * 24f / GlyphSize.value,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = nodes,
    ).build()
