package com.github.kr328.clash.ui.config

import com.github.kr328.clash.ui.theme.AirPositive
import com.github.kr328.clash.ui.components.AirShadow
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.components.glassPanesOn
import com.github.kr328.clash.ui.components.ToolbarItem
import com.github.kr328.clash.ui.components.GlassToolbar
import com.github.kr328.clash.ui.components.GlassPress
import com.github.kr328.clash.ui.components.paneIndication
import com.github.kr328.clash.ui.components.rememberGlassPress
import com.github.kr328.clash.ui.components.glassPress
import com.github.kr328.clash.ui.components.glass
import com.github.kr328.clash.ui.components.GlassMaterial
import com.github.kr328.clash.ui.components.LocalGlassBackdrop
import com.github.kr328.clash.ui.components.BackButton
import com.github.kr328.clash.ui.components.sheetButton
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.SecureWindow
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.tvKeys
import com.github.kr328.clash.ui.components.tvKeyboardTop
import com.github.kr328.clash.ui.components.LocalTv
import com.github.kr328.clash.ui.components.lowWindow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import com.github.kr328.clash.ui.components.ringAnchor
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontFamily
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticsContainer
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import android.graphics.Typeface
import androidx.compose.runtime.withFrameNanos
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.ViewConfiguration
import androidx.compose.runtime.saveable.rememberSaveable
import com.github.kr328.clash.ui.components.PaneHeaderButton
import com.github.kr328.clash.ui.settings.SettingsStore
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import kotlin.math.roundToInt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerSheet
import com.github.kr328.clash.ui.components.resizingShadow
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.labelWeights
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.airShadow
import com.github.kr328.clash.ui.components.airEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.PublishSearchResultEvent
import io.github.rosemoe.sora.event.ScrollEvent
import io.github.rosemoe.sora.text.Content
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Конфиг подписки — посмотреть и поправить (D-124). Редактор — sora-editor: рисует только
 * видимые строки, так что конфиг в тысячи строк листается и правится без задержек. Проверяет
 * конфиг ядро — тем же разбором, что при загрузке; ошибку YAML можно нажать и перейти к строке.
 */
@Composable
fun ConfigScreen(
    state: ConfigState,
    onFormat:(text: String, apply: (String) -> Unit) -> Unit,
    onSave: (String) -> Unit,
    onSaveCopy: (String) -> Unit,
    onExport: (text: String, bare: Boolean) -> Unit,
    onResult: (ConfigResult?) -> Unit,
    onDirty: () -> Unit,
    /** The text after a pause in typing, to tell an edit undone back to the saved text (D-637). */
    onSettle: (String) -> Unit,
    /** Приложение уходит в фон с несохранённой правкой: её текст — в черновик (D-228). */
    onStash: (String) -> Unit,
    /** Ответ на вопрос о черновике: вернули правку в редактор или удалили. */
    onDraft: (restore: Boolean) -> Unit,
    onAskLeave: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Stage 15's lock is on: no screenshots of the config while it is open. */
    secure: Boolean = false,
) {
    SecureWindow(secure && state.open)

    val context = LocalContext.current
    val store = remember { SettingsStore(context) }

    var editor by remember { mutableStateOf<CodeEditor?>(null) }
    var canUndo by remember { mutableStateOf(false) }
    var canRedo by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var matches by remember { mutableIntStateOf(0) }
    var current by remember { mutableIntStateOf(-1) }
    // После замены к следующему — только по свежим позициям совпадений, см. replaceOne.
    var nextAfterSearch by remember { mutableStateOf(false) }
    // Размер шрифта запоминается: кому-то мелко, кому-то нужно больше строк на экране.
    var textSize by remember { mutableFloatStateOf(store.configTextSize) }
    // Во весь экран: остаются код и инструменты правки, остальное прячется.
    var full by rememberSaveable { mutableStateOf(false) }
    var showSections by remember { mutableStateOf(false) }
    var showSaveAs by remember { mutableStateOf(false) }
    // Высота плавающих кнопок: низ кода — над ними или над клавиатурой, что выше. До замера —
    // обычная (48 кнопка + 12 рамка + 32 поля), чтобы в первом кадре код не доходил до низа.
    val density = LocalDensity.current
    var bar by remember { mutableIntStateOf(with(density) { 92.dp.roundToPx() }) }
    // Редактор — кадром позже самого экрана (D-128): на слабом телефоне его создание и сборка
    // экрана в одном кадре рвали въезд. Кадр, а не пауза: на быстром это 8 мс.
    var ready by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        ready = true
    }

    fun resize(by: Float) {
        textSize = (textSize + by).coerceIn(MIN_TEXT, MAX_TEXT)
        store.configTextSize = textSize
        editor?.setTextSize(textSize)
    }

    // Выровненный текст и черновик — заменой в редакторе, а не новым текстом: так «Отменить»
    // вернёт прежний.
    fun replaceAll(editor: CodeEditor, tidy: String) {
        val text = editor.text
        val line = editor.cursor.leftLine
        val x = editor.offsetX
        val y = editor.offsetY
        val last = text.lineCount - 1

        text.replace(0, 0, last, text.getColumnCount(last), tidy)
        // Экран стоит где стоял: замена целиком уводила к курсору, и код дёргался.
        editor.setSelection(line.coerceAtMost(text.lineCount - 1), 0, false)
        editor.scrollTo(x, y, animate = false)
    }

    fun format() {
        val editor = editor ?: return

        onFormat(editor.text.toString()) { replaceAll(editor, it) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (state.dirty) editor?.let { onStash(it.text.toString()) }
    }

    fun closeSearch() {
        searching = false
        query = ""
        replacement = ""
        editor?.searcher?.takeIf { it.hasQuery() }?.stopSearch()
    }

    // Заменить найденное и перейти к следующему; не выделено ни одно — сначала к нему.
    // Переход — когда sora перепишет позиции совпадений: она ищет заново в своём потоке, и
    // сразу после замены позиции ещё старые, сдвинутые на разницу длин. По ним выделялся
    // кусок мимо совпадения, и следующее нажатие перепрыгивало настоящее.
    fun replaceOne() {
        val searcher = editor?.searcher?.takeIf { it.hasQuery() } ?: return

        if (searcher.isMatchedPositionSelected) {
            nextAfterSearch = true
            searcher.replaceCurrentMatch(replacement)
        } else {
            searcher.gotoNext()
        }
    }

    fun replaceAll() {
        val searcher = editor?.searcher?.takeIf { it.hasQuery() } ?: return
        val count = searcher.matchedPositionCount
        val deleted = replacement.isEmpty()

        if (count > 0) searcher.replaceAll(replacement) { onResult(ConfigResult.Replaced(count, deleted)) }
    }

    val colors = editorColors()

    // Низкое окно — телефон боком или половина экрана: шапка, подсказка и нижние кнопки съедали
    // почти всю высоту, коду оставалось три строки. Тогда всё — одной строкой сверху, как
    // «во весь экран», но с именем и записью; сам «во весь экран» там не нужен.
    val compact = lowWindow()
    val bare = full && !compact

    // The status bar hides in a low window for the whole app now (`HomeActivity`), the editor included.
    val onBack = { if (state.dirty) onAskLeave(true) else onClose() }

    // Пульт (D-158): код — одна кнопка, как поле ввода. Иначе фокус заходил в редактор, стрелки
    // двигали в нём курсор, и до «Сохранить» было не добраться. On OK the cursor comes up without a keyboard and
    // the arrows move it; OK again brings the keyboard from there; Back hides the keyboard, the next Back puts the
    // frame back on the code, from where Down leads to «Сохранить» (D-373).
    val keys = tvKeys()
    val tv = LocalTv.current
    val code = remember { FocusRequester() }
    val save = remember { FocusRequester() }
    var typing by remember { mutableStateOf(false) }
    val tvTyping = keys && typing
    // The back arrow in the top-left corner of either view. The remote returns there when the view changes: the
    // fullscreen button under the frame disappears with it, and the lost focus went to the tab under this screen.
    val corner = remember { FocusRequester() }
    var toCorner by remember { mutableStateOf(false) }
    // Air on a phone (D-637): its own header, note, search, floating tools and sheets, and no full screen — the editor
    // takes the screen anyway (the owner, 01.12). A low window keeps its one top row, in Air's cards; TV and the glass
    // style keep D-124's screen.
    val airLook = LocalAirPalette.current != null && !tv
    val airBar = airLook && !compact
    var hintClosed by rememberSaveable { mutableStateOf(false) }
    // The header's «Сохранить» spins for its own save only: a check is busy too, and the pill blinked its ring.
    var saving by remember { mutableStateOf(false) }
    // Keyed on the result too: a save quick enough to pass between two frames never shows `busy`, but always a result.
    LaunchedEffect(state.busy, state.result) { if (!state.busy) saving = false }

    LaunchedEffect(full, toCorner) {
        if (toCorner) {
            toCorner = false
            corner.requestFocus()
        }
    }

    fun view(fullscreen: Boolean) {
        full = fullscreen
        toCorner = keys
    }

    // Несохранённое — не терять одним «назад»: сначала спросить (ловит раньше, чем слой).
    BackHandler(enabled = state.dirty) { onAskLeave(true) }
    // Объявлен позже — ловит раньше: из полного экрана «назад» возвращает обычный вид.
    BackHandler(enabled = bare) { view(false) }
    // Air: Back closes the search first, as it closes a sheet.
    BackHandler(enabled = airBar && searching) { closeSearch() }

    BackHandler(enabled = keys && typing) {
        typing = false
        code.requestFocus()
    }

    // On a TV the keyboard lies over the app, whether or not it says how high it is (F-360, D-377): while it is shown
    // the code ends above its top, counted from where the code stands in the window (F-361).
    val keyboardTop = if (tv) tvKeyboardTop(tvTyping) else null
    val keyboardShown = keyboardTop != null
    var codeTop by remember { mutableIntStateOf(0) }

    // Строка с ошибкой — волной прямо в коде, пока её не поправят.
    LaunchedEffect(editor, state.result) {
        val editor = editor ?: return@LaunchedEffect
        val line = (state.result as? ConfigResult.Invalid)?.line?.minus(1)

        editor.diagnostics = DiagnosticsContainer().apply {
            if (line != null && line in 0 until editor.lineCount) {
                val text = editor.text
                val start = text.getCharIndex(line, 0)
                val end = text.getCharIndex(line, text.getColumnCount(line))

                if (end > start) addDiagnostic(DiagnosticRegion(start, end, DiagnosticRegion.SEVERITY_ERROR))
            }
        }
    }

    val ime = WindowInsets.ime
    val navigation = WindowInsets.navigationBars

    // The glass style on an upright phone: the tools and «Сохранить» in two glass bars at the bottom after the dock, riding
    // above the keyboard so they stay at hand while typing (the owner, 19.11); a low window and full screen keep their one
    // top row. The search opens in the tools' place there.
    val dockBar = glassPanesOn() && !compact && !bare
    val searchPanel: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchLines(side = compact) { line ->
                                Row(line, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        SheetField(
                                            value = query,
                                            onValue = {
                                                query = it
                                                val searcher = editor?.searcher ?: return@SheetField
                                                if (it.isEmpty()) searcher.takeIf { s -> s.hasQuery() }?.stopSearch()
                                                else searcher.search(it, EditorSearcher.SearchOptions(true, false))
                                            },
                                            placeholder = stringResource(R.string.config_search),
                                            enabled = true,
                                            machine = true,
                                        )
                                    }

                                    if (dockBar) {
                                        GlassToolbar(
                                            listOf(
                                                ToolbarItem(stringResource(R.string.config_search_previous), Symbols.KeyboardArrowUp, enabled = matches > 0) {
                                                    editor?.searcher?.takeIf { it.hasQuery() }?.gotoPrevious()
                                                },
                                                ToolbarItem(stringResource(R.string.config_search_next), Symbols.KeyboardArrowDown, enabled = matches > 0) {
                                                    editor?.searcher?.takeIf { it.hasQuery() }?.gotoNext()
                                                },
                                                ToolbarItem(stringResource(R.string.config_search_close), Symbols.Close) { closeSearch() },
                                            ),
                                            Modifier.width(TOOL_SEGMENT * 3),
                                        )
                                    } else ToolGroup {
                                        ToolButton(Symbols.KeyboardArrowUp, stringResource(R.string.config_search_previous), matches > 0) {
                                            editor?.searcher?.takeIf { it.hasQuery() }?.gotoPrevious()
                                        }
                                        ToolButton(Symbols.KeyboardArrowDown, stringResource(R.string.config_search_next), matches > 0) {
                                            editor?.searcher?.takeIf { it.hasQuery() }?.gotoNext()
                                        }
                                        ToolButton(Symbols.Close, stringResource(R.string.config_search_close), true) { closeSearch() }
                                    }
                                }

                                // Замена; пустое «на что» — удаление найденного.
                                Row(line, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.weight(1f)) {
                                        SheetField(
                                            value = replacement,
                                            onValue = { replacement = it },
                                            placeholder = stringResource(R.string.config_replace_with),
                                            enabled = true,
                                            machine = true,
                                        )
                                    }

                                    TextPill(
                                        stringResource(if (replacement.isEmpty()) R.string.config_delete_one else R.string.config_replace_one),
                                        matches > 0,
                                        ::replaceOne,
                                    )
                                    TextPill(stringResource(R.string.config_replace_all), matches > 0, ::replaceAll)
                                }
                            }

                            if (query.isNotEmpty()) {
                                Text(
                                    text = if (matches > 0) stringResource(R.string.config_search_found, (current + 1).coerceAtLeast(1), matches)
                                    else stringResource(R.string.config_search_none),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }
                        }
    }

    Box(modifier.fillMaxSize().screenInsets()) {
        Column(
            Modifier.fillMaxSize()
                .onGloballyPositioned { codeTop = it.positionInWindow().y.roundToInt() }
                .aboveKeyboard(ime, navigation, ride = dockBar) { height ->
                    // Air: the code runs under its floating tools, which ride the keyboard over it.
                    if (keyboardTop != null) codeTop + height - keyboardTop else if (bare || compact || airBar) 0 else bar
                },
        ) {
            // On a TV the keyboard leaves the app a strip of the screen: while typing the code takes all of it.
            // With the header above it the code got no height, and Android took its focus away with the keyboard.
            if (!tvTyping) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = if (compact) 4.dp else if (bare) 8.dp else 16.dp),
                    // Air: no gap of the column's own; the unfolding search and note carry theirs, so it folds with
                    // them — two gaps at once in the swap, one dropped at its end, made a jump (the owner, 01.12).
                    verticalArrangement = Arrangement.spacedBy(if (airBar) 0.dp else if (compact) 8.dp else 12.dp),
                ) {
                    if (airBar) {
                        AirConfigHeader(
                            kind = stringResource(if (state.file != null) R.string.config_kind_file else R.string.config_kind_subscription),
                            name = state.name,
                            dirty = state.dirty,
                            busy = state.busy && saving,
                            // Nothing to save until there is an edit: it wrote and said «Сохранено» anyway (the owner, 01.12).
                            enabled = state.text != null && state.dirty,
                            onSave = {
                                // A press during a check waits for nothing: the pill keeps its look rather than blinking.
                                if (!state.busy) editor?.text?.toString()?.let {
                                    saving = true
                                    onSave(it)
                                }
                            },
                            onBack = onBack,
                            back = Modifier.focusRequester(corner),
                        )
                    }
                    // Search and the note unfold and fold in place, as Settings' tinted-button row (the owner, 01.12).
                    if (airBar) {
                        AnimatedVisibility(visible = searching, enter = AirUnfold, exit = AirFold) {
                            Box(Modifier.padding(top = 12.dp)) {
                                AirConfigSearch(
                                    query = query,
                                    onQuery = {
                                        query = it
                                        val searcher = editor?.searcher
                                        if (searcher != null) {
                                            if (it.isEmpty()) searcher.takeIf { s -> s.hasQuery() }?.stopSearch()
                                            else searcher.search(it, EditorSearcher.SearchOptions(true, false))
                                        }
                                    },
                                    matches = matches,
                                    current = current,
                                    onPrevious = { editor?.searcher?.takeIf { it.hasQuery() }?.gotoPrevious() },
                                    onNext = { editor?.searcher?.takeIf { it.hasQuery() }?.gotoNext() },
                                    onClose = ::closeSearch,
                                    replacement = replacement,
                                    onReplacement = { replacement = it },
                                    onReplaceOne = ::replaceOne,
                                    onReplaceAll = ::replaceAll,
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = !searching && (state.fromSubscription || state.file != null) && !hintClosed,
                            enter = AirUnfold,
                            exit = AirFold,
                        ) {
                            Box(Modifier.padding(top = 12.dp)) {
                                AirConfigBanner(
                                    stringResource(if (state.file != null) R.string.config_file_hint_short else R.string.config_subscription_hint_short),
                                    onClose = { hintClosed = true },
                                )
                            }
                        }
                    } else if (!airBar && !bare && !compact) {
                        Header(
                            kind = stringResource(if (state.file != null) R.string.config_kind_file else R.string.config_kind_subscription),
                            name = state.name,
                            onBack = onBack,
                            onFull = { view(true) },
                            back = Modifier.focusRequester(corner),
                        )

                        if (state.fromSubscription || state.file != null) {
                            Hint(stringResource(if (state.file != null) R.string.config_file_hint else R.string.config_subscription_hint))
                        }
                    }

                    if (airBar) {
                        // Above: the header, the note or the search.
                    } else if (searching && !dockBar) {
                        searchPanel()
                    } else if (!dockBar) {
                        val edits: @Composable () -> Unit = {
                            ToolGroup {
                                ToolButton(Symbols.Undo, stringResource(R.string.config_undo), canUndo) { editor?.undo() }
                                ToolButton(Symbols.Redo, stringResource(R.string.config_redo), canRedo) { editor?.redo() }
                            }
                            ToolGroup {
                                ToolButton(Symbols.TextDecrease, stringResource(R.string.config_text_smaller), textSize > MIN_TEXT) { resize(-1f) }
                                ToolButton(Symbols.TextIncrease, stringResource(R.string.config_text_larger), textSize < MAX_TEXT) { resize(1f) }
                            }
                        }
                        val tools: @Composable () -> Unit = {
                            ToolGroup {
                                // Проверка и выравнивание — одна кнопка: выравнивает только то, что ядро
                                // разобрало. В полном экране — только правка, как и без этой кнопки.
                                if (!bare) {
                                    ToolButton(Symbols.TaskAlt, stringResource(R.string.config_format), !state.busy && state.text != null && editor != null) { format() }
                                }
                                ToolButton(Symbols.List, stringResource(R.string.config_sections), editor != null) { showSections = true }
                                ToolButton(Symbols.Search, stringResource(R.string.config_search), editor != null) { searching = true }
                            }
                        }

                        if (compact) {
                            // «Сохранить» всегда на виду справа; остальное, если не влезло (узкий
                            // телефон боком, длинные подписи), листается вбок, а не обрезает её.
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BackButton(onBack, Modifier.focusRequester(corner))
                                    Text(
                                        text = state.name.asName(),
                                        modifier = Modifier.widthIn(max = 160.dp),
                                        style = MaterialTheme.typography.titleMedium.named(),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    edits()
                                    tools()
                                    TextPill(stringResource(R.string.config_save_as), !state.busy && state.text != null) { showSaveAs = true }
                                }
                                SaveButton(
                                    label = stringResource(R.string.save),
                                    main = true,
                                    state = state,
                                    onClick = { editor?.text?.toString()?.let(onSave) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (full) {
                                    ToolGroup {
                                        ToolButton(
                                            Symbols.ArrowBack, stringResource(R.string.config_fullscreen_exit), true,
                                            Modifier.focusRequester(corner),
                                        ) { view(false) }
                                    }
                                }
                                edits()
                                Spacer(Modifier.weight(1f))
                                tools()
                            }
                        }
                    }
                }
            }

            // Keep the code surface's bounds; the editor clips inside its outer shadow.
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = if (compact) 8.dp else 12.dp, bottom = if (compact) 8.dp else if (bare || airBar) 16.dp else 0.dp)
                    // The editor resizes with the IME; keep its shadow on the platform outline.
                    .then(
                        when {
                            // The glass style: a pane over the picture, as the cards of the other screens.
                            LocalGlassBackdrop.current != null -> Modifier.glass(LocalGlassBackdrop.current, GlassMaterial.Surface, MaterialTheme.shapes.large)
                                .clip(MaterialTheme.shapes.large)
                            // Air: a card of the other screens, in their fill (it stood in the page's gray).
                            airLook -> Modifier.airConfigCard(MaterialTheme.shapes.large)
                            else -> (airEdge()?.let { Modifier.border(it, MaterialTheme.shapes.large) }
                                ?: Modifier.resizingShadow(MaterialTheme.shapes.large))
                                .clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface)
                        },
                    )
                    .then(
                        if (keys) {
                            // The frame keeps to the code's own bounds: the place Compose gives for the focused editor
                            // moved with the text as it scrolled and took the frame off the screen.
                            Modifier.ringAnchor(corner = 24.dp) { Rect(Offset.Zero, it.toSize()) }
                                .focusRequester(code)
                                // Down from the code is «Сохранить», not «Сохранить как» beside it.
                                .focusProperties { if (!bare && !compact) down = save }
                                .clickable(interactionSource = null, indication = null) {
                                    editor?.let {
                                        typing = true
                                        it.requestFocus()
                                        it.ensureSelectionVisible()
                                    }
                                }
                        } else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val text = state.text
                val prepared = remember(state.uuid, state.file, text) { mutableStateOf<Content?>(null) }
                LaunchedEffect(prepared) {
                    if (text != null) {
                        // Sora splits the initial text into lines synchronously in setText unless it can adopt a Content.
                        prepared.value = withContext(Dispatchers.Default) { Content(text) }
                    }
                }
                val content = prepared.value

                if (state.loadError != null) {
                    Text(
                        state.loadError,
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                } else if (content == null || !ready) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                } else {
                    // Другой конфиг — другой редактор: текст он берёт только при создании, и `.yaml`,
                    // открытый поверх, показывал прежний текст под новым именем (F-167).
                    key(prepared) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize().padding(vertical = if (compact) 4.dp else 8.dp),
                            factory = { context ->
                                ConfigEditor(context).apply {
                                    typefaceText = Typeface.MONOSPACE
                                    typefaceLineNumber = Typeface.MONOSPACE
                                    setTextSize(textSize)
                                    tabWidth = 2
                                    // A remote moves the code by rows, not sideways: on a TV long lines wrap.
                                    isWordwrap = tv
                                    // On a TV what the person presses decides on the on-screen keyboard, not whether a
                                    // keyboard is connected: one left on in a drawer must not keep it from the remote.
                                    // sora's own check hid it whenever a keyboard was connected, the emulator's included.
                                    isDisableSoftKbdIfHardKbdAvailable = !tv
                                    holdCursor = tv
                                    // The remote's OK at the cursor asks for the keyboard. Gboard's «Готово» closes it on a TV,
                                    // so the remote's OK held puts the new line: under the cursor's line, with the keyboard
                                    // there (D-377). Enter of a real keyboard is a new line.
                                    if (tv) {
                                        var pressed = false
                                        var held = false
                                        val longPress = ViewConfiguration.getLongPressTimeout()

                                        setOnKeyListener { _, key, event ->
                                            val ok = key == KeyEvent.KEYCODE_DPAD_CENTER ||
                                                (key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
                                                event.flags and KeyEvent.FLAG_SOFT_KEYBOARD == 0 &&
                                                event.device?.keyboardType != InputDevice.KEYBOARD_TYPE_ALPHABETIC
                                            // A remote that sends no repeats while held is judged on release.
                                            val long = event.eventTime - event.downTime >= longPress

                                            if (ok) when (event.action) {
                                                KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                                                    pressed = true
                                                    held = false
                                                } else if (pressed && !held && long) {
                                                    held = true
                                                    newLineBelow()
                                                }
                                                KeyEvent.ACTION_UP -> {
                                                    if (pressed && !held) if (long) newLineBelow() else showSoftInput()
                                                    pressed = false
                                                }
                                            }
                                            ok
                                        }
                                        onImeAction = ::hideSoftInput
                                    }
                                    setPinLineNumber(true)
                                    setDividerWidth(0f)
                                    // Плашка с номером строки у ползунка — чёрный прямоугольник на пол-экрана, пугала.
                                    isDisplayLnPanel = false
                                    replaceComponent(EditorTextActionWindow::class.java, EditorMenu(this))
                                    setText(content, true, null)
                                    setEditorLanguage(YamlLanguage())

                                    // Клавиатура выезжает кадрами, и на каждый кадр sora заново плавно
                                    // прокручивала к курсору — код ехал лесенкой. Теперь код сдвигается
                                    // ровно на столько, на сколько курсор закрыло, кадр в кадр, и под
                                    // курсором остаётся [ConfigEditor.room], как при наборе.
                                    props.adjustToSelectionOnResize = false
                                    addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                                        val was = oldBottom - oldTop
                                        val now = bottom - top
                                        if (now in 1 until was) {
                                            // A row, not a line: with wrapping one line takes several.
                                            val row = getRowBottom(layout.getRowIndexForPosition(cursor.right))
                                            if (row <= offsetY + was) {
                                                val hidden = row + room - (offsetY + now)
                                                if (hidden > 0) eventHandler.scrollBy(0f, hidden.toFloat())
                                            }
                                        }
                                    }

                                    val view = this
                                    val settle = Runnable { onSettle(view.text.toString()) }
                                    subscribeAlways(ContentChangeEvent::class.java) { event ->
                                        // При отмене sora сообщает о правке до сдвига истории
                                        // (`UndoManager.java:140–141`) — спрашиваем после (F-149).
                                        post {
                                            canUndo = canUndo()
                                            canRedo = canRedo()
                                        }
                                        if (event.action != ContentChangeEvent.ACTION_SET_NEW_TEXT) {
                                            onDirty()
                                            removeCallbacks(settle)
                                            postDelayed(settle, SETTLE_MS)
                                        }
                                    }
                                    // Приходит и на закрытие поиска — тогда счётчики у sora уже не спросить.
                                    subscribeAlways(PublishSearchResultEvent::class.java) {
                                        if (nextAfterSearch && searcher.hasQuery()) searcher.gotoNext()
                                        nextAfterSearch = false
                                        matches = if (searcher.hasQuery()) searcher.matchedPositionCount else 0
                                        current = if (searcher.hasQuery()) searcher.currentMatchedPositionIndex else -1
                                    }
                                    // sora зажигает полосы прокрутки после броска и отпущенного ползунка, но
                                    // не когда ведёшь пальцем: погасшие полосы так и не появлялись.
                                    var scrolled = 0L
                                    subscribeAlways(ScrollEvent::class.java) {
                                        val now = SystemClock.uptimeMillis()
                                        if (now - scrolled > 250) {
                                            scrolled = now
                                            eventHandler.notifyScrolled()
                                        }
                                    }

                                    // Фокус ушёл из кода сам (стрелкой за край) — правка кончилась.
                                    setOnFocusChangeListener { _, has ->
                                        if (has) return@setOnFocusChangeListener
                                        typing = false
                                        // A keyboard left without the code hung over the whole app on a TV (F-361).
                                        if (tv) hideSoftInput()
                                    }

                                    editor = this
                                }
                            },
                            update = {
                                if (it.colorScheme !== colors) {
                                    it.colorScheme = colors
                                    it.styleScrollbars()
                                }
                                // Air: the floating tools lie over the code's foot; the cursor keeps above them.
                                (it as? ConfigEditor)?.extraRoom = if (airBar) (bar - with(density) { 16.dp.roundToPx() }).coerceAtLeast(0) else 0
                            },
                            onRelease = {
                                if (editor === it) editor = null
                                it.release()
                            },
                        )
                    }
                }

                // Итог — плашкой поверх кода, а не строкой над ним: строка появлялась и пропадала,
                // и редактор дёргался при каждой проверке.
                ResultPill(
                    result = state.result,
                    onLine = { editor?.jumpTo(it - 1) },
                    onDismiss = { onResult(null) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                        // Air: above the floating tools that lie over the code's foot.
                        .padding(bottom = if (airBar) with(density) { (bar - 16.dp.roundToPx()).coerceAtLeast(0).toDp() } else 0.dp),
                )
            }

        }

        // Кнопки — у нижнего края, клавиатура их просто накрывает: прятать их и показывать
        // снова значило дёргать рамку кода, когда клавиатура уезжала. On a TV they go while the keyboard is up: it lies
        // over them, and the code ends above it (F-361, D-377).
        if (dockBar) {
            Box(Modifier.align(Alignment.BottomCenter).rideKeyboard(ime, navigation).onSizeChanged { bar = it.height }) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (searching) {
                        searchPanel()
                    } else {
                        GlassToolbar(
                            listOf(
                                ToolbarItem(stringResource(R.string.config_undo), Symbols.Undo, enabled = canUndo) { editor?.undo() },
                                ToolbarItem(stringResource(R.string.config_redo), Symbols.Redo, enabled = canRedo) { editor?.redo() },
                                ToolbarItem(stringResource(R.string.config_text_smaller), Symbols.TextDecrease, enabled = textSize > MIN_TEXT) { resize(-1f) },
                                ToolbarItem(stringResource(R.string.config_text_larger), Symbols.TextIncrease, enabled = textSize < MAX_TEXT) { resize(1f) },
                                ToolbarItem(stringResource(R.string.config_format), Symbols.TaskAlt, enabled = !state.busy && state.text != null && editor != null) { format() },
                                ToolbarItem(stringResource(R.string.config_sections), Symbols.List, enabled = editor != null) { showSections = true },
                                ToolbarItem(stringResource(R.string.config_search), Symbols.Search, enabled = editor != null) { searching = true },
                            ),
                            Modifier.fillMaxWidth(),
                        )
                    }
                    val ready = !state.busy && state.text != null
                    GlassToolbar(
                        listOf(
                            ToolbarItem(stringResource(R.string.config_save_as), label = stringResource(R.string.config_save_as), enabled = ready) {
                                if (editor?.text != null) showSaveAs = true
                            },
                            ToolbarItem(stringResource(R.string.save), label = stringResource(R.string.save), enabled = ready, fill = true, busy = state.busy) {
                                editor?.text?.toString()?.let(onSave)
                            },
                        ),
                        Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                }
            }
        } else if (airBar) {
            Box(Modifier.align(Alignment.BottomCenter).rideKeyboard(ime, navigation).onSizeChanged { bar = it.height }.padding(16.dp)) {
                AirConfigToolbar(
                    ready = editor != null,
                    canCheck = !state.busy && state.text != null && editor != null,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    searching = searching,
                    onSections = { showSections = true },
                    onSearch = { if (searching) closeSearch() else searching = true },
                    onCheck = ::format,
                    onUndo = { editor?.undo() },
                    onRedo = { editor?.redo() },
                    onMore = { if (editor?.text != null) showSaveAs = true },
                )
            }
        } else if (!bare && !compact && !keyboardShown) {
            Box(Modifier.align(Alignment.BottomCenter).onSizeChanged { bar = it.height }) {
                ActionBar(state, onSaveAs = { showSaveAs = true }, onSave, save) { editor?.text?.toString() }
            }
        }
    }

    if (showSections && airLook) {
        AirSectionsSheet(
            text = remember { editor?.text?.toString().orEmpty() },
            onPick = { editor?.jumpTo(it) },
            onClosed = { showSections = false },
        )
    } else if (showSections) {
        SectionsSheet(
            text = remember { editor?.text?.toString().orEmpty() },
            onPick = { editor?.jumpTo(it) },
            onClosed = { showSections = false },
        )
    }

    if (showSaveAs && airLook) {
        AirMoreSheet(
            file = state.file != null,
            textSize = textSize.toInt(),
            canSmaller = textSize > MIN_TEXT,
            canLarger = textSize < MAX_TEXT,
            onSmaller = { resize(-1f) },
            onLarger = { resize(1f) },
            onPick = { option ->
                val text = editor?.text?.toString() ?: return@AirMoreSheet
                when (option) {
                    SaveAs.Profile -> onSaveCopy(text)
                    SaveAs.File -> onExport(text, false)
                    SaveAs.Bare -> onExport(text, true)
                }
            },
            onClosed = { showSaveAs = false },
        )
    } else if (showSaveAs) {
        SaveAsSheet(
            file = state.file != null,
            onPick = { option ->
                val text = editor?.text?.toString() ?: return@SaveAsSheet

                when (option) {
                    SaveAs.Profile -> onSaveCopy(text)
                    SaveAs.File -> onExport(text, false)
                    SaveAs.Bare -> onExport(text, true)
                }
            },
            onClosed = { showSaveAs = false },
        )
    }

    if (state.draft != null && state.text != null && editor != null) {
        DuckerConfirmSheet(
            title = stringResource(R.string.config_draft),
            description = stringResource(R.string.config_draft_hint),
            isDestructive = true,
            confirmLabel = stringResource(R.string.config_draft_drop),
            cancelLabel = stringResource(R.string.config_draft_restore),
            onConfirm = { onDraft(false) },
            // Закрыли окно жестом — тоже вернуть: правка в редакторе отменяется, удалённая — нет.
            onCancel = {
                editor?.let { replaceAll(it, state.draft) }
                onDraft(true)
            },
        )
    }

    if (state.askLeave) {
        DuckerConfirmSheet(
            title = stringResource(R.string.config_unsaved),
            description = stringResource(R.string.config_unsaved_hint),
            isDestructive = true,
            cancelLabel = stringResource(R.string.config_stay),
            confirmLabel = stringResource(R.string.config_leave),
            onConfirm = {
                onAskLeave(false)
                onClose()
            },
            onCancel = { onAskLeave(false) },
        )
    }
}

/**
 * Низ — над клавиатурой или над кнопками [bar], что выше, кадр в кадр: отступы читаются при
 * раскладке, и экран не пересобирается на каждый кадр выезда клавиатуры. [bar] gets the height there is: on a TV it
 * also keeps the room the keyboard lies over.
 */
private fun Modifier.aboveKeyboard(ime: WindowInsets, navigation: WindowInsets, ride: Boolean = false, bar: (height: Int) -> Int) =
    layout { measurable, constraints ->
        val keyboard = (ime.getBottom(this) - navigation.getBottom(this)).coerceAtLeast(0)
        // [ride]: the bars ride above the keyboard ([rideKeyboard]), so the code ends above both.
        val bottom = (if (ride) keyboard + bar(constraints.maxHeight) else maxOf(keyboard, bar(constraints.maxHeight))).coerceAtMost(constraints.maxHeight)
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight - bottom))

        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
    }

/** Lifted above the keyboard, read at layout: the screen is not recomposed for every frame of its slide. */
private fun Modifier.rideKeyboard(ime: WindowInsets, navigation: WindowInsets) =
    layout { measurable, constraints ->
        val keyboard = (ime.getBottom(this) - navigation.getBottom(this)).coerceAtLeast(0)
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, -keyboard) }
    }

/** A segment of the search's small glass bar. */
private val TOOL_SEGMENT = 44.dp

/** К строке [line] (с нуля): курсор — в её начало, сама — в верхнюю треть, чтобы было видно, что над ней. */
private fun CodeEditor.jumpTo(line: Int) {
    val target = line.coerceIn(0, (lineCount - 1).coerceAtLeast(0))

    setSelection(target, 0, false)
    scrollTo(0, getRowTop(layout.getRowIndexForPosition(text.getCharIndex(target, 0))) - height / 3, animate = true)
}

private fun CodeEditor.scrollTo(x: Int, y: Int, animate: Boolean) {
    val toX = x.coerceIn(0, scrollMaxX.coerceAtLeast(0))
    val toY = y.coerceIn(0, scrollMaxY.coerceAtLeast(0))

    scroller.forceFinished(true)
    scroller.startScroll(offsetX, offsetY, toX - offsetX, toY - offsetY, if (animate) props.scrollAnimationDurationMs else 0)
    invalidate()
}

/** Шапка: мелко — что это, крупно — чьё; справа — «во весь экран». */
@Composable
private fun Header(kind: String, name: String, onBack: () -> Unit, onFull: () -> Unit, back: Modifier) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BackButton(onBack, back)

        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = kind,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = name.asName(),
                style = MaterialTheme.typography.titleLarge.named(),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        PaneHeaderButton(Symbols.Fullscreen, stringResource(R.string.config_fullscreen), onFull)
    }
}

/**
 * The floating save bar has one soft shadow. Secondary actions stay gray and the main one
 * black: on the old white screen background the gray pills blended into the page.
 */
@Composable
private fun ActionBar(
    state: ConfigState,
    onSaveAs: () -> Unit,
    onSave: (String) -> Unit,
    save: FocusRequester,
    text: () -> String?,
) {
    val labels = listOf(
        stringResource(R.string.config_save_as),
        stringResource(R.string.save),
    )
    // Ширины самих подписей, без полей.
    val words = labelWeights(labels, MaterialTheme.typography.labelLarge, 0.dp)
    val actions = listOf({ _: String -> onSaveAs() }, onSave)

    val backdrop = LocalGlassBackdrop.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp)
            .then(if (backdrop != null) Modifier.glass(backdrop, GlassMaterial.Surface, CircleShape) else Modifier.airShadow(CircleShape)),
        shape = CircleShape,
        color = if (backdrop != null) Color.Transparent else MaterialTheme.colorScheme.surface,
    ) {
        BoxWithConstraints(Modifier.padding(6.dp)) {
            // Свободное место — кнопкам поровну, а не по длине подписи: иначе у «Сохранить как»
            // поля от края до слова были шире, чем у «Сохранить». Не хватает места — поля по
            // 14dp, и подписи ужимаются одинаково, как у `labelWeights`.
            val fields = with(LocalDensity.current) {
                val least = 28.dp.toPx()
                ((constraints.maxWidth - 6.dp.toPx() * (labels.size - 1) - words.sum()) / labels.size).coerceAtLeast(least)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                labels.forEachIndexed { i, label ->
                    SaveButton(
                        label = label,
                        main = i == labels.lastIndex,
                        state = state,
                        onClick = { text()?.let(actions[i]) },
                        modifier = Modifier.weight(words[i] + fields).heightIn(min = 48.dp)
                            .then(if (i == labels.lastIndex) Modifier.focusRequester(save) else Modifier),
                    )
                }
            }
        }
    }
}

/** Кнопка записи: главная — чёрная, пока идёт работа — с кружком вместо надписи. */
@Composable
private fun SaveButton(label: String, main: Boolean, state: ConfigState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val enabled = !state.busy && state.text != null
    // The pane glass: «Сохранить как» a control of glass, «Сохранить» keeping its fill; both swell, no ripple.
    val press = rememberGlassPress()
    val glass = press != null && !main

    Box(
        modifier = modifier
            .glassPress(press?.takeIf { enabled }, own = true)
            // Подложка — до обрезки, в слое панели: внутри слоя обрезки она иногда не
            // рисовалась, пока кнопку не нажмёшь, — белая «Сохранить» на белом пропадала.
            .then(
                if (glass) Modifier.glass(LocalGlassBackdrop.current, GlassMaterial.Control, CircleShape, press = press)
                else Modifier.background(if (main) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            )
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = null, indication = paneIndication(), role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        val content = if (main) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        val spinning = state.busy && main

        // Надпись на время работы не убирается, а прячется под кружок: «Сохранить»
        // иногда пропадала и появлялась, только когда на неё нажмёшь.
        CompositionLocalProvider(LocalContentColor provides content) {
            Box(Modifier.alpha(if (spinning) 0f else 1f)) {
                FitLabel(label, MaterialTheme.typography.labelLarge)
            }
        }

        if (spinning) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
        }
    }
}

/** Строки поиска: друг под другом, а в низком окне — рядом, в одну строку. */
@Composable
private fun SearchLines(side: Boolean, content: @Composable (Modifier) -> Unit) {
    if (side) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            content(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content(Modifier) }
    }
}

/** A pane of the screen: glass over the picture in the glass style, Air's raised surface otherwise. */
@Composable
private fun Modifier.configPane(shape: Shape, press: GlassPress? = null): Modifier {
    val backdrop = LocalGlassBackdrop.current
    // [press]: a pane that is no button swells under any touch, as Home's cards do.
    return if (backdrop != null) glassPress(press, own = false).glass(backdrop, GlassMaterial.Surface, shape, press = press).clip(shape)
    else if (LocalAirPalette.current != null) airConfigCard(shape)
    else airShadow(shape).clip(shape).background(MaterialTheme.colorScheme.surface)
}

/** Hint text and icon on a softly raised surface. */
@Composable
private fun Hint(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .configPane(MaterialTheme.shapes.large, rememberGlassPress())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Symbols.Info, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Группа круглых кнопок в одном овале — как пилюли на остальных экранах. */
@Composable
private fun ToolGroup(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.configPane(CircleShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // The pane glass: the button swells under a finger, as the ones on the cards, without a ripple.
    val press = rememberGlassPress()
    Box(
        // 40, а не 44: в полном экране в строку встают шесть кнопок и на узком телефоне.
        modifier = modifier.size(40.dp)
            .glassPress(press?.takeIf { enabled }, own = true)
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = null, indication = paneIndication(), role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f),
        )
    }
}

/** Пилюля-кнопка со словом — для замены в поиске. */
@Composable
private fun TextPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    // The pane glass: a control of glass that swells, as [Pill].
    val press = rememberGlassPress()
    Box(
        modifier = Modifier.heightIn(min = 44.dp)
            .glassPress(press?.takeIf { enabled }, own = true)
            .then(
                if (press != null) Modifier.glass(LocalGlassBackdrop.current, GlassMaterial.Control, CircleShape, press = press)
                else if (LocalAirPalette.current != null) Modifier.airConfigCard(CircleShape)
                else Modifier.airShadow(CircleShape).background(MaterialTheme.colorScheme.surface, CircleShape),
            )
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = null, indication = paneIndication(), role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

private val ConfigResult.ok: Boolean
    get() = this !is ConfigResult.Invalid && this !is ConfigResult.ReadOnly && this != ConfigResult.SaveFailed &&
        this != ConfigResult.NoSpace

/**
 * Итог проверки или записи — плашкой поверх кода снизу. Удачный сам гаснет через несколько
 * секунд; ошибка висит, пока её не закроют или не поправят, а со строкой — нажимается.
 */
@Composable
private fun ResultPill(result: ConfigResult?, onLine: (Int) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    // Уходящая плашка дорисовывается с прежним текстом.
    val last = remember { arrayOfNulls<ConfigResult>(1) }
    if (result != null) last[0] = result

    // Every result goes after [RESULT_MS], an error too (the owner, 01.12): a good one is cleared, an error only hides,
    // so its line keeps the wavy mark in the code until it is fixed.
    var hidden by remember(result) { mutableStateOf(false) }
    LaunchedEffect(result) {
        if (result != null) {
            delay(RESULT_MS)
            if (result.ok) onDismiss() else hidden = true
        }
    }

    AnimatedVisibility(
        visible = result != null && !hidden,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        last[0]?.let { ResultContent(it, onLine, onDismiss) }
    }
}

@Composable
private fun ResultContent(result: ConfigResult, onLine: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ok = result.ok
    val text = when (result) {
        ConfigResult.Valid -> stringResource(R.string.config_valid)
        ConfigResult.Saved -> stringResource(R.string.config_saved)
        ConfigResult.SaveFailed -> stringResource(R.string.config_save_failed)
        ConfigResult.NoSpace -> stringResource(com.github.kr328.clash.service.R.string.no_space)
        is ConfigResult.Copied -> stringResource(R.string.config_copied, result.name)
        is ConfigResult.Added -> stringResource(R.string.config_added, result.name)
        ConfigResult.ReadOnly -> stringResource(R.string.config_file_readonly)
        ConfigResult.Formatted -> stringResource(R.string.config_formatted)
        ConfigResult.FormatFailed -> stringResource(R.string.config_format_failed)
        is ConfigResult.Exported -> stringResource(R.string.config_exported, result.name)
        is ConfigResult.Replaced -> pluralStringResource(
            if (result.deleted) R.plurals.config_deleted else R.plurals.config_replaced, result.count, result.count,
        )
        is ConfigResult.Invalid ->
            (if (result.line != null) stringResource(R.string.config_error_line, result.line) + " " else "") + result.message
    }
    val line = (result as? ConfigResult.Invalid)?.line
    val color = if (ok) scheme.onSurface else scheme.error
    // Air: the check in the palette's running green, as «Активна» (the owner, 01.12).
    val mark = if (ok && LocalAirPalette.current != null) AirPositive else color

    val backdrop = LocalGlassBackdrop.current
    Surface(
        // The glass style: a pane tinted by its colour, as the error card on Subscriptions.
        modifier = if (backdrop != null) Modifier.glass(backdrop, GlassMaterial.Surface, MaterialTheme.shapes.large, color = if (ok) scheme.surface else scheme.errorContainer)
        else if (LocalAirPalette.current != null) Modifier.duckerSoftShadow(MaterialTheme.shapes.large, AirShadow.Floating)
        else Modifier.airShadow(MaterialTheme.shapes.large, if (ok) scheme.surface else scheme.errorContainer),
        shape = MaterialTheme.shapes.large,
        color = when {
            backdrop != null -> Color.Transparent
            // Air: the cards' fill, as every Air notice; the error keeps its container.
            ok && LocalAirPalette.current != null -> scheme.surfaceContainer
            ok -> scheme.surface
            else -> scheme.errorContainer
        },
        border = if (ok) null else BorderStroke(1.dp, scheme.error.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .then(if (line != null) Modifier.clickable(role = Role.Button) { onLine(line) } else Modifier)
                .padding(start = 16.dp, end = if (ok) 16.dp else 4.dp, top = 6.dp, bottom = 6.dp)
                .heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (ok) Symbols.CheckCircle else Symbols.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = mark,
            )
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = color,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!ok) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.config_result_close), onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Symbols.Close, contentDescription = stringResource(R.string.config_result_close), modifier = Modifier.size(18.dp), tint = color)
                }
            }
        }
    }
}

/** Разделы конфига — ключи верхнего уровня; нажал — переход к строке. */
@Composable
private fun SectionsSheet(text: String, onPick: (Int) -> Unit, onClosed: () -> Unit) {
    val sections = remember(text) { sections(text) }
    var open by remember { mutableStateOf(true) }
    var picked by remember { mutableStateOf<Int?>(null) }

    DuckerSheet(
        open = open,
        title = stringResource(R.string.config_sections),
        busy = false,
        onDismiss = { open = false },
        // Переход — когда панель уехала: под ней прокрутку не видно.
        onClosed = {
            picked?.let(onPick)
            onClosed()
        },
    ) {
        if (sections.isEmpty()) {
            Text(
                text = stringResource(R.string.config_sections_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sections.forEach { (key, line) ->
                val known = SECTION_NAMES[key]

                Row(
                    modifier = Modifier.fillMaxWidth()
                        .sheetButton(RoundedCornerShape(20.dp)) {
                            picked = line
                            open = false
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        if (key.isEmpty()) {
                            Text(stringResource(R.string.config_section_settings), style = MaterialTheme.typography.bodyLarge)
                        } else {
                            Text(key, style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace)
                        }
                        if (known != null) {
                            Text(
                                text = stringResource(known),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.config_section_line, line + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Что значат частые разделы — для тех, кто видит конфиг впервые. */
internal val SECTION_NAMES = mapOf(
    "x-anchors" to R.string.config_section_anchors,
    "proxies" to R.string.config_section_proxies,
    "proxy-groups" to R.string.config_section_groups,
    "proxy-providers" to R.string.config_section_providers,
    "rules" to R.string.config_section_rules,
    "rule-providers" to R.string.config_section_rule_sets,
    "dns" to R.string.config_section_dns,
)

internal enum class SaveAs { Profile, File, Bare }

/**
 * «Сохранить как» (D-124): отдельной подпиской в ducker, файлом на телефон или файлом без
 * серверов — поделиться, не показав свои адреса и пароли.
 */
@Composable
private fun SaveAsSheet(file: Boolean, onPick: (SaveAs) -> Unit, onClosed: () -> Unit) {
    var open by remember { mutableStateOf(true) }
    var picked by remember { mutableStateOf<SaveAs?>(null) }

    DuckerSheet(
        open = open,
        title = stringResource(R.string.config_save_as),
        busy = false,
        onDismiss = { open = false },
        // Системное окно выбора файла — когда панель уехала, а не поверх неё.
        onClosed = {
            picked?.let(onPick)
            onClosed()
        },
    ) {
        fun pick(option: SaveAs) {
            picked = option
            open = false
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SaveOption(
                Symbols.AddCircleOutline,
                stringResource(if (file) R.string.config_add_profile else R.string.config_save_profile),
                stringResource(R.string.config_save_profile_hint),
            ) { pick(SaveAs.Profile) }
            SaveOption(
                Symbols.FileDownload,
                stringResource(R.string.config_save_file),
                stringResource(R.string.config_save_file_hint),
            ) { pick(SaveAs.File) }
            SaveOption(
                Symbols.VisibilityOff,
                stringResource(R.string.config_save_bare),
                stringResource(R.string.config_save_bare_hint),
            ) { pick(SaveAs.Bare) }
        }
    }
}

@Composable
private fun SaveOption(icon: ImageVector, title: String, hint: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .sheetButton(RoundedCornerShape(20.dp), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private const val MIN_TEXT = 9f
private const val MAX_TEXT = 22f

/** A fifth under the 4 s it was (the owner, 01.12). */
private const val RESULT_MS = 3200L

/** How long typing rests before the text is compared with the saved one. */
private const val SETTLE_MS = 300L

/** Цвета редактора — из темы приложения; подсветка — спокойная, читаемая в обеих темах. */
@Composable
private fun editorColors(): EditorColorScheme {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    // The glass style: the code over the pane's glass, which an opaque ground would cover.
    // Air: the code card's fill and the concept's colours (D-637).
    val air = LocalAirPalette.current != null && !LocalTv.current
    val ground = when {
        LocalGlassBackdrop.current != null -> Color.Transparent
        air -> scheme.surfaceContainer
        else -> scheme.surface
    }

    return remember(scheme, dark, ground, air) {
        EditorColorScheme().apply {
            fun set(id: Int, color: Color) = setColor(id, color.toArgb())

            set(EditorColorScheme.WHOLE_BACKGROUND, ground)
            set(EditorColorScheme.LINE_NUMBER_BACKGROUND, ground)
            set(EditorColorScheme.LINE_NUMBER, scheme.onSurfaceVariant.copy(alpha = 0.6f))
            set(EditorColorScheme.LINE_NUMBER_CURRENT, scheme.onSurface)
            set(EditorColorScheme.LINE_DIVIDER, ground)
            set(EditorColorScheme.CURRENT_LINE, scheme.onSurface.copy(alpha = 0.05f))
            set(EditorColorScheme.TEXT_NORMAL, scheme.onSurface)
            set(EditorColorScheme.SELECTED_TEXT_BACKGROUND, scheme.primary.copy(alpha = 0.25f))
            set(EditorColorScheme.SELECTION_INSERT, scheme.onSurface)
            set(EditorColorScheme.SELECTION_HANDLE, scheme.onSurface)
            set(EditorColorScheme.MATCHED_TEXT_BACKGROUND, if (air) AirCodeColors.match(dark) else Color(if (dark) 0x66FDD663 else 0x66F9AB00))
            set(EditorColorScheme.KEYWORD, if (air) AirCodeColors.key(dark) else Color(if (dark) 0xFF8AB4F8 else 0xFF1A5FB4))
            set(EditorColorScheme.LITERAL, if (air) AirCodeColors.text(dark) else Color(if (dark) 0xFF81C995 else 0xFF26844B))
            set(EditorColorScheme.ANNOTATION, if (air) AirCodeColors.number(dark) else Color(if (dark) 0xFFD7AEFB else 0xFF8E24AA))
            set(EditorColorScheme.COMMENT, if (air) AirCodeColors.comment(dark) else scheme.onSurfaceVariant.copy(alpha = 0.8f))
            set(EditorColorScheme.OPERATOR, scheme.onSurfaceVariant)
            set(EditorColorScheme.FUNCTION_NAME, if (air) AirCodeColors.anchor(dark) else Color(if (dark) 0xFFFDBA74 else 0xFFC2410C))
            set(EditorColorScheme.SCROLL_BAR_THUMB, scheme.onSurfaceVariant.copy(alpha = 0.4f))
            set(EditorColorScheme.SCROLL_BAR_THUMB_PRESSED, scheme.onSurface.copy(alpha = 0.7f))
            set(EditorColorScheme.SCROLL_BAR_TRACK, scheme.onSurface.copy(alpha = 0.06f))
            set(EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND, scheme.surface)
            set(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR, scheme.onSurface)
            set(EditorColorScheme.PROBLEM_ERROR, scheme.error)
        }
    }
}
