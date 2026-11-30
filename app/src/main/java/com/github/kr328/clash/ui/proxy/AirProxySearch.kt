package com.github.kr328.clash.ui.proxy

import com.github.kr328.clash.ui.theme.tone
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.SearchField
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark

@Composable
internal fun AirProxySearch(
    query: String,
    onQuery: (String) -> Unit,
    onSearchFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val air = checkNotNull(LocalAirPalette.current)
    val fill = air.tone(when {
        air.oled -> Color(0xFF161616)
        LocalThemeDark.current -> Color(0xFF1B1B1B)
        else -> Color.White
    })
    SearchField(
        value = query,
        onValue = onQuery,
        hint = stringResource(R.string.proxy_search),
        modifier = modifier.fillMaxWidth().height(48.dp),
        flatFill = fill,
        onSearchFocus = onSearchFocus,
    )
}
