package com.github.kr328.clash.ui.components

import com.github.kr328.clash.ui.theme.tone
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import com.github.kr328.clash.ui.theme.BackdropTone
import com.github.kr328.clash.ui.theme.AirOledEdge
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airSheetControl
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.annotation.DrawableRes
import java.net.URLDecoder
import java.util.Base64
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.shadow.ShadowContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import coil3.compose.AsyncImage
import com.github.kr328.clash.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.shape.RoundedCornerShape

/** Vertical insets arrive in the modifier from HomeActivity's Scaffold. */
@Composable
fun Modifier.screenInsets(): Modifier = windowInsetsPadding(
    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
).focusGroup().semantics { isTraversalGroup = true }

/** The custom subscription backing shares the cards' light direction and softness. */
internal val DuckerCardShadow = Shadow(
    radius = 8.dp,
    color = Color.Black.copy(alpha = 0.10f),
    offset = DpOffset(0.dp, 3.dp),
)

/** Room for [DuckerCardShadow] around a faded layer: below full alpha it draws offscreen, cut to its bounds. */
internal val DuckerShadowOutsets = LayerOutsets(left = 12.dp, top = 12.dp, right = 12.dp, bottom = 12.dp)

/**
 * The OLED theme makes a surface as black as the screen behind it, and no shadow shows on black:
 * there the surface keeps the hairline it had before the soft shadows. [fill] — the surface's color.
 */
@Composable
internal fun airEdge(fill: Color = MaterialTheme.colorScheme.surface): BorderStroke? {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current

    return if (fill == scheme.background && (air == null || air.oled)) {
        BorderStroke(1.dp, if (air == null) scheme.outlineVariant else AirOledEdge)
    } else null
}

/** [DuckerCardShadow], or the hairline of [airEdge] where a shadow cannot show. */
@Composable
internal fun Modifier.airShadow(shape: Shape, fill: Color = MaterialTheme.colorScheme.surface): Modifier {
    if (LocalAirPalette.current != null) return this
    return airEdge(fill)?.let { border(it, shape) } ?: cardShadow(shape)
}

/** A field, a row or a backing of rows on a sheet: a control of glass on a glass sheet, otherwise Air's filled surface. */
@Composable
internal fun Modifier.sheetSurface(shape: Shape, press: GlassPress? = null, raised: Boolean = false): Modifier {
    val backdrop = LocalGlassBackdrop.current
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    return when {
        backdrop != null -> glass(backdrop, GlassMaterial.Control, shape, press = press).clip(shape)
        LocalFrosted.current -> clip(shape)
            .background(scheme.surfaceVariant.copy(alpha = GlassMaterial.Control.tint))
            .border(1.dp, glassRim(scheme.background), shape)
        LocalFloatingSheet.current && air != null ->
            clip(shape).background(if (raised) air.tone(airSheetControl(LocalThemeDark.current)) else air.sheetNestedSurface)
        air != null -> clip(shape).background(scheme.surfaceContainerHigh)
            .border(0.5.dp, scheme.outlineVariant, shape)
        else -> airShadow(shape).clip(shape).background(scheme.surface)
    }
}

/**
 * A [sheetSurface] that is a button itself (a source tile, a link row on a sheet): on the pane glass it swells under a
 * finger as Home's buttons do, without a ripple; elsewhere the usual ripple. [raised]: a round action on Air's floating
 * sheet, filled a step denser so it holds against the sheet.
 */
@Composable
internal fun Modifier.sheetButton(shape: Shape, enabled: Boolean = true, raised: Boolean = false, onClick: () -> Unit): Modifier {
    val press = rememberGlassPress()
    return glassPress(press?.takeIf { enabled }, own = true)
        .sheetSurface(shape, press, raised)
        .clickable(
            interactionSource = null,
            indication = if (press != null) null else LocalIndication.current,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}

/**
 * The fill of a chosen segment, pill or row: on glass the accent tinted as the chosen subscription's card (F-536), not
 * the solid black or white of Air.
 */
@Composable
internal fun chosenFill(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (LocalGlassBackdrop.current != null || LocalFrosted.current) {
        scheme.primaryContainer.copy(alpha = glassAccentTint(scheme.background.luminance() < 0.5f))
    } else scheme.primaryContainer
}

/**
 * Blurred [DuckerCardShadow] masks shared by every window. [dropShadow] caches masks per window, and
 * each [DuckerSheet] is a new dialog window, so every open blurred all its shadows again on the main
 * thread (F-512, F-513). Same painter, same pixels; [clearCardShadows] empties it with the app's UI.
 */
private val CardShadows = ShadowContext()

/** [DuckerCardShadow] drawn from the app-wide [CardShadows] cache; the shape must compare by value. */
internal fun Modifier.cardShadow(shape: Shape): Modifier = drawWithCache {
    val painter = CardShadows.createDropShadowPainter(shape, DuckerCardShadow)
    onDrawWithContent {
        with(painter) { draw(size) }
        drawContent()
    }
}

internal fun clearCardShadows() {
    CardShadows.clearCache()
    clearDuckerSoftShadows()
}

/**
 * The shadow of a surface whose size animates. [dropShadow] keeps one blurred mask per size in a
 * window-wide cache that is emptied only when the app goes to the background, so each frame of a
 * height animation would blur a new mask and keep it. The platform outline shadow has no mask; its
 * values were matched to [DuckerCardShadow] on the config editor.
 */
internal fun Modifier.resizingShadow(shape: Shape): Modifier = shadow(
    3.dp, shape, clip = false,
    ambientColor = Color.Black.copy(alpha = 0.5f),
    spotColor = Color.Black.copy(alpha = 0.5f),
)

/**
 * [surfaceModifier] keeps clipped press feedback inside the card's outer shadow.
 * [resizing] — the card's height animates, see [resizingShadow].
 * [ownClick] — the card is a button itself, its click in [surfaceModifier]: under the pane glass it swells for its own
 * touches, not for a button's inside it ([glassPressOwnTouch]); give that click [paneIndication].
 * [press] — the card's press, its caller's from [rememberGlassPress], for a click that lies in its content (an expandable
 * card's header): that click takes [glassPressOwnTouch] with it, and the card swells for it alone.
 */
@Composable
internal fun DuckerCard(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = LocalAirPalette.current?.scheme?.surfaceContainer ?: MaterialTheme.colorScheme.surface,
    ),
    shape: Shape = MaterialTheme.shapes.large,
    border: BorderStroke? = null,
    surfaceModifier: Modifier = Modifier,
    resizing: Boolean = false,
    ownClick: Boolean = false,
    press: GlassPress? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val air = LocalAirPalette.current
    val fill = colors.containerColor
    val airTab = air != null && LocalAirTabCards.current
    val edge = when {
        airTab -> null
        air == null -> airEdge(fill)
        air.oled && fill == air.scheme.surfaceContainer -> BorderStroke(1.dp, AirOledEdge)
        else -> null
    }
    // The glass style: on the tabs a filled card is a pane of glass over the screen's backdrop, tinted
    // by its own colour. A shadow would show through it, so the rim marks the edge instead; a card with no fill keeps
    // its shadow as its edge.
    val backdrop = LocalGlassBackdrop.current
    val glass = backdrop != null && colors.containerColor.alpha > 0f
    // A selected card, in the accent fill, on the pane glass: its own density (the default as dense as before: the accent
    // tint × the panes' density), not thinned with the panes, and a share of white, both tunable (the owner, 22.11).
    val chosen = colors.containerColor == MaterialTheme.colorScheme.primaryContainer && LocalGlassPanes.current
    val chosenTint = if (chosen) chosenGlassTint().let { it.copy(alpha = it.alpha * colors.containerColor.alpha) } else null
    val given = press
    val press = if (glass) given ?: rememberGlassPress() else null

    Card(
        modifier = modifier
            .then(if (ownClick || given != null) Modifier.glassPressSwell(press) else Modifier.glassPress(press, own = false))
            .then(
                when {
                    glass -> Modifier.liquidGlass(
                        backdrop,
                        base = MaterialTheme.colorScheme.background,
                        // A selected card, in the accent fill, is as dense as Home's card when on: the same colour reads
                        // as the same glass, not a muddy half-tint of it over the backdrop.
                        tint = chosenTint ?: colors.containerColor.copy(
                            alpha = colors.containerColor.alpha * if (colors.containerColor == MaterialTheme.colorScheme.primaryContainer) {
                                glassAccentTint(MaterialTheme.colorScheme.background.luminance() < 0.5f)
                            } else GLASS_CARD_TINT,
                        ),
                        shape = shape,
                        press = press,
                        fixedTint = chosenTint != null,
                    )
                    airTab -> Modifier.duckerSoftShadow(shape)
                    air != null || edge != null -> Modifier
                    resizing -> Modifier.resizingShadow(shape)
                    else -> Modifier.cardShadow(shape)
                },
            )
            .then(surfaceModifier)
            .then(if (ownClick) Modifier.glassPressOwnTouch(press) else Modifier),
        shape = shape,
        colors = if (glass) colors.copy(containerColor = Color.Transparent) else colors,
        border = border ?: edge,
        content = content,
    )
}

/**
 * Что отдать Coil вместо строки картинки провайдера — логотипа или значка группы: ссылку — как
 * есть, а `data:` — байтами. Coil 3 сам читает `data:` только в строгом base64: ни текстом, ни
 * base64 с переносами строк (F-184, D-332), а заголовок `ducker-brand-logo` обещает любой (D-35).
 * Ссылка — только в сеть: Coil открыл бы и `file://`, и `content://`, а адрес задаёт провайдер
 * (аудит 9в.7).
 */
internal fun logoModel(logo: String?): Any? {
    val value = logo?.trim().orEmpty()

    if (value.isEmpty()) return null
    if (!value.startsWith("data:", ignoreCase = true)) return value.takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }

    val payload = value.substringAfter(',', "")

    return runCatching {
        if (value.substringBefore(',').endsWith(";base64", ignoreCase = true)) Base64.getMimeDecoder().decode(payload)
        else URLDecoder.decode(payload, "UTF-8").toByteArray()
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}

@Composable
fun BrandAvatar(logo: String?, modifier: Modifier = Modifier) {
    // Если провайдер логотип не прислал или он не загрузился — свой (D-45), под тему
    // приложения (D-94).
    val own = ownMark(52.dp)

    val model = remember(logo) { logoModel(logo) }
    var failed by remember(model) { mutableStateOf(false) }

    // Ours is drawn directly, as on the welcome screen and in «О приложении». Through Coil it kept the
    // tile of the theme it was first drawn in after the theme changed; and the grey under it showed as a
    // hairline at the clipped edge — across the duck where it peeks over the tile's bottom.
    if (model == null || failed) {
        Image(
            bitmap = own,
            contentDescription = null,
            modifier = modifier.size(52.dp).clip(MaterialTheme.shapes.medium),
        )
        return
    }

    AsyncImage(
        model = model,
        placeholder = remember(own) { BitmapPainter(own) },
        onError = { failed = true },
        contentDescription = null,
        modifier = modifier.size(52.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** The group icon value that asks for [ownMark] instead of a picture: the built-in template's main group. */
internal const val OWN_MARK_ICON = "ducker:mark"

/**
 * Ducker's duck for the current theme (D-94): black on a light tile, white on a dark one. The app keeps its theme
 * itself, so `-night` resources lag behind it; the palette decides.
 */
@Composable
internal fun ownMark(size: Dp): ImageBitmap = smoothResource(
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) R.drawable.ducker_mark_dark
    else R.drawable.ducker_mark_light,
    size,
)

/**
 * A square raster drawn small without jagged edges, [size] across. Android draws a bitmap with bilinear filtering and no
 * mipmaps (HWUI, `RecordingCanvas.cpp`: `SkMipmapMode::kNone`), so the 512 px duck in 52 dp — 104 px on a 1080p TV —
 * took about one pixel in five and came out pixelated. Halved step by step, each pixel is the average of four, and the
 * last step lands on the exact size at any density.
 */
@Composable
internal fun smoothResource(@DrawableRes id: Int, size: Dp): ImageBitmap {
    val resources = LocalContext.current.resources
    val px = with(LocalDensity.current) { size.roundToPx() }

    return remember(id, px) {
        var bitmap = BitmapFactory.decodeResource(resources, id)
        while (bitmap.width >= px * 2) bitmap = Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)

        Bitmap.createScaledBitmap(bitmap, px, px, true).asImageBitmap()
    }
}

@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier.size(44.dp)
            // On the pane glass a pane of the buttons' glass: the grey fill read as foreign on the glass rows.
            .then(
                if (glassPanesOn()) Modifier.glass(LocalGlassBackdrop.current, GlassMaterial.Control, shape).clip(shape)
                else Modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    /** Что сделать, чтобы здесь стало не пусто: подпись и действие. Главной кнопкой, как в панелях. */
    action: Pair<String, () -> Unit>? = null,
) {
    DuckerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(icon, Modifier.size(64.dp))
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(message, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

            action?.let { (label, onClick) ->
                SheetButton(text = label, busyText = label, busy = false, enabled = true, onClick = onClick)
            }
        }
    }
}

/** How much of a glass card's own colour lies over the glass: enough for its text, little enough to see through. */
internal val GLASS_CARD_TINT get() = GlassMaterial.Surface.tint

/**
 * The glass style's one frosted button: Home's card buttons and the subscription card's actions alike.
 * A button on a glass card, frosted as [GlassMaterial.Control]. Material's Button sizes its modifier to the 48 dp touch target and
 * clips its press to the 40 dp shape inside, so glass on that modifier showed a press that missed the pane; here the
 * glass, the clip and the press share the visible 40 dp, and the touch target stays 48 dp around them.
 */
@Composable
internal fun GlassCardButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    padding: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val press = rememberGlassPress()

    Row(
        modifier = modifier.minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .glassPress(press.takeIf { enabled }, own = true)
            .glass(LocalGlassBackdrop.current, GlassMaterial.Control, CircleShape, press = press)
            .clip(CircleShape)
            // The pane glass answers a press by swelling and lighting up, as iOS's, not with a ripple.
            .then(
                if (press != null) Modifier.clickable(interactionSource = null, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                else Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            )
            .padding(horizontal = padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalTextStyle provides MaterialTheme.typography.labelLarge,
        ) { content() }
    }
}

/**
 * A round icon button on a glass pane (a group's check and arrow, a row's «⋯», a card's ✕ and QR): under the pane glass
 * a [GLASS_ICON_BUTTON] pane of the buttons' glass that swells under a finger, as Home's buttons do; elsewhere Material's
 * IconButton as before. Both take the same 48 dp, so the circle stands centred where the bare icon stood.
 */
@Composable
internal fun PaneIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** The glass circle's size: smaller for a field's ✕, inside a field hardly taller than the usual circle. */
    glassSize: Dp = GLASS_ICON_BUTTON,
    content: @Composable () -> Unit,
) {
    if (glassPanesOn()) {
        GlassCardButton(
            onClick = onClick,
            modifier = modifier.padding(GLASS_ICON_INSET).size(glassSize),
            enabled = enabled,
            padding = 0.dp,
        ) { content() }
    } else {
        IconButton(onClick = onClick, modifier = modifier, enabled = enabled) { content() }
    }
}

/**
 * How far a banner's ✕ moves in on the pane glass: its row ends 4 dp from the card's edge, the circle 4 dp inside its
 * 48 dp, so the circle stood 8 dp past the cards' 16 dp content edge, further out than the subscription card's QR (the
 * owner, 19.11). Air's bare icon already stands 12 dp inside, on that edge.
 */
internal val GLASS_BANNER_SHIFT get() = 16.dp - 4.dp - GLASS_ICON_INSET

/** The glass circle of a field's ✕ (a search, a sheet's field). */
internal val GLASS_CLEAR_BUTTON = 28.dp
/** The visible size of a round glass button: the group check's, which the others match. */
internal val GLASS_ICON_BUTTON = 40.dp
/** Around it in the 48 dp an IconButton takes. */
internal val GLASS_ICON_INSET = 4.dp

/** A soft shadow separates the search surface; floating lift is read during shadow drawing. */
@Composable
fun SearchField(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    shadowLift: () -> Float = { 0f },
    compact: Boolean = false,
    /** On a TV, where «Готово» takes the frame: the first result (D-377). */
    next: FocusRequester? = null,
    /** The glass style: floating over this, the field is glass. */
    glass: GlassBackdrop? = null,
    flatFill: Color? = null,
    onSearchFocus: ((Boolean) -> Unit)? = null,
) {
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    val visualHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyMedium.lineHeight.toDp() + 8.dp
    }.coerceAtLeast(44.dp)
    val style = MaterialTheme.typography.bodyMedium.let { if (flatFill != null) it.copy(fontSize = 15.sp) else it }
    val shape = when {
        flatFill != null -> CircleShape
        air != null -> MaterialTheme.shapes.medium
        else -> remember(compact, visualHeight) { if (compact) CompactSearchShape(visualHeight) else CircleShape }
    }

    // Пульт (этап 6): строка — одна кнопка, ввод открывается по ОК, см. [keyField].
    val (row, input) = keyField()
    val edge = airEdge()
    // On a TV the row is one button and the clear button sits inside it, where no arrow's search looks: «end» leads
    // to it explicitly, the key toward the start leads back (the page's room told by [ownLeft] not to send it to the
    // dock), and clearing returns the focus to the row before the button disappears.
    val keys = tvKeys()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val self = remember { FocusRequester() }
    val clear = remember { FocusRequester() }
    // A compact field on a glass sheet is a control of glass on it, as the node rows are.
    val compactGlass = compact && glass != null && edge == null

    Box(
        modifier = modifier.fillMaxWidth()
            .then(when {
                flatFill != null -> Modifier.duckerSoftShadow(shape, AirShadow.Floating)
                air != null -> Modifier.border(1.dp, scheme.outline, shape)
                edge != null -> Modifier.border(edge, shape)
                compactGlass -> Modifier
                compact -> Modifier.cardShadow(shape)
                else -> Modifier.dropShadow(shape) {
                    val lift = shadowLift().coerceIn(0f, 1f)
                    // Keep blur geometry fixed while scrolling so the cached mask stays reusable.
                    radius = DuckerCardShadow.radius.toPx()
                    color = DuckerCardShadow.color.copy(alpha = DuckerCardShadow.color.alpha * (1f + 0.4f * lift))
                    offset = Offset(
                        DuckerCardShadow.offset.x.toPx(), DuckerCardShadow.offset.y.toPx(),
                    )
                }
            })
            .then(
                when {
                    flatFill != null -> Modifier.clip(shape).background(flatFill)
                    air != null -> Modifier.background(scheme.surfaceContainerHigh, shape)
                    compactGlass -> Modifier
                    compact -> Modifier.background(MaterialTheme.colorScheme.surface, shape)
                    // The same glass as the cards it floats over.
                    glass != null -> Modifier.glass(glass, GlassMaterial.Surface, shape).clip(shape)
                    else -> Modifier.clip(shape).background(MaterialTheme.colorScheme.surface)
                },
            )
            .then(if (keys) Modifier.focusRequester(self).focusProperties {
                if (value.isNotEmpty()) end = clear
            } else Modifier)
            .then(row),
    ) {
        // Only the visible capsule, centred in the 48 dp row as CompactSearchShape is: the glass's rim follows its size.
        if (compactGlass) Box(
            Modifier.matchParentSize().wrapContentHeight().height(visualHeight).glass(glass, GlassMaterial.Control, CircleShape),
        )

        // Decoration belongs to the input so its icon, padding and empty clear slot also accept taps.
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).then(input)
                .then(if (onSearchFocus != null) Modifier.onFocusChanged { onSearchFocus(it.isFocused) } else Modifier)
                // «Назад» hides the keyboard but leaves the focus in the input, where the key toward the end only
                // moved the cursor: it goes to the clear button there too.
                .then(if (keys) Modifier.onPreviewKeyEvent {
                    val toward = if (rtl) Key.DirectionLeft else Key.DirectionRight
                    if (value.isEmpty() || it.key != toward) return@onPreviewKeyEvent false
                    if (it.type == KeyEventType.KeyDown) clear.requestFocus()
                    true
                } else Modifier)
                .semantics { contentDescription = hint },
            singleLine = true,
            textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            // Search's own key did nothing, and the keyboard stayed over the list (F-362).
            keyboardActions = tvDone(next) ?: KeyboardActions.Default,
            decorationBox = { field ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    Icon(
                        imageVector = Symbols.Search,
                        contentDescription = null,
                        modifier = Modifier.size(if (air != null) 20.dp else if (compact) 21.dp else 18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Keep the hint inside the input's semantics, including when the query is empty.
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            // Smaller rather than cut, as a button's label: «Узел или про…» under the largest font.
                            FitLabel(
                                text = hint,
                                style = style,
                                modifier = Modifier.clearAndSetSemantics {},
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        field()
                    }

                    // Reserve the clear button's space so typing the first character does not shift text.
                    Spacer(Modifier.size(44.dp))
                }
            },
        )

        // Keep the action outside the text editor so its keyboard handling belongs to the button.
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            val clearAction: @Composable () -> Unit = {
                PaneIconButton(
                    glassSize = GLASS_CLEAR_BUTTON,
                    onClick = {
                        if (keys) self.requestFocus()
                        onValue("")
                    },
                    modifier = if (keys) Modifier
                        .ringAnchor { Rect(Offset.Zero, Size(it.width.toFloat(), it.height.toFloat())) }
                        .focusRequester(clear).ownLeft(self).onPreviewKeyEvent {
                            val back = if (rtl) Key.DirectionRight else Key.DirectionLeft
                            if (it.key != back) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyDown) self.requestFocus()
                            true
                        } else Modifier,
                ) {
                    Icon(
                        imageVector = Symbols.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (flatFill != null) {
                AnimatedVisibility(visible = value.isNotEmpty(), enter = fadeIn(), exit = fadeOut(), content = { clearAction() })
            } else if (value.isNotEmpty()) {
                clearAction()
            }
        }
    }
}

/** The small search surface stays centered inside its unchanged 48 dp input target. */
private data class CompactSearchShape(val height: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val visible = with(density) { height.toPx() }.coerceAtMost(size.height)
        val top = (size.height - visible) / 2f
        return Outline.Rounded(
            RoundRect(
                Rect(0f, top, size.width, top + visible),
                CornerRadius(visible / 2f),
            ),
        )
    }
}

/**
 * Серая плашка на месте будущего содержимого.
 *
 * Без мерцания и переливов: они стоят кадров и выглядят дешевле, чем сама задержка,
 * которую прикрывают. Смысл заглушки в другом — занять ровно ту высоту, которую займут
 * настоящие карточки, чтобы экран не прыгал, когда данные приедут (D-77).
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    width: Dp? = null,
) {
    Box(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/**
 * Пружина на краю (D-137) — только там, где есть что листать (D-91). Экран, который
 * помещается целиком, тянуть некуда, и «резина» на нём выглядит поломкой; в длинном
 * списке она честно говорит, что дальше ничего нет.
 */
@Composable
fun overscrollFor(state: ScrollableState): BounceOverscroll? {
    val scrollable by remember(state) {
        derivedStateOf { state.canScrollForward || state.canScrollBackward }
    }
    val scope = rememberCoroutineScope()
    val bounce = remember(scope) { BounceOverscroll(scope) }

    return if (scrollable) bounce else null
}

/**
 * Круглая кнопка шапки — на всех экранах одна (D-92). Место под палец — 48: меньше
 * Google не советует (D-91). Без подложки (D-97): бледный серый круг на светлом фоне
 * выглядел пятном; кружок виден только волной нажатия.
 */
@Composable
fun HeaderButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Its circle and its press moved this far towards the end inside its 48 dp target (negative: towards the start); the
     * target itself stays where it is, whole.
     */
    nudge: Dp = 0.dp,
) {
    HeaderAction(onClick, modifier, nudge) {
        val graphite = if (LocalAirTabCards.current) LocalAirPalette.current?.graphite else null
        Icon(icon, contentDescription = description, tint = graphite ?: MaterialTheme.colorScheme.onSurface)
    }
}

internal val HeaderStep = 36.dp
internal val HeaderPull = 6.dp
internal val HeaderTrailingWidth = HeaderStep / 2 + 24.dp
internal val HeaderTrailingNudge = (HeaderStep / 2 - 24.dp) / 2

@Composable
internal fun HeaderAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    nudge: Dp = 0.dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.size(48.dp)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            // Its own size even in a narrower target: Home's header packs its buttons closer than 48 dp.
            Modifier.offset(x = nudge).requiredSize(44.dp).clip(CircleShape).indication(interaction, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/** A header's button on the pane glass: a round glass button, as the ones on the cards; otherwise [HeaderButton]. */
@Composable
internal fun PaneHeaderButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (glassPanesOn()) {
        GlassCardButton(onClick = onClick, modifier = modifier.size(44.dp), padding = 0.dp) {
            Icon(icon, contentDescription = description)
        }
    } else {
        HeaderButton(icon, description, onClick, modifier)
    }
}

/** The back arrow of a header, see [PaneHeaderButton]. */
@Composable
internal fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val air = LocalAirPalette.current
    if (air == null) {
        PaneHeaderButton(Symbols.ArrowBack, stringResource(R.string.back), onClick, modifier)
        return
    }
    // Air: a 40 dp circle in the cards' fill, with their soft shadow on the light theme and their edge on OLED.
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.size(48.dp).clickable(interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).duckerSoftShadow(CircleShape).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .then(if (air.oled) Modifier.border(1.dp, AirOledEdge, CircleShape) else Modifier)
                .indication(interaction, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Symbols.ArrowBack, stringResource(R.string.back), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * Шапка экрана, одна на всё приложение (D-92): стрелка назад у экранов поверх вкладок,
 * заголовок и действия справа теми же круглыми кнопками, что на главной. Раньше у каждого
 * экрана был свой заголовок, а у настроек и журнала не было пути назад, кроме жеста.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    stackActionsWhenNeeded: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) = BackdropTone {
    val enlarged = LocalDensity.current.fontScale > 1f
    val glassBack = onBack != null && glassPanesOn()
    val air = LocalAirPalette.current != null

    // The actions go under the title when an enlarged system font leaves the title no room for its full size:
    // on a narrow phone «Прокси» shrank to a few pixels beside «Rules» and «По порядку». At the normal size the
    // title shrinks beside them, as before.
    Layout(
        contents = listOf(
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HEADER_GAP)) {
                    if (onBack != null) BackButton(onBack)

                    FitLabel(
                        text = title,
                        // Air's headline carries its own weight (D-610); elsewhere the title stays Bold.
                        style = MaterialTheme.typography.headlineSmall.let { if (air) it else it.copy(fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).padding(start = if (onBack != null) 4.dp else 0.dp),
                    )
                }
            },
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HEADER_GAP)) {
                    actions()
                }
            },
        ),
        modifier = modifier.fillMaxWidth().then(
            // A glass circle stays out of it, lined up with the cards: the list's edge cut it.
            if (onBack != null && !glassBack) Modifier.layout { measurable, constraints ->
                // Let the 48dp touch target enter the gutter; the arrow aligns with section labels, Air's circle with the cards.
                val gutter = (if (air) 4.dp else 12.dp).roundToPx()
                val placeable = measurable.measure(constraints.offset(horizontal = gutter))
                layout(placeable.width - gutter, placeable.height) {
                    placeable.placeRelative(-gutter, 0)
                }
            } else Modifier,
        ),
    ) { (leads, rows), constraints ->
        val width = constraints.maxWidth
        val row = rows.first().measure(Constraints(maxWidth = width))
        val gap = if (row.width > 0) HEADER_GAP.roundToPx() else 0
        val lead = leads.first()
        val stacked = (enlarged || stackActionsWhenNeeded) && row.width > 0 && lead.maxIntrinsicWidth(Constraints.Infinity) + gap + row.width > width

        if (stacked) {
            val line = lead.measure(Constraints.fixedWidth(width))

            layout(width, line.height + row.height) {
                line.placeRelative(0, 0)
                row.placeRelative(width - row.width, line.height)
            }
        } else {
            val line = lead.measure(Constraints.fixedWidth((width - gap - row.width).coerceAtLeast(0)))
            // At least a header button's height: a title with no action beside it (Profiles without the bell) stood
            // higher than one beside the sort toggle or the bell, and moved when the bell came.
            val height = maxOf(line.height, row.height, HEADER_ROW.roundToPx())

            layout(width, height) {
                line.placeRelative(0, (height - line.height) / 2)
                row.placeRelative(width - row.width, (height - row.height) / 2)
            }
        }
    }
}

internal val TabHeaderGap = 12.dp
private val HEADER_GAP = 8.dp
private val HEADER_ROW = 48.dp

/**
 * Окно ниже 480dp (граница компактной высоты у Material) — телефон боком или половина экрана.
 * Планшет таким не бывает и боком. Редактору конфига тогда нужна каждая строка (D-145).
 * The dock stands at the side then and the status bar hides (D-480).
 */
// From the configuration, not `LocalWindowInfo.containerSize`: on Android 12 (MIUI) that lags one turn
// behind — upright again, it still gave the sideways size, and the editor hid the status bar (D-478).
@Composable
fun lowWindow(): Boolean = LocalConfiguration.current.screenHeightDp < 480

/** Шире этого карточки и строки читать тяжело: планшет, складной, альбомный режим (D-92). */
val ReadableWidth = 640.dp

/**
 * Рамка экрана (D-92): содержимое не шире [ReadableWidth] и по центру, а сверху — подложка
 * под часами и значками. Экраны рисуются до самого верха, и пролистанные карточки уезжали
 * под строку состояния: в светлой теме значки сливались с текстом. Подложка цвета фона,
 * поэтому, пока ничего не пролистано, её не видно. [wide] — во всю ширину: редактору конфига
 * телефона боком каждая колонка на счету. [entry] — куда пульт входит в экран впервые, см. [tabEntry].
 */
@Composable
fun ScreenFrame(
    wide: Boolean = false,
    entry: FocusRequester? = null,
    mainTab: Boolean = false,
    content: @Composable () -> Unit,
) {
    // The glass style: a tab over Home's backdrop leaves the status bar clear over it; elsewhere the status bar's
    // veil is frosted glass over the page. Air: neither, the veil below as it was.
    val airTab = mainTab && LocalAirPalette.current != null
    val overBackdrop = LocalGlassBackdrop.current != null
    val backdrop = if (!airTab && !overBackdrop) rememberGlassBackdrop() else null

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.align(Alignment.TopCenter).widthIn(max = if (wide) Dp.Unspecified else ReadableWidth).fillMaxWidth().fillMaxHeight()
                .then(if (backdrop != null) Modifier.glassSource(backdrop) else Modifier),
        ) {
            CompositionLocalProvider(LocalTabEntry provides entry, content = content)
        }

        if (airTab) {
            val color = MaterialTheme.colorScheme.background
            val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val veil = remember(color) {
                Brush.verticalGradient(listOf(color.copy(alpha = 0.72f), color.copy(alpha = 0f)))
            }
            Box(Modifier.fillMaxWidth().height(bar + 54.dp).background(veil))
        } else if (!overBackdrop) {
            val color = MaterialTheme.colorScheme.background
            val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            // A soft veil, as the fade at the bottom (D-481): solid under the clock and gone within 12 dp, it drew a hard
            // band in the background's colour across a dark card on the light theme and a light card on the dark one.
            val veil = remember(color) {
                Brush.verticalGradient(*TOP_VEIL.map { (at, alpha) -> at to color.copy(alpha = alpha) }.toTypedArray())
            }

            if (backdrop != null) {
                Box(Modifier.fillMaxWidth().height(bar + 20.dp).glassVeil(backdrop, bar, color))
            } else Box(Modifier.fillMaxWidth().height(bar + TOP_VEIL_RAMP).background(veil))
        }
    }
}

/**
 * The top veil's stops, densest at the top: [TOP_VEIL_MAX] at most, so the content still shows faintly under the
 * clock, easing in and out (smoothstep) so neither end draws a line. Nine stops are smooth enough on any screen.
 */
private val TOP_VEIL_MAX = 0.86f
private val TOP_VEIL_RAMP = 28.dp
private val TOP_VEIL = List(9) { i ->
    val t = i / 8f

    t to TOP_VEIL_MAX * (1f - t * t * (3f - 2f * t))
}

/**
 * «Потянуть, чтобы обновить» (D-92). Кружок встаёт под строку состояния, а не за неё:
 * экраны рисуются до самого верха, и штатное место индикатора оказалось бы под часами.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    top: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    // Пульт (этап 6): тянуть нечем, а к элементу в фокусе Compose прокручивает тем же путём, что и
    // жест (F-190), — у верхнего края список «тянулся» сам и запускал обновление. С клавишами
    // жеста нет, и кружка тоже: замер и так виден на своей группе.
    val keys = tvKeys()
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { PullToRefreshDefaults.PositionalThreshold.toPx() }
    val pull = remember(state, scope) { PullGesture(state, scope) }

    SideEffect {
        pull.enabled = !keys
        pull.refreshing = refreshing
        pull.onRefresh = onRefresh
        pull.threshold = threshold
    }
    LaunchedEffect(refreshing) {
        if (!refreshing) pull.finished()
    }
    // The glass style: the page recorded over the screen's backdrop, so the circle shows the title and the cards under
    // it, not the wallpaper alone (the owner, 19.11). Drawn only while the circle is out.
    val screen = LocalGlassBackdrop.current
    val page = if (screen != null && !keys) rememberGlassBackdrop() else null

    Box(
        modifier
            // The finger only tells when a drag begins and when it is over; the release itself is the
            // list's fling (onPreFling), which comes after the drag's last step.
            .pointerInput(pull) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pull.down()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                    pull.up()
                }
            }
            .nestedScroll(pull),
    ) {
        // Its own box, without the circle: recorded with it, the circle would draw itself into its own glass.
        Box(Modifier.glassSourceOver(page, screen), propagateMinConstraints = true) { content() }

        if (!keys) {
            // Only a refresh the pull asked for: a check from the group's button or one that starts by
            // itself has its own progress, and a minute-long check kept the circle up as if stuck.
            val shown = pull.own && refreshing
            val backdrop = page ?: screen

            if (backdrop != null) {
                GlassPullIndicator(state, shown, backdrop, top, Modifier.align(Alignment.TopCenter).padding(top = top))
            } else {
                PullToRefreshDefaults.Indicator(
                    state = state,
                    isRefreshing = shown,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = top),
                )
            }
        }
    }
}

/**
 * The glass style's pull circle: a pane of the delay check's glass with its grey arrow, which turns as the list is
 * pulled, and its ring while the refresh runs (the owner, 17.11). Placed as Material's: it comes down from above
 * with the pull and rests at the threshold.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassPullIndicator(state: PullToRefreshState, refreshing: Boolean, backdrop: GlassBackdrop, top: Dp, modifier: Modifier) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val travel = PullToRefreshDefaults.PositionalThreshold

    Box(
        modifier
            // Placed, not drawn, lower: the glass reads its place on the screen from the layout. At rest it waits
            // wholly above the screen, rim and all: it came down to the status bar and vanished there (the owner, 17.11).
            .offset {
                val pulled = state.distanceFraction
                val hidden = (top + PULL_CIRCLE + PULL_RIM).toPx()
                IntOffset(0, (pulled * (travel.toPx() - PULL_CIRCLE.toPx() + hidden) - hidden).roundToInt())
            }
            .size(PULL_CIRCLE)
            .graphicsLayer { alpha = if (refreshing || state.distanceFraction > 0f) 1f else 0f }
            .glass(backdrop, GlassMaterial.Control, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (refreshing) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
        } else {
            Icon(
                Symbols.Refresh,
                contentDescription = null,
                modifier = Modifier.size(20.dp).graphicsLayer {
                    val pulled = state.distanceFraction.coerceIn(0f, 1f)
                    rotationZ = pulled * 270f
                    alpha = pulled
                },
                tint = tint,
            )
        }
    }
}

private val PULL_CIRCLE = 40.dp
private val PULL_RIM = 4.dp

/**
 * The pull of [PullToRefresh], in place of Material's `pullToRefresh`. Distances as there: the circle
 * follows half the finger, [threshold] is a full pull.
 *
 * - Only a drag that began with the list at its top pulls; a drag that scrolls up to the top leaves the
 *   rest to the list's edge spring.
 * - A drag that catches the circle on its way back carries it on from where it is.
 * - The release is the drag's fling, which arrives after its last step: a release taken at the finger's
 *   up came before that step, and the step pulled the circle out again, to stay. Should no fling come,
 *   the finger's up releases a moment later.
 * - The circle shows only a refresh the pull asked for ([own]). Pulled while one is already running,
 *   it adopts that one instead of starting another; a refresh that does not start (nothing to update)
 *   does not leave it at its threshold.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class PullGesture(
    private val state: PullToRefreshState,
    private val scope: CoroutineScope,
) : NestedScrollConnection {
    var enabled = true
    var refreshing by mutableStateOf(false)
    var onRefresh: () -> Unit = {}

    /** The circle stands for the running refresh: the pull asked for it, or adopted it. */
    var own by mutableStateOf(false)
        private set
    var threshold = 1f

    /** Finger travel the circle has taken in this drag, px. */
    private var pulled = 0f

    /** Whether this drag pulls: decided by its first move — the list could not scroll up, the finger went down. */
    private var armed: Boolean? = null

    private var fingerDown = false

    val pulling get() = pulled > 0f

    fun down() {
        armed = null
        fingerDown = true
    }

    fun up() {
        fingerDown = false
        if (pulled <= 0f) return

        scope.launch {
            delay(UP_GRACE_MS)
            if (!fingerDown) release()
        }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // The finger goes back up: the circle returns before the list scrolls.
        if (source != NestedScrollSource.UserInput || pulled <= 0f || available.y >= 0f) return Offset.Zero

        val used = maxOf(available.y, -pulled)
        pulled += used
        follow()

        return Offset(0f, used)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !enabled || own) return Offset.Zero
        if (armed == null && (consumed.y != 0f || available.y != 0f)) {
            armed = consumed.y == 0f && available.y > 0f
            if (armed == true) pulled = state.distanceFraction * threshold / DRAG
        }
        if (armed != true || available.y <= 0f) return Offset.Zero

        pulled += available.y
        follow()

        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val pulledHere = pulling
        release()

        // A fling down after a pull belongs to the pull, not to the list's edge.
        return if (pulledHere && available.y > 0f) Velocity(0f, available.y) else Velocity.Zero
    }

    private fun release() {
        if (pulled <= 0f) return

        val full = pulled * DRAG >= threshold
        pulled = 0f

        scope.launch {
            if (!full) return@launch state.animateToHidden()

            own = true
            if (!refreshing) onRefresh()
            state.animateToThreshold()
            val started = withTimeoutOrNull(REFRESH_START_MS) { snapshotFlow { refreshing }.first { it } }
            if (started == null) finished()
        }
    }

    /** The refresh is over (or never began): the circle goes, unless a finger is pulling it again. */
    fun finished() {
        if (!own) return
        own = false
        if (!pulling) scope.launch { state.animateToHidden() }
    }

    private fun follow() {
        val fraction = pulled * DRAG / threshold
        scope.launch { state.snapTo(fraction) }
    }

    private companion object {
        const val DRAG = 0.5f
        const val UP_GRACE_MS = 100L
        const val REFRESH_START_MS = 500L
    }
}

/**
 * Тонкая полоса расхода трафика. Цвета — параметрами: на залитой карточке подписки
 * полоса берёт цвет текста карточки (D-102).
 */
@Composable
fun ThinBar(
    fraction: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 6.dp,
    /** Air's wave (D-634, [com.github.kr328.clash.ui.theme.LocalTrafficWave]) in place of the flat bar. */
    wave: Boolean = false,
) {
    if (wave) return WaveBar(fraction, color, trackColor)
    LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2)),
        color = color,
        trackColor = trackColor,
        drawStopIndicator = {},
    )
}

/**
 * The traffic bar as a calm wave over the used part and a flat track after a gap (D-634, after M3 Expressive's wavy
 * indicator, static). The wave's height grows with its length over the first wavelength, so a sliver of use — 62 MB of
 * 500 GB — is a short round capsule or a dot rather than a cut-off curl.
 */
@Composable
private fun WaveBar(fraction: Float, color: Color, trackColor: Color) {
    Spacer(
        Modifier.fillMaxWidth().padding(bottom = WAVE_CAPTION_GAP).height(WAVE_AMPLITUDE * 2 + WAVE_STROKE).drawWithCache {
            val stroke = WAVE_STROKE.toPx()
            val cap = stroke / 2
            val mid = size.height / 2
            val end = size.width * fraction.coerceIn(0f, 1f)
            val waveEnd = maxOf(cap, end - cap)
            val length = waveEnd - cap
            val wavelength = WAVE_LENGTH.toPx()
            val amplitude = WAVE_AMPLITUDE.toPx() * (length / wavelength).coerceIn(0f, 1f)
            val wave = Path().apply {
                moveTo(cap, mid)
                var x = cap
                while (x < waveEnd) {
                    x = minOf(x + 1f, waveEnd)
                    lineTo(x, mid - amplitude * sin((x - cap) / wavelength * 2 * PI.toFloat()))
                }
            }
            val trackStart = if (fraction > 0f) end + WAVE_GAP.toPx() + cap else cap
            val trackEnd = size.width - cap
            val style = Stroke(stroke, cap = StrokeCap.Round)
            val rtl = layoutDirection == LayoutDirection.Rtl

            onDrawBehind {
                scale(if (rtl) -1f else 1f, 1f) {
                    if (trackStart < trackEnd) drawLine(trackColor, Offset(trackStart, mid), Offset(trackEnd, mid), stroke, StrokeCap.Round)
                    if (fraction > 0f) {
                        if (length < 1f) drawCircle(color, cap, Offset(cap, mid)) else drawPath(wave, color, style = style)
                    }
                }
            }
        },
    )
}

private val WAVE_LENGTH = 28.dp
private val WAVE_AMPLITUDE = 2.6.dp
private val WAVE_STROKE = 3.5.dp
/** The wave's lower bends kept off the usage line under it (the owner's polish, 30.11). */
private val WAVE_CAPTION_GAP = 3.dp
private val WAVE_GAP = 4.dp

/**
 * Ряд кнопок с подписями, делящих ширину (D-114). Каждой — по ширине её подписи: где места
 * хватает, все стоят в полный размер, где не хватает — все подписи ужимаются одинаково, а
 * не последняя переносится по буквам. [padding] — отступ подписи от края кнопки, с одной стороны.
 */
@Composable
fun labelWeights(labels: List<String>, style: TextStyle, padding: Dp): List<Float> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    return remember(labels, style, density) {
        val edges = with(density) { padding.toPx() } * 2

        labels.map { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width + edges }
    }
}

/** Подпись такой кнопки: одной строкой, а не влезла — шрифт мельче, но слово целиком. */
@Composable
fun FitLabel(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    // The floor is 8 sp at the normal text size. The system's largest font draws 8 sp twice as big, and a label
    // that did not fit even so was cut in the middle of a word on a narrow phone; the floor keeps its 100 % size.
    val floor = 8.sp / LocalDensity.current.fontScale.coerceAtLeast(1f)

    Text(
        text,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = floor, maxFontSize = style.fontSize),
    )
}

/**
 * A link, a domain, an address: machine text reads left to right in every language. In a right-to-left one its
 * slashes, dots and stars moved to the wrong end («*.example.com/» showed as «/example.com.*»); it stays on the
 * right there, where the layout puts text.
 */
@Composable
fun TextStyle.machine(): TextStyle =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Right)
    else this

/**
 * A provider's or the person's name standing alone in a right-to-left layout: its paragraph takes the name's own
 * direction (with [asName], which leaves out the isolate marks that would hide it) and stays on the right. In a
 * right-to-left paragraph Android 10 and 11 drew a Latin name cut with «…» shifted over its own start — «ery long node
 * name tha…», the «V» under the delay beside it.
 */
@Composable
fun TextStyle.named(): TextStyle =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) copy(textDirection = TextDirection.Content, textAlign = TextAlign.Right)
    else this

/** The text for a [named] style: bare in a right-to-left layout, in isolate marks ([isolated]) in a left-to-right one. */
@Composable
fun String.asName(): String = if (LocalLayoutDirection.current == LayoutDirection.Rtl) this else isolated()

/** Что показывает кнопка «Обновить» подписки (D-119). */
enum class UpdateShown { Idle, Busy, Done, Failed }

/**
 * Состояние кнопки «Обновить» — общее у главной и «Подписок»: пока идёт — кольцо, потом на пару
 * секунд итог. Кольцо держится не меньше [MIN_SPIN_MS]: подписка часто обновляется за полсекунды,
 * и «Обновляю…» только мелькало.
 */
@Composable
fun rememberUpdateShown(updating: Boolean, failed: Boolean): UpdateShown {
    var shown by remember { mutableStateOf(if (updating) UpdateShown.Busy else UpdateShown.Idle) }
    var since by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    val failedNow by rememberUpdatedState(failed)

    LaunchedEffect(updating) {
        if (updating) {
            since = SystemClock.uptimeMillis()
            shown = UpdateShown.Busy
        } else if (shown == UpdateShown.Busy) {
            delay(since + MIN_SPIN_MS - SystemClock.uptimeMillis())
            shown = if (failedNow) UpdateShown.Failed else UpdateShown.Done
            delay(OUTCOME_MS)
            shown = UpdateShown.Idle
        }
    }

    return shown
}

/** Подпись кнопки «Обновить»: значок и слово сменяются растворением. «Не удалось» — красным. */
@Composable
fun UpdateLabel(shown: UpdateShown, style: TextStyle, iconSize: Dp, icons: Boolean = true) {
    AnimatedContent(
        targetState = shown,
        transitionSpec = { fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(100)) },
        label = "update",
    ) { state ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            val color = if (state == UpdateShown.Failed) MaterialTheme.colorScheme.error else LocalContentColor.current
            val icon = Modifier.size(iconSize)

            if (icons) when (state) {
                UpdateShown.Busy -> CircularProgressIndicator(icon.padding(1.dp), strokeWidth = 2.dp, color = color)
                UpdateShown.Done -> Icon(Symbols.Check, contentDescription = null, modifier = icon)
                UpdateShown.Failed -> Icon(Symbols.ErrorOutline, contentDescription = null, tint = color, modifier = icon)
                UpdateShown.Idle -> Icon(Symbols.Refresh, contentDescription = null, modifier = icon)
            }

            FitLabel(
                text = stringResource(
                    when (state) {
                        UpdateShown.Busy -> R.string.updating
                        UpdateShown.Done -> R.string.updated
                        UpdateShown.Failed -> R.string.update_failed_short
                        UpdateShown.Idle -> R.string.update
                    },
                ),
                style = style,
                color = color,
                modifier = if (icons) Modifier.padding(start = 6.dp) else Modifier,
            )
        }
    }
}

/** Сколько держится «Обновлено» или «Не удалось» на кнопке. */
private const val OUTCOME_MS = 2500L

/** Меньше кольцо не крутится, как бы быстро ни пришёл ответ. */
private const val MIN_SPIN_MS = 700L

/**
 * A text button: on the pane glass it swells under a finger as the glass buttons do, without Material's grey ripple,
 * which stood out of the glass (the owner, 23.11); elsewhere Material's as before.
 */
@Composable
internal fun GlassTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val press = rememberGlassPress()
    CompositionLocalProvider(LocalRippleConfiguration provides if (press != null) null else LocalRippleConfiguration.current) {
        TextButton(
            onClick = onClick,
            modifier = modifier.glassPress(press?.takeIf { enabled }, own = true),
            enabled = enabled,
            colors = colors,
            contentPadding = contentPadding,
            content = content,
        )
    }
}

/**
 * A small mark in the accent («Новое», «сейчас»): on the pane glass in the chosen card's glass, as the bell (F-579); the
 * plain accent fill stood out of the glass (the owner, 23.11). Its text in [accentMarkInk].
 */
@Composable
internal fun Modifier.accentMark(shape: Shape): Modifier {
    val backdrop = LocalGlassBackdrop.current
    return if (backdrop != null && glassPanesOn()) {
        liquidGlass(backdrop, base = MaterialTheme.colorScheme.background, tint = chosenGlassTint(), shape = shape, fixedTint = true).clip(shape)
    } else clip(shape).background(MaterialTheme.colorScheme.primary)
}

/** The text's colour on an [accentMark]. */
@Composable
internal fun accentMarkInk(): Color =
    if (LocalGlassBackdrop.current != null && glassPanesOn()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary

/**
 * A chosen card's tint on the pane glass ([DuckerCard]'s, Proxies' chosen node): the accent at its own density and with
 * a share of white, both tunable (the owner, 22.11); laid as a fixed tint, not thinned with the panes.
 */
@Composable
internal fun chosenGlassTint(): Color {
    val accent = MaterialTheme.colorScheme.primaryContainer
    val light = MaterialTheme.colorScheme.background.luminance() >= 0.5f
    val tuning = LocalGlassTuning.current
    val opacity = tuning?.value(GlassTuningGroup.Chosen, "opacity", chosenDensity(!light), light) ?: chosenDensity(!light)
    val white = tuning?.value(GlassTuningGroup.Chosen, "white", chosenWhite(!light), light) ?: chosenWhite(!light)
    // No lerp at none: through Oklab it would shift the accent a little.
    return (if (white > 0f) androidx.compose.ui.graphics.lerp(accent, Color.White, white) else accent).copy(alpha = opacity)
}

/** A chosen card's accent density on the pane glass: the accent tint laid as densely as the panes lay theirs. */
internal fun chosenDensity(dark: Boolean): Float = if (dark) CHOSEN_DENSITY_DARK else CHOSEN_DENSITY_LIGHT

/** The chosen card's density: the owner's on the dark theme (22.11); on the light one as before, the accent's × 1.2. */
private const val CHOSEN_DENSITY_DARK = 0.75f
private const val CHOSEN_DENSITY_LIGHT = 0.96f

/** And its share of white: the owner's touch on the dark theme. */
internal fun chosenWhite(dark: Boolean): Float = if (dark) 0.01f else 0f
