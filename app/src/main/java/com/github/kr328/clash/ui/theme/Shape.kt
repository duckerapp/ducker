package com.github.kr328.clash.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

internal val AirCardCorner = 28.dp
internal val AirNestedCorner = 20.dp
internal val AirNestedShape = RoundedCornerShape(AirNestedCorner)
internal val AirSheetShape = RoundedCornerShape(topStart = AirCardCorner, topEnd = AirCardCorner)
internal val AirFloatingSheetShape = RoundedCornerShape(AirCardCorner)
internal val AirSheetGroupShape = RoundedCornerShape(22.dp)
internal val AirCompactTileShape = RoundedCornerShape(18.dp)
internal val AirProxyTileShape = RoundedCornerShape(19.dp)
internal val AirCompactFieldShape = RoundedCornerShape(16.dp)
internal val AirFieldNoticeShape = RoundedCornerShape(14.dp)

internal val AirShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = AirNestedShape,
    large = RoundedCornerShape(AirCardCorner),
    extraLarge = RoundedCornerShape(AirCardCorner),
)
