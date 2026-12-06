package com.github.kr328.clash.ui.subscriptions

import com.github.kr328.clash.ui.theme.tone
import com.github.kr328.clash.ui.theme.LocalTrafficWave
import com.github.kr328.clash.ui.components.AlertAction
import com.github.kr328.clash.ui.components.AlertSeverity
import com.github.kr328.clash.ui.components.DuckerAlertCard
import com.github.kr328.clash.ui.components.GLASS_BANNER_SHIFT
import com.github.kr328.clash.ui.components.ringInk
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.GlassCardButton
import com.github.kr328.clash.ui.components.LocalGlassBackdrop
import com.github.kr328.clash.ui.components.GlassPanes
import com.github.kr328.clash.ui.components.PaneIconButton
import com.github.kr328.clash.ui.components.GLASS_ICON_BUTTON
import com.github.kr328.clash.ui.components.GLASS_ICON_INSET
import com.github.kr328.clash.ui.components.glassPanesOn
import com.github.kr328.clash.ui.components.glassPressOwnTouch
import com.github.kr328.clash.ui.components.glassPressSwell
import com.github.kr328.clash.ui.components.paneIndication
import com.github.kr328.clash.ui.components.rememberGlassPress
import com.github.kr328.clash.ui.components.glass
import com.github.kr328.clash.ui.components.GlassMaterial
import com.github.kr328.clash.ui.components.liquidGlass
import com.github.kr328.clash.ui.components.GLASS_CARD_TINT
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TvLazyColumn
import com.github.kr328.clash.ui.components.LocalTv
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.github.kr328.clash.ui.components.tabEntry
import com.github.kr328.clash.ui.components.keepFocus
import com.github.kr328.clash.ui.components.ringCorner
import com.github.kr328.clash.ui.components.ownLeft
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import com.github.kr328.clash.ui.components.Pill
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInRoot
import com.github.kr328.clash.ui.components.GlassBackdrop
import com.github.kr328.clash.ui.components.glassSourceOver
import com.github.kr328.clash.ui.components.rememberGlassBackdrop
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.LocalFloatingSheet
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetCreepingProgress
import com.github.kr328.clash.ui.components.sheetButton
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirSheetGroupShape
import com.github.kr328.clash.ui.theme.AirNestedCorner
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.AirPalette
import androidx.compose.runtime.ReadOnlyComposable
import com.github.kr328.clash.ui.theme.proxyTiles
import com.github.kr328.clash.ui.theme.segments
import com.github.kr328.clash.ui.theme.AirOledEdge
import androidx.compose.foundation.border
import com.github.kr328.clash.ui.theme.LocalThemeDark
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.path
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CardDefaults
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.ui.components.ACTION_SIZE
import com.github.kr328.clash.ui.components.logoModel
import com.github.kr328.clash.ui.components.leadingEmoji
import com.github.kr328.clash.ui.components.EmptyState
import com.github.kr328.clash.ui.components.PullToRefresh
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.Skeleton
import com.github.kr328.clash.ui.components.ThinBar
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.UpdateLabel
import com.github.kr328.clash.ui.components.UpdateShown
import com.github.kr328.clash.ui.components.rememberUpdateShown
import com.github.kr328.clash.ui.features.StatusBadge
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.util.ULocale
import kotlinx.coroutines.delay
import com.github.kr328.clash.common.util.firstProviderLink
import com.github.kr328.clash.common.util.providerLink
import com.github.kr328.clash.log.LogScrubber
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.ui.components.formatBytes
import com.github.kr328.clash.common.util.formatBytes
import com.github.kr328.clash.ui.components.formatDate
import com.github.kr328.clash.ui.components.overscrollFor
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.airShadow
import com.github.kr328.clash.ui.components.LocalAirTabCards
import java.util.UUID
import com.github.kr328.clash.ui.components.DuckerCard as Card

/**
 * Третья вкладка: подписки (этап 5).
 *
 * The active subscription is a card on top; the others are compact Air cards under
 * the caption «Другие подписки». The model hands them over in order: the
 * active one, favourites, the rest.
 */
@Composable
fun SubscriptionsScreen(
    state: SubscriptionsState,
    onSelect: (Profile) -> Unit,
    onUpdate: (UUID) -> Unit,
    onEdit: (Profile) -> Unit,
    onDelete: (Profile) -> Unit,
    onAdd: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    /** Открыть ссылку провайдера: «Поддержка» на карточке ошибки (D-227), «Продлить» и «Поддержка» в «⋯». */
    onOpenLink: (String) -> Unit = {},
    /** A subscription is starred or its star taken off. */
    onFavorite: (UUID) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    /** Идёт то, что запустило «потянуть, чтобы обновить» (D-92). */
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    /** Подписку [from] перетащили на место [to] (этап 13, пакет 5). */
    onMove: (from: UUID, to: UUID) -> Unit = { _, _ -> },
    /** Перестановка кончилась — запомнить порядок. */
    onMoved: () -> Unit = {},
    /** «N запасных адреса» on the active card: its addresses (Q-82). */
    onAddresses: (Profile) -> Unit = {},
    /** «N правил» on the active card: its own rules (Q-83). */
    onRules: (Profile) -> Unit = {},
    /** «Отправить на телевизор» in the menu: the scanner for the TV's code (D-162). */
    onSendToTv: (Profile) -> Unit = {},
    /** «Конфигурация» in the menu or on the active card: the chooser of a URL subscription's template. */
    onTemplate: (Profile) -> Unit = {},
    /** The announcements' sheet opened: this subscription's, or all of them (`null`) — they are seen now. */
    onSeeAnnouncements: (UUID?) -> Unit = {},
    /** Runs an action behind the lock (the reason names it in the system dialog). */
    guard: (reason: Int, action: () -> Unit) -> Unit = { _, action -> action() },
    /** «Конфиг» in a local config's menu: its editor (D-664). */
    onConfig: (Profile) -> Unit = {},
    /** The “⋯” of a subscription opened, or closed (`null`): a local config's sheet gets its state (D-664). */
    onLocalMenu: (Profile?) -> Unit = {},
    /** A local config's sheet goes on to a step, or back to its menu. */
    onLocalStep: (LocalStep) -> Unit = {},
    /** «Целиком» (`false`) or «Без серверов» (`true`): the system save window. */
    onLocalExport: (bare: Boolean) -> Unit = {},
    /** «Заменить файл»: the system window to choose the file. */
    onLocalPick: () -> Unit = {},
    /** «Заменить»: the chosen file goes in place of the config. */
    onLocalReplace: () -> Unit = {},
) {
    val list = rememberLazyListState()
    val bounce = overscrollFor(list)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tv = LocalTv.current

    val active = state.profiles.firstOrNull { it.active }
    val others = state.profiles.filter { !it.active }
    // Air adds from the list, beside «Другие подписки»; the dock keeps its three tabs (the owner, 01.12).
    val airAdd = LocalAirPalette.current != null

    // A row changes places only within its group — a favourite among favourites; the card and the
    // caption are in no group.
    val groups by rememberUpdatedState(
        others.associate<Profile, Any, Boolean> { it.uuid.toString() to (it.uuid in state.favorites) },
    )
    val move by rememberUpdatedState(onMove)
    val moved by rememberUpdatedState(onMoved)
    val reorder = remember(list) {
        ProfileReorder(
            list = list,
            scope = scope,
            sameGroup = { a, b -> groups[a]?.let { it == groups[b] } == true },
            onMove = { from, to -> move(UUID.fromString(from), UUID.fromString(to)) },
            onDrop = { moved() },
            putDown = LIFT_MS,
        )
    }

    // Действия подписки — панелью по «⋯» (D-121). Выбранное действие запускаем,
    // когда панель уехала: правка и удаление открывают свои панели, и две разом наезжали бы.
    var menuFor by remember { mutableStateOf<Profile?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var afterMenu by remember { mutableStateOf<(() -> Unit)?>(null) }
    val openMenu = { profile: Profile ->
        menuFor = profile
        menuOpen = true
        onLocalMenu(profile)
    }

    // QR ссылки (этап 10): панель живёт в композиции, пока уезжает вниз.
    var shareFor by remember { mutableStateOf<Profile?>(null) }
    var shareOpen by remember { mutableStateOf(false) }
    val share = { profile: Profile ->
        guard(R.string.share_qr) {
            shareFor = profile
            shareOpen = true
        }
    }

    // The providers' announcements (stage 15): what the sheet shows is taken at its opening, see [announcementGroups].
    var announcementGroups by remember { mutableStateOf<List<AnnouncementGroup>?>(null) }
    var announcementsOpen by remember { mutableStateOf(false) }
    val showAnnouncements = { profile: UUID? ->
        announcementGroups = state.announcementGroups(profile)
        announcementsOpen = true
        onSeeAnnouncements(profile)
    }

    announcementGroups?.let { groups ->
        AnnouncementsSheet(
            open = announcementsOpen,
            groups = groups,
            onOpenLink = onOpenLink,
            onDismiss = { announcementsOpen = false },
            onClosed = { announcementGroups = null },
        )
    }

    shareFor?.let { profile ->
        ShareSubscriptionSheet(
            open = shareOpen,
            name = profile.shownName,
            link = profile.installLink.toString(),
            onDismiss = { shareOpen = false },
            onClosed = { shareFor = null },
        )
    }

    menuFor?.let { profile ->
        // «Продлить» leads where it does on “Главная” and in the expiry notice (D-119): the provider's
        // renewal link, else its support — the subscription's page alone renews nothing — else that page
        // (D-317).
        val renew = firstProviderLink(profile.buyUrl, profile.supportUrl, profile.profileWebPageUrl)
        val support = providerLink(profile.supportUrl)
        ProfileMenu(
            open = menuOpen,
            name = profile.shownName,
            // A local config's own set (D-664): nothing to update, share or send, and the config is its whole content.
            actions = if (profile.local) listOf(
                MenuAction.Config,
                MenuAction.Rename,
                MenuAction.Export,
                MenuAction.Template,
                MenuAction.Rules,
                MenuAction.Replace,
                MenuAction.Favorite,
                MenuAction.Delete,
            ) else listOfNotNull(
                MenuAction.Update.takeIf { !profile.local },
                MenuAction.Edit,
                MenuAction.Template.takeIf { profile.type == Profile.Type.Url },
                MenuAction.Favorite,
                MenuAction.Support.takeIf { support != null },
                MenuAction.Renew.takeIf { renew != null },
                // No announcements — no item, as no link — no «Продлить».
                MenuAction.Announcements.takeIf { state.announcements.any { it.profile == profile.uuid.toString() } },
                MenuAction.Share.takeIf { !profile.local },
                // A link the TV can load itself; a TV has no camera to scan another TV with.
                MenuAction.SendTv.takeIf { !tv && subscriptionLink(profile.source) != null },
                MenuAction.Delete,
            ),
            favorite = profile.uuid in state.favorites,
            template = templateLabel(profile),
            local = state.local?.takeIf { profile.local && it.uuid == profile.uuid },
            rules = state.ruleCounts[profile.uuid] ?: 0,
            onExport = onLocalExport,
            onPick = onLocalPick,
            onReplace = onLocalReplace,
            onAction = onAction@{ action ->
                // These go on inside the sheet, which stays open across the system window.
                when (action) {
                    MenuAction.Export -> return@onAction guard(R.string.local_export) { onLocalStep(LocalStep.Export) }
                    MenuAction.Replace -> return@onAction guard(R.string.local_replace) {
                        onLocalStep(LocalStep.Replace)
                        onLocalPick()
                    }
                    else -> Unit
                }
                afterMenu = when (action) {
                    MenuAction.Update -> ({ onUpdate(profile.uuid) })
                    MenuAction.Edit, MenuAction.Rename -> ({ onEdit(profile) })
                    MenuAction.Config -> ({ onConfig(profile) })
                    MenuAction.Rules -> ({ onRules(profile) })
                    MenuAction.Export, MenuAction.Replace -> null
                    MenuAction.Template -> ({ onTemplate(profile) })
                    MenuAction.Renew -> ({ renew?.let(onOpenLink) })
                    MenuAction.Support -> ({ support?.let(onOpenLink) })
                    MenuAction.Announcements -> ({ showAnnouncements(profile.uuid) })
                    MenuAction.Share -> ({ share(profile) })
                    MenuAction.SendTv -> ({ onSendToTv(profile) })
                    // After the sheet has gone, so the row is seen moving to its group.
                    MenuAction.Favorite -> ({ onFavorite(profile.uuid) })
                    MenuAction.Delete -> ({ onDelete(profile) })
                }
                menuOpen = false
            },
            onDismiss = { menuOpen = false },
            onClosed = {
                menuFor = null
                onLocalMenu(null)
                afterMenu?.invoke()
                afterMenu = null
            },
        )
    }

    // A chosen row becomes the card on top. A list scrolled away from the card rides up to it; with
    // the remote the focus goes to the card's first button, since the focused row is gone.
    val cardFocus = remember { FocusRequester() }
    var shownActive by remember { mutableStateOf(active?.uuid) }

    LaunchedEffect(active?.uuid) {
        val switched = shownActive != null && active != null && active.uuid != shownActive

        shownActive = active?.uuid
        if (!switched) return@LaunchedEffect

        val card = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == ACTIVE_KEY }

        if (tv) runCatching { cardFocus.requestFocus() }
        if (card == null || card.offset < 0) list.animateScrollToItem(0)
    }

    val direction = LocalLayoutDirection.current
    val start = 16.dp + contentPadding.calculateStartPadding(direction)
    val end = 16.dp + contentPadding.calculateEndPadding(direction)

    // The pane glass, as on Home (F-550); the sheets above keep the other glass for now.
    GlassPanes { CompositionLocalProvider(LocalAirTabCards provides true) {
        PullToRefresh(
            refreshing = refreshing,
            onRefresh = onRefresh,
            top = contentPadding.calculateTopPadding(),
            modifier = modifier.fillMaxSize(),
        ) {
            val tabBackdrop = LocalGlassBackdrop.current
            val listBackdrop = rememberGlassBackdrop()
            val lifted = remember(listBackdrop) { listBackdrop?.let(::LiftedCards) }

            TvLazyColumn(
                state = list,
                overscrollEffect = bounce,
                modifier = Modifier.fillMaxSize().drawLifted(lifted, reorder).glassSourceOver(listBackdrop, tabBackdrop).screenInsets(),
                // Отступы списка, а не самого экрана: тогда карточки уходят под плавающую
                // панель вкладок и видны в просветах по её бокам (D-74). Each card owns its trailing
                // gap so the lazy item's bounds remain stable while it is dragged.
                contentPadding = PaddingValues(
                    start = start,
                    end = end,
                    top = 16.dp + contentPadding.calculateTopPadding(),
                    // 16 dp to the dock, as on «Прокси»: the dock floats 12 dp above the room the scaffold keeps for it
                    // (`DuckerScaffold`), and the last row brings its own [ROW_GAP].
                    bottom = 28.dp - (if (airAdd) AIR_ROW_GAP else ROW_GAP) + contentPadding.calculateBottomPadding(),
                ),
            ) {
                item(key = HEADER_KEY) {
                    // From the title to the first card as on «Прокси» to its search: one step. Two (D-104) matched the
                    // modes row «Прокси» had under its title until it went into the header (D-136).
                    ScreenHeader(stringResource(R.string.subscriptions_tab), Modifier.padding(bottom = TabHeaderGap)) {
                        if (state.announcements.isNotEmpty()) {
                            AnnouncementsBell(fresh = state.announcements.any(state::fresh), onClick = { showAnnouncements(null) })
                        }
                    }
                }

                // Заглушки, а не бесконечная полоска (D-92): так же, как на главной.
                if (!state.loaded) {
                    items(2) { ProfileSkeleton(Modifier.padding(bottom = GAP)) }
                }
                if (state.updateError.isNotEmpty()) {
                    item {
                        val failed = state.profiles.firstOrNull { it.uuid == state.updateErrorFor }
                        val fix = state.updateFailure?.kind?.fix

                        UpdateErrorCard(
                            name = failed?.shownName,
                            // In the current language: the stored text keeps the one it failed in (F-689).
                            reason = state.updateFailure?.text(LocalContext.current) ?: state.updateError,
                            failure = state.updateFailure,
                            // Что поможет именно при этой неудаче (D-227): подписка с карточки — та же.
                            action = when {
                                failed == null -> null
                                fix == Failure.Fix.Retry -> stringResource(R.string.update) to { onUpdate(failed.uuid) }
                                fix == Failure.Fix.EditLink -> stringResource(R.string.edit) to { onEdit(failed) }
                                fix == Failure.Fix.Support -> providerLink(failed.supportUrl)?.let { link ->
                                    stringResource(R.string.support) to { onOpenLink(link) }
                                }
                                else -> null
                            },
                            onDismiss = onDismissError,
                            modifier = Modifier.padding(bottom = GAP),
                        )
                    }
                }

                if (active != null) {
                    item(key = ACTIVE_KEY) {
                        ActiveCard(
                            profile = active,
                            state = state,
                            focus = cardFocus,
                            onUpdate = onUpdate,
                            onEdit = onEdit,
                            onMenu = openMenu,
                            onAddresses = onAddresses,
                            onRules = onRules,
                            onTemplate = onTemplate,
                        )
                    }

                    if (!airAdd && others.isNotEmpty()) {
                        item(key = OTHERS_KEY) {
                            // Straight on the picture in the glass style too, as Settings' section titles: its small pane
                            // of glass read as one more button (the owner, 19.11).
                            Text(
                                text = stringResource(R.string.other_subscriptions),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = ROW_INSET, top = 20.dp, bottom = 8.dp),
                            )
                        }
                    }
                }

                if (airAdd && state.profiles.isNotEmpty()) {
                    item(key = OTHERS_KEY) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (active != null && others.isNotEmpty()) stringResource(R.string.other_subscriptions) else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f).padding(start = ROW_INSET),
                            )
                            AirAddPill(onAdd)
                        }
                    }
                }

                itemsIndexed(others, key = { _, it -> it.uuid.toString() }) { index, profile ->
                    val key = profile.uuid.toString()
                    val favorite = profile.uuid in state.favorites
                    val above = others.getOrNull(index - 1)
                    val below = others.getOrNull(index + 1)
                    val up = stringResource(R.string.move_up)
                    val down = stringResource(R.string.move_down)

                    ProfileRow(
                        // Соседи расступаются плавно только при перестановке: в остальное время сдвиг
                        // спорил бы с ростом карточки при смене активной (D-121). Поднятая и
                        // доезжающая строки едут сами. The subscription that was active comes in as
                        // a row and fades in at its place.
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(ROW_FADE_MS),
                            fadeOutSpec = null,
                            placementSpec = if (reorder.active && reorder.dragged != key && reorder.settling != key) {
                                spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
                            } else null,
                        ),
                        reorder = reorder,
                        moved = lifted,
                        onLift = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onStep = { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) },
                        // TalkBack перетаскивать не умеет — те же перестановки действиями, в своей группе.
                        moves = listOfNotNull(
                            above?.takeIf { (it.uuid in state.favorites) == favorite }?.let {
                                CustomAccessibilityAction(up) { onMove(profile.uuid, it.uuid); onMoved(); true }
                            },
                            below?.takeIf { (it.uuid in state.favorites) == favorite }?.let {
                                CustomAccessibilityAction(down) { onMove(profile.uuid, it.uuid); onMoved(); true }
                            },
                        ),
                        profile = profile,
                        favorite = favorite,
                        updating = state.updating == profile.uuid,
                        rules = state.ruleCounts[profile.uuid] ?: 0,
                        upTo = cardFocus.takeIf { index == 0 && active != null },
                        onSelect = { onSelect(profile) },
                        onMenu = { openMenu(profile) },
                    )
                }

                if (state.loaded && state.profiles.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Symbols.Article,
                            title = stringResource(if (state.outOfSpace) R.string.no_space_title else R.string.ducker_no_subscription),
                            message = stringResource(if (state.outOfSpace) R.string.no_space_hint else R.string.subscriptions_empty),
                        )
                    }
                }

                // Карточки «Настройки приложения» здесь больше нет (D-98): настройки открывает
                // шестерёнка на главной, а карточку в конце списка закрывал «плюс» (D-97).
                // Идентификатор устройства переехал в настройки, в самый низ (D-103).
            }
        }
    } }
}

/**
 * The active subscription: the full card (D-121) — expiry, traffic, «Обновить», «Изменить» and
 * “⋯” with the rest. Filled the way a chosen node is on “Прокси” (D-101): black in the light theme,
 * white in the dark one. Отказ панели важнее выбора — такая карточка остаётся красной.
 */
@Composable
private fun ActiveCard(
    profile: Profile,
    state: SubscriptionsState,
    /** The remote's place on the card after another subscription is chosen. */
    focus: FocusRequester,
    onUpdate: (UUID) -> Unit,
    onEdit: (Profile) -> Unit,
    onMenu: (Profile) -> Unit,
    onAddresses: (Profile) -> Unit,
    onRules: (Profile) -> Unit,
    onTemplate: (Profile) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tv = LocalTv.current
    val air = LocalAirPalette.current
    // «Активна» is written only on Air's card, as a green badge (Q-83 elsewhere: its place and fill say it); TalkBack hears the state.
    val activeText = stringResource(R.string.ducker_active)

    // The glass style keeps the card in the theme's own glass, light on light and dark on dark (the owner, 17.11): an
    // inverted pane stood apart from every other one. Its place, the big card, says it is the active one (the owner, 17.11).
    val glassCard = LocalGlassBackdrop.current != null
    val container = when {
        air != null -> scheme.surfaceContainer
        profile.hwidBlocked -> scheme.errorContainer
        glassCard -> scheme.surface
        else -> scheme.primaryContainer
    }
    val content = when {
        air != null -> scheme.onSurface
        profile.hwidBlocked -> scheme.onErrorContainer
        glassCard -> scheme.onSurface
        else -> scheme.onPrimaryContainer
    }

    val shape = MaterialTheme.shapes.large
    Card(
        // Повторное касание по выбранной ничего не делает: смена профиля перезагружает конфиг
        // в работающем туннеле. Пульт входит на «Подписки» на неё (этап 6), но сама она фокус
        // не берёт — Compose не водит стрелками внутрь элемента, который сам в фокусе, а
        // нужны её кнопки.
        modifier = Modifier.fillMaxWidth()
            // Its buttons lie on the card's fill: below Android 10 the ring around them takes the card's ink (D-483).
            .then(if (tv) Modifier.ringInk(content) else Modifier)
            .tabEntry()
            .focusProperties { if (tv) canFocus = false },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        surfaceModifier = Modifier.clip(shape)
            .selectable(selected = true, interactionSource = null, indication = paneIndication(), role = Role.RadioButton, onClick = {})
            .semantics { stateDescription = activeText },
        resizing = true,
        // Swells where no button of it is touched, as Home's card does.
        ownClick = true,
    ) {
        // Another subscription chosen: the card stays in place, its content fades through to the
        // new one (Material's timings) and the height flows to it.
        AnimatedContent(
            targetState = profile,
            contentKey = { it.uuid },
            transitionSpec = {
                fadeIn(tween(CARD_FADE_IN_MS, delayMillis = CARD_FADE_OUT_MS)) togetherWith
                    fadeOut(tween(CARD_FADE_OUT_MS)) using
                    SizeTransform(clip = false) { _, _ -> spring(stiffness = Spring.StiffnessMediumLow) }
            },
            label = "activeCard",
        ) { shown ->
            val cardPadding = if (air != null) {
                PaddingValues(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 12.dp)
            } else PaddingValues(14.dp)
            Column(
                modifier = Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)).padding(cardPadding),
                verticalArrangement = Arrangement.spacedBy(if (air != null) 18.dp else 12.dp),
            ) {
                val showHwidWarning = shown.hwidBlocked || shown.hwidReason == "not_supported"
                val controlFill = LocalAirPalette.current.tone(if (LocalThemeDark.current) Color(0xFF272727) else Color(0xFFF1F1F1))
                val titleInset = 12.dp
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = if (air != null) 0.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // A name that opens with an emoji gives the logoless avatar that emoji rather than a letter,
                        // and the name beside it goes without it.
                        val emoji = if (air == null) null else remember(shown.shownName, shown.brandLogo) {
                            leadingEmoji(shown.shownName)?.takeIf { logoModel(shown.brandLogo) == null }
                        }
                        ActiveSubscriptionAvatar(shown.shownName, shown.brandLogo, emoji?.first)
                        Column(
                            modifier = Modifier.weight(1f).padding(start = titleInset),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val template = templateLabel(shown).takeIf { shown.template.isNotEmpty() || shown.templateRequested.isNotEmpty() }
                            val rules = state.ruleCounts[shown.uuid] ?: 0
                            val backups = if (shown.imported) shown.backups else 0
                            ProfileName(
                                shown,
                                favorite = shown.uuid in state.favorites,
                                rules = 0,
                                name = emoji?.second ?: shown.shownName,
                                style = if (air != null) MaterialTheme.typography.titleMedium
                                else LocalTextStyle.current.let { it.copy(fontSize = (it.fontSize.value + 1).sp) },
                                // Air: firmer than the other subscriptions' Medium names below it.
                                fontWeight = if (air != null) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            if (air != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // The card's state already tells TalkBack.
                                    StatusBadge(activeText, Modifier.clearAndSetSemantics {}, on = true)
                                    ActiveStatusPill(
                                        template = template,
                                        onTemplate = { onTemplate(shown) },
                                        rules = rules,
                                        onRules = { onRules(shown) },
                                        backups = backups,
                                        onAddresses = { onAddresses(shown) },
                                        fill = controlFill,
                                        ink = air.graphite,
                                    )
                                }
                            } else {
                                if (showHwidWarning) {
                                    ActiveHwidWarning(shown, LocalContentColor.current.copy(alpha = 0.7f))
                                }
                                CardFacts(
                                    template = template,
                                    onTemplate = { onTemplate(shown) },
                                    rules = rules,
                                    backups = backups,
                                    onRules = { onRules(shown) },
                                    onAddresses = { onAddresses(shown) },
                                )
                            }
                        }

                        if (air != null) {
                            // Edit lives in «⋯»; a config of one's own has no «Обновить», so its focus lands here.
                            val menuFocus = focus.takeIf { shown.local && shown.uuid == profile.uuid }
                            ActiveCardIconButton(
                                icon = ActiveCardMenuGlyph,
                                description = stringResource(R.string.more_actions),
                                ink = air.graphite,
                                onClick = { onMenu(shown) },
                                modifier = (menuFocus?.let { Modifier.focusRequester(it) } ?: Modifier)
                                    .padding(start = 8.dp).size(40.dp).background(controlFill, CircleShape),
                                iconSize = 18.dp,
                            )
                        }
                    }
                    if (air != null && showHwidWarning) {
                        ActiveHwidWarning(shown, scheme.error, Modifier.padding(start = ActiveAvatarSize + titleInset))
                    }
                }

                ActiveDetails(
                    profile = shown,
                    updating = state.updating == shown.uuid,
                    failed = state.updateError.isNotEmpty() && state.updateErrorFor == shown.uuid,
                    // The leaving content keeps no requester: one node takes the focus.
                    focus = focus.takeIf { shown.uuid == profile.uuid },
                    onUpdate = { onUpdate(shown.uuid) },
                    onEdit = { onEdit(shown) },
                    onMenu = { onMenu(shown) },
                )
            }
        }
    }
}

private val ActiveAvatarSize = 48.dp

/** The provider's logo, else the name's leading [emoji], else its first letter; also over its announcements. */
@Composable
internal fun ActiveSubscriptionAvatar(name: String, logo: String?, emoji: String?, size: Dp = ActiveAvatarSize) {
    val scale = size / ActiveAvatarSize
    val dark = LocalThemeDark.current
    val fill = LocalAirPalette.current.tone(when {
        !dark -> Color(0xFFF0F0F0)
        MaterialTheme.colorScheme.background == Color.Black -> Color(0xFF222222)
        else -> Color(0xFF272727)
    })
    val model = remember(logo) { logoModel(logo) }
    var failed by remember(model) { mutableStateOf(false) }

    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        if ((model == null || failed) && emoji != null) {
            Text(
                text = emoji,
                modifier = Modifier.clearAndSetSemantics {},
                fontSize = (22 * scale).sp,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        } else if (model == null || failed) {
            val initial = name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
            Text(
                text = initial,
                modifier = Modifier.clearAndSetSemantics {},
                color = LocalAirPalette.current.tone(if (dark) Color(0xFFC6C6C6) else Color(0xFF464646)),
                fontSize = (20 * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        } else {
            key(model) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    onError = { failed = true },
                )
            }
        }
    }
}

/**
 * A subscription that is not active: one row on the shared backing, without a logo (stage 19,
 * package 4). Touching it makes it active; “⋯” opens its actions (D-121).
 */
@Composable
private fun ProfileRow(
    modifier: Modifier,
    reorder: ProfileReorder,
    moved: LiftedCards?,
    onLift: () -> Unit,
    onStep: () -> Unit,
    moves: List<CustomAccessibilityAction>,
    profile: Profile,
    favorite: Boolean,
    updating: Boolean,
    /** Свои правила подписки — маленьким значком у имени (D-123). */
    rules: Int,
    /**
     * The remote's Up from the first row: the active card's first button, where the remote enters the card, as Up
     * from a row on «Прокси» goes to the left column. Compose took the nearest one, «Изменить».
     */
    upTo: FocusRequester?,
    onSelect: () -> Unit,
    onMenu: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val key = profile.uuid.toString()
    val lifted = reorder.dragged == key

    // Keep the released card above its neighbours until it reaches its place and is put down.
    val up = lifted || (reorder.settling == key && reorder.arrived != key)
    val lift by animateFloatAsState(if (up) 1f else 0f, tween(LIFT_MS), label = "lift")
    val raised = lifted || reorder.settling == key || lift > 0f
    val backdrop = LocalGlassBackdrop.current
    val glass = backdrop != null
    val air = LocalAirPalette.current
    val shape = if (air != null) AirProfileRowShape else MaterialTheme.shapes.large
    val liftedCard = if (moved != null) {
        val layer = rememberGraphicsLayer()
        remember(layer) { LiftedCard(layer) }.also { card ->
            DisposableEffect(moved, key, card) {
                moved.cards[key] = card
                onDispose { moved.cards.remove(key) }
            }
        }
    } else null
    val onList = liftedCard != null && reorder.over(key)
    // The pane glass: the row swells under a finger, not under its «⋯».
    val swell = rememberGlassPress()

    // The row is lifted with the finger still down: its press highlight would stay on the card all
    // the way, a grey card. The press is called off at the lift.
    val interactions = remember { MutableInteractionSource() }
    var press by remember { mutableStateOf<PressInteraction.Press?>(null) }

    LaunchedEffect(interactions) {
        interactions.interactions.collect {
            when (it) {
                is PressInteraction.Press -> press = it
                is PressInteraction.Release, is PressInteraction.Cancel -> press = null
            }
        }
    }
    LaunchedEffect(lifted) {
        if (lifted) press?.let { interactions.emit(PressInteraction.Cancel(it)) }
    }

    // Пульт (этап 6): фокус, взятый строкой, к её «⋯» уже не пускает — Compose не водит
    // стрелками внутрь элемента, который сам в фокусе. ОК — выбрать, вправо — «⋯».
    val self = remember { FocusRequester() }
    val menu = remember { FocusRequester() }
    val tv = LocalTv.current

    Box(
        modifier.fillMaxWidth().padding(bottom = if (air != null) AIR_ROW_GAP else ROW_GAP).zIndex(if (raised) 1f else 0f).then(
            if (liftedCard == null) Modifier
            else Modifier.onGloballyPositioned { liftedCard.position = it.positionInRoot() }.drawWithContent {
                // Moved, it is drawn over the list ([drawLifted]); never here while its glass shows the list, then with it.
                if (onList || reorder.over(key)) liftedCard.layer.record { this@drawWithContent.drawContent() } else drawContent()
            },
        ),
    ) {
        // The opaque surface and its cached Air shadow travel together in the existing drag layer.
        Row(
            modifier = Modifier.fillMaxWidth()
                .graphicsLayer {
                    translationY = reorder.offset(key)
                    scaleX = 1f + LIFT_SCALE * lift
                    scaleY = scaleX
                    shadowElevation = if (air == null) LIFT_SHADOW.toPx() * lift else 0f
                    this.shape = shape
                }
                .glassPressSwell(swell)
                .then(
                    if (glass) {
                        Modifier.glass(if (onList) moved?.backdrop else backdrop, GlassMaterial.Surface, shape, press = swell)
                    } else if (air != null) {
                        Modifier
                    } else {
                        Modifier.airShadow(shape)
                    }
                )
                .clip(shape)
                // Air: flat and quieter than the active card (the owner's mock-up, 01.12); one fill whether resting or
                // lifted, so a drag changes no color.
                .then(if (!glass) Modifier.background(air?.let { airQuietFill(it) } ?: scheme.surface) else Modifier)
                .then(if (air?.oled == true) Modifier.border(1.dp, AirOledEdge, shape) else Modifier)
                .then(if (tv) Modifier.ringCorner(ROW_CORNER) else Modifier)
                .focusRequester(self)
                .focusProperties {
                    if (tv) {
                        end = menu
                        if (upTo != null) this.up = upTo
                    }
                }
                .selectable(
                    selected = false,
                    interactionSource = interactions,
                    indication = paneIndication(),
                    role = Role.RadioButton,
                    onClick = onSelect,
                )
                .semantics { customActions = moves }
                // Outside the reordering, which takes the whole gesture once the row is lifted: it lets go then.
                .glassPressOwnTouch(swell)
                .reorderable(reorder, key, scale = { 1f + LIFT_SCALE * lift }, onLift = onLift, onStep = onStep)
                .heightIn(min = if (air != null) 66.dp else ROW_HEIGHT)
                // On the pane glass «⋯» is a circle, as far from the row's end as from its top and bottom.
                .padding(start = ROW_INSET, end = if (glassPanesOn()) (ROW_HEIGHT - GLASS_ICON_BUTTON) / 2 - GLASS_ICON_INSET else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = if (air != null) 12.dp else 15.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ProfileName(
                        profile, favorite, rules,
                        style = if (air != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                        // Air: titleSmall's own Medium, a step under the active card's SemiBold (the owner, 01.12).
                        fontWeight = if (air != null) FontWeight.Medium else FontWeight(450),
                    )

                    Text(
                        text = profileSummary(profile, updating),
                        style = MaterialTheme.typography.bodySmall,
                        // Air: the active card's traffic gray (the owner, 01.12).
                        color = if (!profile.imported) scheme.error
                        else air?.proxyTiles(LocalThemeDark.current)?.protocol ?: scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // The panel's refusal: on the card it is red all over, in a row — its line.
                    if (profile.hwidBlocked || profile.hwidReason == "not_supported") {
                        Text(
                            text = stringResource(hwidLimit(profile)),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.error,
                        )
                    }
                }

                // Air: the active card's «⋯», its dots, gaps and ink, without its circle (the owner, 30.11).
                if (air != null) ActiveCardIconButton(
                    icon = ActiveCardMenuGlyph,
                    description = stringResource(R.string.more_actions),
                    ink = air.graphite,
                    onClick = onMenu,
                    modifier = Modifier.focusRequester(menu).size(40.dp),
                    iconSize = 18.dp,
                )
                else PaneIconButton(onClick = onMenu, modifier = Modifier.focusRequester(menu).then(if (tv) Modifier.ownLeft(self) else Modifier)) {
                    Icon(Symbols.MoreHoriz, contentDescription = stringResource(R.string.more_actions))
                }
            }
        }
    }
}

/** The name with a star when it is a favourite and the rules badge (D-123). */
@Composable
private fun ProfileName(
    profile: Profile,
    favorite: Boolean,
    rules: Int,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight = FontWeight.Medium,
    name: String = profile.shownName,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = name.asName(),
            style = style.named(),
            fontWeight = fontWeight,
            modifier = Modifier.weight(1f, fill = false),
            // Under an enlarged font up to three lines (D-408): at 1.78 «🦆 Утка в и…» was all of it, and two lines still
            // cut «🦆 Утка в пруду — семейная подписка» at 2.0 on a narrow phone.
            maxLines = if (LocalDensity.current.fontScale > 1f) 3 else 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (favorite) {
            Icon(
                Symbols.Star,
                contentDescription = stringResource(R.string.favorite_marked),
                modifier = Modifier.size(14.dp),
                tint = LocalAirPalette.current?.graphite ?: LocalContentColor.current,
            )
        }
        if (rules > 0) RulesBadge(rules)
    }
}

private fun hwidLimit(profile: Profile): Int =
    if (profile.hwidReason == "not_supported") R.string.limit_hwid_required else R.string.limit_max_devices

@Composable
private fun ActiveHwidWarning(profile: Profile, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(hwidLimit(profile)),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = color,
    )
}

private val ActiveStatusHeight = 24.dp
private val ActiveStatusIconSize = 14.dp
private val ActiveStatusGap = 6.dp
private val ActiveStatusEdgePadding = 8.dp
private const val ActiveStatusDamping = 0.80f
private const val ActiveStatusStiffness = 380f
private val ActiveStatusSizeSpring = spring<IntSize>(dampingRatio = ActiveStatusDamping, stiffness = ActiveStatusStiffness)
private val ActiveStatusAlphaSpring = spring<Float>(dampingRatio = ActiveStatusDamping, stiffness = ActiveStatusStiffness)

@Composable
private fun ActiveStatusPill(
    template: String?,
    onTemplate: () -> Unit,
    rules: Int,
    onRules: () -> Unit,
    backups: Int,
    onAddresses: () -> Unit,
    fill: Color,
    ink: Color,
) {
    val hasTemplate = template != null
    val hasRules = rules > 0
    val hasBackups = backups > 0
    val statusCount = listOf(hasTemplate, hasRules, hasBackups).count { it }
    AnimatedVisibility(
        visible = statusCount > 0,
        enter = expandIn(ActiveStatusSizeSpring, expandFrom = Alignment.TopStart) + fadeIn(ActiveStatusAlphaSpring),
        exit = shrinkOut(ActiveStatusSizeSpring, shrinkTowards = Alignment.TopStart) + fadeOut(ActiveStatusAlphaSpring),
    ) {
        val circleFraction by animateFloatAsState(
            targetValue = if (statusCount <= 1) 1f else 0f,
            animationSpec = ActiveStatusAlphaSpring,
            label = "Active subscription status shape",
        )
        val fraction = circleFraction.coerceIn(0f, 1f)
        Row(
            // Keep the header's height stable as visible statuses enter and leave.
            modifier = Modifier.height(ActiveStatusHeight).clip(CircleShape).background(fill),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActiveStatus(
                Symbols.Category, template, ink, onTemplate,
                circleFraction = fraction, first = true, last = !hasRules && !hasBackups,
            )
            ActiveStatus(
                Symbols.Tune,
                if (hasRules) pluralStringResource(R.plurals.subscription_rules_count, rules, rules) else null,
                ink,
                onRules,
                circleFraction = fraction, first = !hasTemplate, last = !hasBackups,
            )
            ActiveStatus(
                Symbols.AltRoute,
                if (hasBackups) pluralStringResource(R.plurals.subscription_backup_addresses, backups, backups) else null,
                ink,
                onAddresses,
                circleFraction = fraction, first = !hasTemplate && !hasRules, last = true,
            )
        }
    }
}

@Composable
private fun ActiveStatus(
    icon: ImageVector,
    description: String?,
    ink: Color,
    onClick: () -> Unit,
    circleFraction: Float,
    first: Boolean,
    last: Boolean,
) {
    AnimatedVisibility(
        visible = description != null,
        enter = expandHorizontally(ActiveStatusSizeSpring, expandFrom = Alignment.Start) + fadeIn(ActiveStatusAlphaSpring),
        exit = shrinkHorizontally(ActiveStatusSizeSpring, shrinkTowards = Alignment.Start) + fadeOut(ActiveStatusAlphaSpring),
    ) {
        val leadingEdge by animateFloatAsState(if (first) 1f else 0f, ActiveStatusAlphaSpring, label = "Status start inset")
        val trailingEdge by animateFloatAsState(if (last) 1f else 0f, ActiveStatusAlphaSpring, label = "Status end inset")
        val segmentWidth = lerp(ActiveStatusIconSize + ActiveStatusGap, ActiveStatusHeight, circleFraction)
        val edgeInset = lerp(ActiveStatusEdgePadding - ActiveStatusGap / 2, 0.dp, circleFraction)
        val startInset = edgeInset * leadingEdge.coerceIn(0f, 1f)
        val endInset = edgeInset * trailingEdge.coerceIn(0f, 1f)
        val tapping = if (description != null) {
            Modifier.clickable(interactionSource = null, indication = ripple(), role = Role.Button, onClick = onClick)
        } else Modifier
        // The edge inset belongs to the touch target. The pill clips all status ripples to its outline.
        Box(
            modifier = Modifier.size(width = segmentWidth + startInset + endInset, height = ActiveStatusHeight)
                .then(tapping)
                .padding(start = startInset, end = endInset),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(ActiveStatusIconSize), tint = ink)
        }
    }
}

private val ActiveCardMenuGlyph = ImageVector.Builder("Active subscription menu", 18.dp, 18.dp, 24f, 24f)
    .path(fill = SolidColor(Color.Black)) {
        val radius = 1.65f
        for (center in listOf(5f, 12f, 19f)) {
            moveTo(center - radius, 12f)
            arcTo(radius, radius, 0f, false, true, center + radius, 12f)
            arcTo(radius, radius, 0f, false, true, center - radius, 12f)
            close()
        }
    }.build()

@Composable
private fun ActiveCardIconButton(
    icon: ImageVector,
    description: String?,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier,
    iconSize: Dp,
) {
    Box(
        modifier = modifier.clip(CircleShape)
            .then(if (description != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(iconSize), tint = ink)
    }
}

@Composable
private fun CardFacts(
    template: String?,
    onTemplate: () -> Unit,
    rules: Int,
    backups: Int,
    onRules: () -> Unit,
    onAddresses: () -> Unit,
) {
    if (template == null && rules == 0 && backups == 0) return

    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (template != null) Fact(Symbols.Category, template, onTemplate)
        if (rules > 0) Fact(Symbols.Tune, pluralStringResource(R.plurals.subscription_rules_count, rules, rules), onRules)
        if (backups > 0) {
            Fact(Symbols.AltRoute, pluralStringResource(R.plurals.subscription_backup_addresses, backups, backups), onAddresses)
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String, onClick: () -> Unit) {
    val color = LocalContentColor.current.copy(alpha = 0.7f)

    Row(
        modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = color, maxLines = 1)
    }
}

/** У подписки есть свои правила: значок и число, в цвет текста карточки (D-123). */
@Composable
private fun RulesBadge(count: Int) {
    val color = LocalContentColor.current

    Row(
        modifier = Modifier.clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Symbols.Tune, contentDescription = stringResource(R.string.rules_title), modifier = Modifier.size(12.dp))
        Text(formatCount(count), style = MaterialTheme.typography.labelSmall)
    }
}

/** Строка неактивной подписки под именем: срок и трафик одной строкой (D-121). */
@Composable
private fun profileSummary(profile: Profile, updating: Boolean): String {
    if (!profile.imported) return stringResource(R.string.profile_not_loaded)
    if (updating) return stringResource(R.string.updating)
    if (profile.local) return stringResource(R.string.profile_local)

    val used = profile.upload + profile.download
    val parts = listOfNotNull(
        profile.expire.takeIf { it > 0 }?.let { stringResource(R.string.valid_until, formatDate(it)) },
        // Один вид у всех: «50 ГБ из 200 ГБ», без лимита — «50 ГБ из ∞».
        when {
            profile.total > 0 -> "${formatBytes(used)} ${stringResource(R.string.ducker_traffic_of, formatBytes(profile.total))}"
            used > 0 -> "${formatBytes(used)} ${stringResource(R.string.ducker_traffic_of, UNLIMITED)}"
            profile.expire <= 0 -> stringResource(R.string.traffic_unlimited)
            else -> null
        },
    )

    return parts.joinToString(stringResource(R.string.separator))
}

/** Подробности активной подписки: срок, трафик и действия. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveDetails(
    profile: Profile,
    updating: Boolean,
    failed: Boolean,
    focus: FocusRequester?,
    onUpdate: () -> Unit,
    onEdit: () -> Unit,
    onMenu: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current

    // Air: the update line sits close under the bar (the owner, 30.11: «слишком много пустоты»).
    Column(verticalArrangement = Arrangement.spacedBy(if (air != null) 10.dp else 12.dp)) {
        // Подписка, которая ни разу не загрузилась, лежит в списке наравне с рабочими,
        // и раньше отличалась от них только нулевым трафиком (D-83). Говорим прямо:
        // цифр у неё нет и не будет, пока не починят ссылку.
        val loaded = profile.imported

        if (!loaded) {
            // На залитой карточке красный теряется, там хватает самих слов.
            Text(
                stringResource(R.string.profile_not_loaded),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
            )
            Text(
                stringResource(R.string.profile_not_loaded_hint),
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.7f),
            )
        } else if (profile.local) {
            // Свой конфиг: трафика и срока у него нет, счётчик «0 Б» только путал (D-125).
            Text(
                stringResource(R.string.profile_local),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
            )
        } else {
            val used = profile.upload + profile.download

            // The plan as one block (Q-83): how much on the left, until when on the right, the bar under them.
            Column(verticalArrangement = Arrangement.spacedBy(if (air != null) 10.dp else 8.dp)) {
                // The date goes under the traffic when the two do not fit on one line: in a row it took its full
                // width first, and under the largest font the traffic was left a column one word wide.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.Bottom,
                ) {
                    val traffic = "${formatBytes(used)} ${stringResource(R.string.ducker_traffic_of,
                        if (profile.total > 0) formatBytes(profile.total) else UNLIMITED)}"
                    // Air: the date leads, as on Home, and the traffic follows it in the quieter ink.
                    if (air != null) {
                        if (profile.expire > 0) {
                            Text(
                                stringResource(R.string.valid_until, formatDate(profile.expire)),
                                modifier = Modifier.padding(end = 12.dp),
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                        }
                        Text(
                            traffic,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            // The proxy tiles' protocol gray, as the update line (the owner, 30.11).
                            color = air.proxyTiles(LocalThemeDark.current).protocol,
                        )
                        return@FlowRow
                    }
                    Text(
                        traffic,
                        // The gap to the date on one line; at a line's end it shows nothing.
                        modifier = Modifier.padding(end = 12.dp),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                    )
                    if (profile.expire > 0) {
                        Text(
                            stringResource(R.string.valid_until, formatDate(profile.expire)),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal,
                            color = LocalContentColor.current.copy(alpha = 0.7f),
                        )
                    }
                }

                // Шкала вместо разделительной линии (D-102): та же, что на главной, только
                // в цвет текста карточки — белая на залитой, чёрная на обычной.
                if (profile.total > 0) {
                    ThinBar(
                        fraction = (used.toFloat() / profile.total).coerceIn(0f, 1f),
                        color = air?.graphite ?: LocalContentColor.current,
                        trackColor = (air?.graphite ?: LocalContentColor.current).copy(alpha = 0.15f),
                        height = if (air != null) AirBarHeight else 6.dp,
                        wave = LocalTrafficWave.current,
                    )
                }
            }
        }
        if (air != null) {
            if (!profile.local) AirUpdateRow(profile.updatedAt.takeIf { loaded }, updating, failed, focus, onUpdate)
            return@Column
        }

        // Кнопки залиты (D-102): прозрачные с тонкой обводкой сливались с чёрной
        // карточкой — белые (в тёмной теме — чёрные).
        val action = when {
            profile.hwidBlocked -> scheme.surface
            else -> scheme.onPrimaryContainer
        }
        val onAction = when {
            profile.hwidBlocked -> scheme.onSurface
            else -> scheme.primaryContainer
        }
        val first = focus?.let { Modifier.focusRequester(it) } ?: Modifier
        // Half as much air again above and below the buttons as the card's other steps.
        // Centred: «Обновить» takes 48 dp for its 40 dp pane, the round ones 40, which stood 4 dp higher (the owner, 19.11).
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 7.dp),
        ) {
            // Своему конфигу обновляться неоткуда: «Обновить» шло по пустой ссылке с ошибкой.
            // Итог — в самой кнопке, как на главной (D-119): «Обновлено» или «Не удалось».
            if (!profile.local) {
                val shown = rememberUpdateShown(updating, failed)

                val active = !updating && shown != UpdateShown.Busy

                // С пульта на время обновления кнопка держит фокус (D-158).
                CardAction(onClick = { if (active) onUpdate() }, container = action, content = onAction,
                    enabled = keepFocus(active), modifier = first.weight(1f)) {
                    UpdateLabel(shown, LocalTextStyle.current, 18.dp)
                }
            }

            // «Обновить» alone is wide and the pencil is round, as «⋯» (glass, the phone's Air): a labelled middle button stood off the
            // card's centre and read as shifted (the owner, 17.11). A config of one's own has no «Обновить».
            // Round, 40 dp as the rows' «⋯»: 48 wide on the 40 dp tall row, they were ovals (the owner, 19.11).
            val round = LocalGlassBackdrop.current != null || !LocalTv.current
            val roundSize = if (round) Modifier.size(GLASS_ICON_BUTTON) else Modifier.width(48.dp)
            if (round && !profile.local) {
                CardAction(onClick = onEdit, container = action, content = onAction, modifier = roundSize) {
                    Icon(Symbols.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(20.dp))
                }
            } else {
                CardAction(onClick = onEdit, container = action, content = onAction,
                    modifier = (if (profile.local) first else Modifier).weight(1f)) {
                    Icon(Symbols.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    FitLabel(stringResource(R.string.edit), LocalTextStyle.current, Modifier.padding(start = 6.dp))
                }
            }

            CardAction(onClick = onMenu, container = action, content = onAction, modifier = roundSize) {
                Icon(
                    Symbols.MoreHoriz,
                    contentDescription = stringResource(R.string.more_actions),
                    // The rows' bolder 24 dp dots.
                    modifier = Modifier.size(if (round) 24.dp else 20.dp),
                )
            }
        }
    }
}

/** Air's flat traffic bar here and on Home: 30 % under the 6.3 dp of 30.11 (the owner, 01.12); the wave keeps its own. */
internal val AirBarHeight = 4.4.dp

/** Air: when the subscription was last fetched on the left, «Обновить» as a plain label on the right. */
@Composable
private fun AirUpdateRow(updatedAt: Long?, updating: Boolean, failed: Boolean, focus: FocusRequester?, onUpdate: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (updatedAt != null && updatedAt > 0) stringResource(R.string.updated_ago, updatedAgo(updatedAt)) else "",
            modifier = Modifier.weight(1f),
            // Smaller and paler than the traffic line above it (the owner, 01.12, twice): a footnote, not a fact.
            style = MaterialTheme.typography.labelSmall,
            color = scheme.outline.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val shown = rememberUpdateShown(updating, failed)
        val active = !updating && shown != UpdateShown.Busy
        // The touch reaches into the card's padding so the word itself lines up with the «⋯» above.
        Row(
            modifier = (focus?.let { Modifier.focusRequester(it) } ?: Modifier)
                .offset(x = 8.dp)
                .clip(CircleShape)
                // С пульта на время обновления кнопка держит фокус (D-158).
                .clickable(enabled = keepFocus(active), role = Role.Button) { if (active) onUpdate() }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides (LocalAirPalette.current?.graphite ?: scheme.onSurface)) {
                UpdateLabel(shown, MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), 18.dp, icons = false)
            }
        }
    }
}

/** «2 ч назад» in the app's language, refreshed every minute on screen and at once on return, as Home's date. */
@Composable
private fun updatedAgo(at: Long): String {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(System.currentTimeMillis(), at) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(60_000)
            }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        RelativeDateTimeFormatter.getInstance(
            ULocale.forLocale(locale), null, RelativeDateTimeFormatter.Style.SHORT, DisplayContext.CAPITALIZATION_NONE,
        )
    }
    val minutes = ((now - at) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> format.format(RelativeDateTimeFormatter.Direction.PLAIN, RelativeDateTimeFormatter.AbsoluteUnit.NOW)
        minutes < 60 -> format.format(minutes.toDouble(), RelativeDateTimeFormatter.Direction.LAST, RelativeDateTimeFormatter.RelativeUnit.MINUTES)
        minutes < 24 * 60 -> format.format((minutes / 60).toDouble(), RelativeDateTimeFormatter.Direction.LAST, RelativeDateTimeFormatter.RelativeUnit.HOURS)
        else -> format.format((minutes / (24 * 60)).toDouble(), RelativeDateTimeFormatter.Direction.LAST, RelativeDateTimeFormatter.RelativeUnit.DAYS)
    }
}

private enum class MenuAction(val icon: ImageVector, val label: Int) {
    Update(Symbols.Refresh, R.string.update),
    Edit(Symbols.Edit, R.string.edit),
    Template(Symbols.Category, R.string.config_template),
    Renew(Symbols.CreditCard, R.string.renew),
    Support(Symbols.SupportAgent, R.string.support),
    Announcements(Symbols.Notifications, R.string.announcements),
    Share(Symbols.QrCode2, R.string.share_qr),
    SendTv(Symbols.Send, R.string.send_tv_title),
    Favorite(Symbols.StarOutline, R.string.favorite),
    Delete(Symbols.DeleteOutline, R.string.delete_subscription_action),
    // A local config's (D-664).
    Config(Symbols.Code, R.string.config_open),
    Rename(Symbols.Edit, R.string.rename),
    Export(Symbols.IosShare, R.string.local_export),
    Rules(Symbols.Tune, R.string.rules_title),
    Replace(Symbols.FileOpen, R.string.local_replace),
}

/** The same actions apply to active and inactive subscriptions. */
@Composable
private fun ProfileMenu(
    open: Boolean,
    name: String,
    actions: List<MenuAction>,
    favorite: Boolean,
    /** What «Конфигурация» is set to, under its name. */
    template: String,
    onAction: (MenuAction) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    /** A local config's sheet (D-664): its size under the name, and the step it went on to. */
    local: LocalSheet? = null,
    /** How many own rules: beside «Мои правила». */
    rules: Int = 0,
    onExport: (bare: Boolean) -> Unit = {},
    onPick: () -> Unit = {},
    onReplace: () -> Unit = {},
) {
    val favoriteIcon = if (favorite) Symbols.Star else MenuAction.Favorite.icon
    val favoriteLabel = stringResource(if (favorite) R.string.unfavorite else R.string.favorite)
    val titleAction: (@Composable () -> Unit)? = if (LocalAirPalette.current != null) {
        {
            Box(
                modifier = Modifier.minimumInteractiveComponentSize().size(38.dp)
                    .sheetButton(CircleShape, raised = true) { onAction(MenuAction.Favorite) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(favoriteIcon, contentDescription = favoriteLabel, modifier = Modifier.size(20.dp))
            }
        }
    } else null

    val step = local?.step ?: LocalStep.Menu
    val separator = stringResource(R.string.separator)
    val context = LocalContext.current
    val sizeText = { bytes: Long -> context.formatBytes(bytes) }
    val deleteLabel = stringResource(if (local != null) R.string.delete_local_action else MenuAction.Delete.label)
    val actionLabel = @Composable { action: MenuAction ->
        when {
            action == MenuAction.Favorite -> favoriteLabel
            action == MenuAction.Delete -> deleteLabel
            action == MenuAction.Rules && rules > 0 -> stringResource(action.label) + separator + formatCount(rules)
            else -> stringResource(action.label)
        }
    }

    DuckerFloatingSheet(
        open = open,
        title = when (step) {
            LocalStep.Menu -> name.isolated()
            LocalStep.Export -> stringResource(R.string.local_export)
            LocalStep.Replace -> stringResource(R.string.local_replace)
        },
        busy = local?.busy == true,
        onDismiss = onDismiss,
        onClosed = onClosed,
        hint = when {
            local == null -> null
            step == LocalStep.Replace -> stringResource(R.string.local_replace_keeps)
            step == LocalStep.Export -> null
            else -> stringResource(R.string.local_config) + (local.size?.let { separator + sizeText(it) } ?: "")
        },
        titleAction = titleAction.takeIf { step == LocalStep.Menu },
        hintBesideAction = true,
    ) {
        if (local != null && step != LocalStep.Menu) {
            LocalStepContent(local, sizeText, onExport, onPick, onReplace)
        } else if (LocalFloatingSheet.current) {
            val quick = listOf(
                MenuAction.Update, MenuAction.Config, MenuAction.Edit, MenuAction.Rename, MenuAction.Export,
                MenuAction.Share, MenuAction.SendTv,
            ).filter(actions::contains)
            if (quick.size > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quick.forEach { action ->
                        val short = when (action) {
                            MenuAction.Share -> R.string.subscription_qr_short
                            MenuAction.SendTv -> R.string.subscription_tv_short
                            else -> action.label
                        }
                        SubscriptionQuickAction(
                            action.icon,
                            stringResource(short),
                            enabled = true,
                            onClick = { onAction(action) },
                            modifier = Modifier.weight(1f),
                            actionLabel = stringResource(action.label),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                val rows = listOf(
                    MenuAction.Template, MenuAction.Rules, MenuAction.Replace, MenuAction.Renew, MenuAction.Support,
                    MenuAction.Announcements,
                ).filter(actions::contains)
                if (rows.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().sheetSurface(AirSheetGroupShape)) {
                        rows.forEachIndexed { index, action ->
                            if (index > 0) SubscriptionSheetDivider()
                            SubscriptionSheetRow(
                                action.icon,
                                actionLabel(action),
                                onClick = { onAction(action) },
                                detail = template.takeIf { action == MenuAction.Template },
                                compact = true,
                            )
                        }
                    }
                }

                quick.singleOrNull()?.let { action ->
                    SheetButton(
                        text = stringResource(action.label),
                        busyText = "",
                        busy = false,
                        enabled = true,
                        tonal = true,
                        icon = action.icon,
                        onClick = { onAction(action) },
                    )
                }

                SheetButton(
                    text = deleteLabel,
                    busyText = "",
                    busy = false,
                    enabled = true,
                    danger = true,
                    icon = MenuAction.Delete.icon,
                    onClick = { onAction(MenuAction.Delete) },
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (action in actions) {
                    val icon = if (action == MenuAction.Favorite) favoriteIcon else action.icon
                    val label = actionLabel(action)
                    if (action == MenuAction.Delete) {
                        MenuLine(icon, label, MaterialTheme.colorScheme.error) { onAction(action) }
                    } else {
                        Card(
                            Modifier.fillMaxWidth(),
                            surfaceModifier = Modifier.clip(MaterialTheme.shapes.large).clickable(
                                interactionSource = null, indication = paneIndication(), role = Role.Button, onClick = { onAction(action) },
                            ),
                            ownClick = true,
                        ) {
                            MenuLine(icon, label, detail = template.takeIf { action == MenuAction.Template }, onClick = null)
                        }
                    }
                }
            }
        }
    }
}

/**
 * A local config's sheet after «Экспорт» or «Заменить файл» (D-664): the sheet stays open across the system window, and
 * how it went shows here, as «Добавить» shows its outcome.
 */
@Composable
private fun LocalStepContent(
    local: LocalSheet,
    sizeText: (Long) -> String,
    onExport: (bare: Boolean) -> Unit,
    onPick: () -> Unit,
    onReplace: () -> Unit,
) {
    val floating = LocalFloatingSheet.current
    val enabled = !local.busy
    // The rows as the menu's own: a group on the floating sheet, cards in the list form.
    val rows = @Composable { items: List<Triple<ImageVector, String, Pair<String?, () -> Unit>>> ->
        if (floating) {
            Column(Modifier.fillMaxWidth().sheetSurface(AirSheetGroupShape)) {
                items.forEachIndexed { index, (icon, text, action) ->
                    if (index > 0) SubscriptionSheetDivider()
                    SubscriptionSheetRow(icon, text, onClick = action.second, enabled = enabled, detail = action.first, compact = true)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { (icon, text, action) ->
                    Card(
                        Modifier.fillMaxWidth(),
                        surfaceModifier = Modifier.clip(MaterialTheme.shapes.large).clickable(
                            enabled = enabled, interactionSource = null, indication = paneIndication(), role = Role.Button,
                            onClick = action.second,
                        ),
                        ownClick = true,
                    ) {
                        MenuLine(icon, text, detail = action.first, onClick = null)
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        when (local.step) {
            LocalStep.Export -> {
                rows(
                    listOf(
                        Triple(Symbols.FileDownload, stringResource(R.string.local_export_whole), null to { onExport(false) }),
                        Triple(Symbols.VisibilityOff, stringResource(R.string.local_export_bare), null to { onExport(true) }),
                    ),
                )
                if (local.error.isNotEmpty()) FailureText(local.error)
                else if (local.busy || local.done != null) {
                    SheetCreepingProgress(busy = floating && local.busy) { shown ->
                        SheetButton(
                            text = stringResource(R.string.saving),
                            busyText = stringResource(R.string.saving),
                            busy = local.busy,
                            enabled = true,
                            progress = shown,
                            onClick = {},
                            doneText = local.done,
                        )
                    }
                }
            }

            LocalStep.Replace -> {
                if (local.picked.isNotEmpty()) {
                    // The chosen file; a tap chooses another.
                    rows(listOf(Triple(Symbols.FileOpen, local.picked, sizeText(local.pickedSize).takeIf { local.pickedSize > 0 } to onPick)))
                }
                if (local.error.isNotEmpty()) {
                    FailureText(local.error)
                    SheetButton(
                        text = stringResource(R.string.local_replace_other),
                        busyText = "",
                        busy = false,
                        enabled = enabled,
                        tonal = true,
                        icon = Symbols.FileOpen,
                        onClick = onPick,
                    )
                } else if (local.picked.isNotEmpty()) {
                    SheetCreepingProgress(busy = floating && local.busy) { shown ->
                        SheetButton(
                            text = stringResource(R.string.local_replace_confirm),
                            busyText = stringResource(R.string.local_replacing),
                            busy = local.busy,
                            enabled = true,
                            progress = shown,
                            onClick = { if (local.done == null) onReplace() },
                            doneText = local.done,
                        )
                    }
                }
            }

            LocalStep.Menu -> Unit
        }
    }
}

@Composable
private fun MenuLine(
    icon: ImageVector,
    text: String,
    color: Color = LocalContentColor.current,
    /** A second line: what the action is set to. */
    detail: String? = null,
    /** Null: the card around it takes the click. */
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = color)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Кнопка внутри карточки подписки: залитая пилюля, цвета задаёт карточка. */
@Composable
private fun CardAction(
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable RowScope.() -> Unit,
) {
    // The glass style: the same frosted button as Home's card.
    if (LocalGlassBackdrop.current != null) {
        GlassCardButton(onClick = onClick, modifier = modifier, enabled = enabled, padding = 8.dp, content = label)
        return
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        // On the phone 40 dp, as the glass ones, the touch still 48 dp; 48 read heavy (the owner, 23.11).
        modifier = modifier.heightIn(min = if (LocalTv.current) 48.dp else 40.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            // Выключается только «Обновить» на время обновления — и не сереет, как на главной:
            // кольцо и так говорит, что идёт.
            disabledContainerColor = container,
            disabledContentColor = content,
        ),
        content = label,
    )
}

/**
 * Обновление не удалось (D-83) — белой карточкой, как строки списка: красная плашка с текстовой
 * кнопкой оставалась от CMFA. Красный — только значок. Адреса из причины вычищены, как в карточке
 * «нет связи» на главной: экран первым уходит скриншотом в поддержку.
 */
@Composable
private fun UpdateErrorCard(
    name: String?,
    reason: String,
    failure: Failure?,
    action: Pair<String, () -> Unit>?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalAirPalette.current != null) {
        // The new config was refused while the VPN keeps the previous one (D-207): a warning, not an error.
        val reload = failure?.kind == Failure.Kind.Reload
        DuckerAlertCard(
            if (reload) AlertSeverity.Warning else AlertSeverity.Error,
            when {
                reload -> stringResource(R.string.config_reload_failed_title)
                name != null -> stringResource(R.string.update_failed_named, name.isolated())
                else -> stringResource(R.string.update_failed)
            },
            LogScrubber.scrub(reason),
            modifier,
            detail = failure?.detail?.takeIf { it.isNotBlank() }?.let { LogScrubber.scrub(it) },
            primary = action?.let { (label, onClick) -> AlertAction(label, onClick = onClick) },
            onDismiss = onDismiss,
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    val button = remember { FocusRequester() }
    // On a TV the remote comes into the card on its button, and Left from ✕ goes back to it: the button stands below
    // ✕, so Up from the subscription found ✕ first, and the page's rule sent Left from ✕ to the dock.
    val remote = LocalTv.current && action != null

    Card(
        modifier.fillMaxWidth()
            .then(if (remote) Modifier.focusProperties { onEnter = { button.requestFocus() } }.focusGroup() else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The badge's top level with the title's letters: centred on the first line it stood above the title (the
            // owner, 18.11).
            Box(
                modifier = Modifier.padding(top = 11.dp).size(32.dp).clip(CircleShape).background(scheme.error.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                // A bare mark in the round badge: the outlined circle drew a ring inside it.
                Icon(Symbols.PriorityHigh, contentDescription = null, tint = scheme.error, modifier = Modifier.size(18.dp))
            }

            Column(Modifier.weight(1f).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    // Подписка обновилась или поменяли настройку, а ядро новый конфиг не приняло
                    // (D-207): «не удалось обновить» тут неправда — VPN работает на прежнем.
                    text = when {
                        failure?.kind == Failure.Kind.Reload -> stringResource(R.string.config_reload_failed_title)
                        name != null -> stringResource(R.string.update_failed_named, name.isolated())
                        else -> stringResource(R.string.update_failed)
                    },
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = LogScrubber.scrub(reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )

                // Текст ядра для незнакомой ошибки — мелко: человеку он не нужен, поддержке нужен.
                if (!failure?.detail.isNullOrBlank()) {
                    Text(
                        text = LogScrubber.scrub(failure!!.detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                action?.let { (label, onClick) ->
                    Pill(
                        text = label, onClick = onClick, modifier = Modifier.padding(top = 4.dp).focusRequester(button),
                        selected = true,
                    )
                }
            }

            PaneIconButton(
                onClick = onDismiss,
                modifier = Modifier.offset(x = if (glassPanesOn()) -GLASS_BANNER_SHIFT else 0.dp).then(if (remote) Modifier.ownLeft(button) else Modifier),
            ) {
                Icon(Symbols.Close, contentDescription = stringResource(R.string.dismiss), tint = scheme.onSurfaceVariant)
            }
        }
    }
}

/** Заглушка карточки подписки (D-92). */
@Composable
private fun ProfileSkeleton(modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Skeleton(height = 44.dp, width = 44.dp)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Skeleton(height = 18.dp, width = 160.dp)
                    Skeleton(height = 12.dp, width = 120.dp)
                }
            }

            Skeleton(height = 14.dp, width = 200.dp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Skeleton(Modifier.weight(1f), height = 40.dp)
                Skeleton(Modifier.weight(1f), height = 40.dp)
            }
        }
    }
}

/**
 * The TV's «+» under its dock (D-97); on a phone the «Подписки» tab turns into «+ Добавить» instead (D-390).
 * The dock's highlight colours: a black circle on the light theme, a white one on the dark. Only the look: the
 * tap and the TalkBack label belong to the dock.
 */
@Composable
fun AddSubscriptionButton() {
    Box(
        modifier = Modifier.size(ACTION_SIZE)
            // Under the TV dock it wears the dock's soft shadow.
            .airShadow(CircleShape, MaterialTheme.colorScheme.primaryContainer)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Symbols.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/**
 * Air's other subscriptions and «+ Добавить», faded next to the active card (the owner, 01.12). Light: the page's recess
 * (#EAEAEA before the tint), seen on the page yet lighter and so less tinted than the track (the track's hue was loud,
 * Home's «Обновить» fill merged with the page). Dark: the page track (#1F1F1F, OLED #121212 with its edge); the card
 * track's #171717 under the card read as black, so the rows fade by their traffic-gray lines instead.
 */
@Composable
@ReadOnlyComposable
private fun airQuietFill(air: AirPalette): Color {
    val dark = LocalThemeDark.current
    return if (dark) air.segments(true, onPage = true).track else MaterialTheme.colorScheme.surfaceContainerLowest
}

/** Air's «+ Добавить» beside «Другие подписки»: the rows' fill; Home's «Обновить» pill's type, icon and ink. */
@Composable
private fun AirAddPill(onClick: () -> Unit) {
    val air = LocalAirPalette.current ?: return
    Row(
        Modifier.height(36.dp).clip(CircleShape).background(airQuietFill(air))
            .then(if (air.oled) Modifier.border(1.dp, AirOledEdge, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Symbols.Add, contentDescription = null, tint = air.graphite, modifier = Modifier.size(16.dp))
        Text(
            stringResource(R.string.add),
            style = MaterialTheme.typography.labelMedium,
            color = air.graphite,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

private const val UNLIMITED = "∞"

/** Keys of the list items that are not subscriptions; a subscription's key is its number. */
private const val HEADER_KEY = "header"
private const val ACTIVE_KEY = "active"
private const val OTHERS_KEY = "others"

/** The list's step: below the header (twice), the skeletons and the error card. */
private val GAP = 12.dp

/**
 * The glass style's cards being moved: each records itself into its [LiftedCard.layer] at its place, and [drawLifted]
 * draws it over the list, its glass on [backdrop], the list on the screen's picture. In the list its glass showed the
 * picture alone, a hole over the card beneath it (the owner, 24.11); on the list's picture it would show itself.
 */
private class LiftedCards(val backdrop: GlassBackdrop) {
    val cards = mutableStateMapOf<Any, LiftedCard>()
}

private class LiftedCard(val layer: GraphicsLayer) {
    /** Its place in the window. */
    var position by mutableStateOf(Offset.Zero)
}

/** The card [key] is drawn over the list: moved, or going back to its place and put down. */
private fun ProfileReorder.over(key: Any) = dragged == key || settling == key

/** Draws [lifted]'s moved cards over the list, the one under the finger on top. */
private fun Modifier.drawLifted(lifted: LiftedCards?, reorder: ProfileReorder): Modifier =
    if (lifted == null) this
    else drawWithContent {
        drawContent()
        val origin = lifted.backdrop.origin
        for (key in listOfNotNull(reorder.settling, reorder.dragged).distinct()) {
            val card = lifted.cards[key] ?: continue
            translate(card.position.x - origin.x, card.position.y - origin.y) { drawLayer(card.layer) }
        }
    }

/** Text inset and spacing for the compact subscription cards. */
// The nested cards' 20 dp: the active card's 28 dp read as a pill on a 66 dp row (the owner, 01.12).
private val AirProfileRowShape = RoundedCornerShape(AirNestedCorner)
private val ROW_INSET = 16.dp
private val ROW_HEIGHT = 74.dp
private val ROW_GAP = 10.dp
/** Air's rows a little closer (the owner, 01.12). */
private val AIR_ROW_GAP = 8.dp

/** The cards' corners, shared with `shapes.large` for the TV focus ring. */
private val ROW_CORNER = 24.dp

private const val ROW_FADE_MS = 220
private const val CARD_FADE_OUT_MS = 90
private const val CARD_FADE_IN_MS = 210

/** Поднятая карточка: насколько крупнее, какая тень, за сколько поднимается. */
private const val LIFT_SCALE = 0.03f
private val LIFT_SHADOW = 12.dp
private const val LIFT_MS = 150
