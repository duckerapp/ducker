package com.github.kr328.clash.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.ui.theme.AirFieldNoticeShape
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airFieldNoticeColors

internal enum class FieldNoticeSeverity { Error, Warning }

@Composable
internal fun DuckerFieldNotice(
    severity: FieldNoticeSeverity,
    text: String,
    modifier: Modifier = Modifier,
    detail: String = "",
    /** Stretched taller than its text (a slot it stands in): the text in the middle, not at the top. */
    centered: Boolean = false,
) {
    val warning = severity == FieldNoticeSeverity.Warning
    val colors = airFieldNoticeColors(dark = LocalThemeDark.current, warning = warning)
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp)
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier.fillMaxWidth().clip(AirFieldNoticeShape).background(colors.fill)
            .then(if (warning) Modifier.clickable(role = Role.Button) { expanded = !expanded } else Modifier)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                if (warning) Symbols.WarningAmber else Symbols.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.padding(top = 1.dp).size(16.dp),
                tint = colors.ink,
            )
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = style,
                fontWeight = if (warning) FontWeight.Medium else FontWeight.Normal,
                color = colors.ink,
                maxLines = if (warning) 1 else Int.MAX_VALUE,
                softWrap = !warning,
                overflow = TextOverflow.Ellipsis,
            )
            if (warning) {
                val rotation by animateFloatAsState(
                    if (expanded) 180f else 0f,
                    tween(200, easing = FastOutSlowInEasing),
                    label = "Field warning chevron",
                )
                Icon(
                    Symbols.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp).align(Alignment.CenterVertically)
                        .graphicsLayer { rotationZ = rotation },
                    tint = colors.ink,
                )
            }
        }

        if (warning) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
                    fadeIn(tween(150)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
                    fadeOut(tween(110)),
                label = "Field warning details",
            ) {
                Text(detail, Modifier.padding(start = 24.dp, top = 4.dp), style = style, color = colors.ink)
            }
        } else if (detail.isNotBlank()) {
            Text(detail, Modifier.padding(start = 24.dp, top = 4.dp), style = style, color = colors.ink)
        }
    }
}
