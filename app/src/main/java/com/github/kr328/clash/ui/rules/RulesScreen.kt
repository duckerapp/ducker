package com.github.kr328.clash.ui.rules

import com.github.kr328.clash.ui.components.chosenFill
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.machine
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.tvEdge
import com.github.kr328.clash.ui.components.TvLazyColumn
import com.github.kr328.clash.ui.components.Symbols
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import java.util.Locale
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.core.model.ProfileNetwork
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.service.model.UserRule
import com.github.kr328.clash.service.util.PackageFilter
import com.github.kr328.clash.ui.apps.AppIcon
import com.github.kr328.clash.ui.apps.AppRow
import com.github.kr328.clash.ui.apps.loadApps
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.LocalFloatingSheet
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.components.EmptyState
import com.github.kr328.clash.ui.components.IconBadge
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.LocalTv
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.PaneIconButton
import com.github.kr328.clash.ui.components.overscrollFor
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.DuckerCard as Card
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.key
import com.github.kr328.clash.ui.components.Pill
import com.github.kr328.clash.ui.components.PillSegments
import com.github.kr328.clash.ui.components.labelWeights
import com.github.kr328.clash.ui.theme.AirSizeSpring
import com.github.kr328.clash.ui.theme.LocalAirPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Свои правила подписки (D-123): сайт, приложение или адрес — мимо VPN, через него или
 * в блок. Встают перед правилами провайдера и переживают обновление подписки. Новое
 * правило — панелью снизу.
 */
@Composable
fun RulesScreen(
    name: String,
    rules: List<UserRule>,
    bypass: Bypass?,
    onAdd: (List<UserRule>) -> Unit,
    onRemove: (UserRule) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by remember { mutableStateOf(false) }
    // Панель живёт в композиции, пока уезжает вниз, как и остальные (D-99).
    var addShown by remember { mutableStateOf(false) }

    if (addShown) {
        AddRuleSheet(
            open = adding,
            rules = rules,
            bypass = bypass,
            onAdd = {
                onAdd(it)
                adding = false
            },
            onDismiss = { adding = false },
            onClosed = { addShown = false },
        )
    }

    val list = rememberLazyListState()
    val startAdd = {
        adding = true
        addShown = true
    }
    if (LocalAirPalette.current != null) {
        AirRulesScreen(name, rules, list, onBack, startAdd, modifier) { rule ->
            RuleRow(rule, bypass, onRemove = { onRemove(rule) })
        }
        return
    }

    TvLazyColumn(
        state = list,
        overscrollEffect = overscrollFor(list),
        modifier = modifier.fillMaxSize().screenInsets().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp + tvEdge(), bottom = 16.dp + tvEdge() + navigationRoom()),
    ) {
        item { ScreenHeader(stringResource(R.string.rules_title), onBack = onBack) }

        item {
            Text(
                text = stringResource(R.string.rules_hint, name.isolated()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (rules.isEmpty()) {
            item {
                EmptyState(
                    icon = Symbols.Tune,
                    title = stringResource(R.string.rules_empty_title),
                    message = stringResource(R.string.rules_empty),
                )
            }
        } else {
            // The rows on one backing with inset lines, as «Подписки» and the settings index (D-326).
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        rules.forEachIndexed { index, rule ->
                            key(rule) {
                                if (index > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 72.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }

                                RuleRow(rule, bypass, onRemove = { onRemove(rule) })
                            }
                        }
                    }
                }
            }
        }

        item {
            SheetButton(
                text = stringResource(R.string.rules_add),
                busyText = "",
                busy = false,
                enabled = true,
                icon = Symbols.Add,
                onClick = startAdd,
            )
        }
    }
}

/**
 * Название приложения — не в главном потоке (аудит 9в.9): `loadLabel` читает ресурсы чужого APK,
 * и с десятком таких правил экран открывался с рывком. Найденное запоминается, чтобы строка,
 * вернувшаяся в список, не мигала именем пакета.
 */
@Composable
private fun appLabel(packageName: String): String {
    val context = LocalContext.current
    val label by produceState(appLabels[packageName] ?: packageName, packageName) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager

            runCatching { pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString() }.getOrDefault(packageName)
        }
        appLabels[packageName] = value
    }

    return label
}

private val appLabels = HashMap<String, String>()

/** Категории `geosite.dat` читаются один раз на процесс: это 4 МБ из ресурсов (аудит 9б.8). */
private var siteCategories: Set<String>? = null

@Composable
private fun RuleRow(rule: UserRule, bypass: Bypass?, onRemove: () -> Unit) {
    val context = LocalContext.current
    // Приложение ушло мимо туннеля уже после того, как правило добавили (провайдер или
    // «Приложения»): до правил ядра оно не доходит — говорим об этом прямо в строке.
    val outside = if (rule.type == UserRule.Type.App) bypass?.reason(rule.value) else null

    // Название, а не код: «ru.rostel», «category-ru» и «RU» человеку ничего не скажут.
    val label = if (rule.type == UserRule.Type.App) appLabel(rule.value) else remember(rule) {
        when (rule.type) {
            UserRule.Type.Geosite -> categoryLabel(context, rule.value)
            UserRule.Type.Geoip -> Locale("", rule.value).displayCountry.ifEmpty { rule.value }
            else -> rule.value
        }
    }
    val outsideLabel = when (outside) {
        null -> null
        Bypass.Reason.Access -> stringResource(R.string.rule_app_access)
        else -> stringResource(R.string.rule_app_provider)
    }
    if (LocalAirPalette.current != null) {
        AirRuleRow(rule, label, stringResource(typeLabel(rule.type)), outsideLabel, onRemove)
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (rule.type == UserRule.Type.App) {
            AppIcon(rule.value, 44.dp, Modifier.clip(MaterialTheme.shapes.medium))
        } else {
            IconBadge(typeIcon(rule.type))
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                // An app's name is the person's language; a site or an address is machine text.
                style = MaterialTheme.typography.bodyLarge.let { if (rule.type == UserRule.Type.App) it else it.machine() },
                // Under an enlarged font a narrow phone left room for «example…» only; a second line shows it whole.
                maxLines = if (LocalDensity.current.fontScale > 1f) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            // An app the provider or «Приложения» keeps past the tunnel: the reason takes the target's place, as the
            // target does not apply (the owner, D-474). The lock follows the text.
            if (outsideLabel != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        outsideLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        Symbols.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(typeLabel(rule.type)) + stringResource(R.string.separator) + stringResource(targetLabel(rule.target)),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (rule.target == UserRule.Target.Block) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        PaneIconButton(onClick = onRemove) {
            Icon(
                Symbols.Close,
                contentDescription = stringResource(R.string.rule_remove),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** The kind's icon: in the list's rows and on the new rule's tiles alike. */
internal fun typeIcon(type: UserRule.Type) = when (type) {
    UserRule.Type.Site -> Symbols.Language
    UserRule.Type.App -> Symbols.Apps
    UserRule.Type.Ip -> Symbols.Lan
    UserRule.Type.Keyword -> Symbols.TextFields
    UserRule.Type.Geosite -> Symbols.Category
    UserRule.Type.Geoip -> Symbols.Flag
}

/**
 * Кто при подписке идёт мимо туннеля — своё правило на такое приложение не сработает (D-135).
 * Считает тот же [PackageFilter], что и туннель: по конфигу провайдера с тем, что человек в нём изменил ([reversed],
 * [ruled]), и с выбором в «Приложениях» ([mode], [chosen]). [locked] — `ducker-override-user: on`: строки конфига не
 * меняются ни отметкой, ни правилом (D-472, D-473).
 */
data class Bypass(
    val network: ProfileNetwork,
    val mode: AccessControlMode,
    val chosen: Set<String>,
    val locked: Boolean,
    val reversed: Set<String>,
    /** The apps this subscription's rules name: a config's app among them goes into the tunnel. */
    val ruled: Set<String>,
) {
    /** [Reversible]: past the tunnel by the provider, and a rule on it takes it in (D-473). */
    enum class Reason { Provider, Reversible, Access }

    private val changes = if (locked) PackageFilter.Changes() else PackageFilter.Changes(reversed, ruled)
    private val provider = PackageFilter.decide(AccessControlMode.AcceptAll, emptySet(), network, changes)
    private val all = PackageFilter.decide(mode, chosen, network, changes)
    private val reversible = if (locked) emptySet() else PackageFilter.listed(network)

    fun reason(packageName: String): Reason? = when {
        !PackageFilter.inTunnel(packageName, provider) ->
            if (packageName in reversible) Reason.Reversible else Reason.Provider
        !PackageFilter.inTunnel(packageName, all) -> Reason.Access
        else -> null
    }

    /** A rule may be made for it: it is in the tunnel, or the rule takes it there. */
    fun pickable(packageName: String) = reason(packageName).let { it == null || it == Reason.Reversible }
}

internal fun typeLabel(type: UserRule.Type) = when (type) {
    UserRule.Type.Site -> R.string.rule_site
    UserRule.Type.App -> R.string.rule_app
    UserRule.Type.Ip -> R.string.rule_ip
    UserRule.Type.Keyword -> R.string.rule_keyword
    UserRule.Type.Geosite -> R.string.rule_geosite
    UserRule.Type.Geoip -> R.string.rule_geoip
}

/** Частые категории сайтов — подсказками, пока поле пустое (D-126). */
private val POPULAR_SITES = listOf("category-ru", "youtube", "telegram", "openai", "discord", "instagram", "tiktok", "category-ads-all")

/** Частые страны — подсказками. */
private val COUNTRIES = listOf("RU", "BY", "KZ")

/** Категория словами: сервис — своим именем, сборная — по-русски; прочие — как в базе. */
private fun categoryLabel(context: Context, code: String) = when (code) {
    "category-ru" -> context.getString(R.string.rule_geosite_ru)
    "category-ads-all" -> context.getString(R.string.rule_geosite_ads)
    else -> BRANDS[code] ?: code
}

private val BRANDS = mapOf(
    "youtube" to "YouTube",
    "telegram" to "Telegram",
    "openai" to "ChatGPT",
    "discord" to "Discord",
    "instagram" to "Instagram",
    "tiktok" to "TikTok",
)

internal fun targetLabel(target: UserRule.Target) = when (target) {
    UserRule.Target.Direct -> R.string.rule_direct
    UserRule.Target.Proxy -> R.string.rule_proxy
    UserRule.Target.Block -> R.string.rule_block
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRuleSheet(
    open: Boolean,
    rules: List<UserRule>,
    bypass: Bypass?,
    onAdd: (List<UserRule>) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(UserRule.Type.Site) }
    var input by remember { mutableStateOf("") }
    // Several apps at once, in the order they were picked; each gets a rule of its own (D-326).
    var apps by remember { mutableStateOf(listOf<String>()) }
    var target by remember { mutableStateOf(UserRule.Target.Direct) }
    // On a TV OK on an app moves the frame on to «Добавить», and Up from «Куда» comes back to that app (D-357):
    // otherwise the remote walked the whole list to reach the button. Letting an app go keeps the frame in the list.
    val tv = LocalTv.current
    var marked by remember { mutableStateOf<String?>(null) }
    val appList = rememberLazyListState()
    val appFocus = remember { FocusRequester() }
    val addFocus = remember { FocusRequester() }
    // Введённое правило молча не бросаем: закрыть — значит сначала спросить (D-135).
    var asking by remember { mutableStateOf(false) }
    val entered = if (type == UserRule.Type.App) apps.isNotEmpty() else input.isNotBlank()

    if (asking) {
        DuckerConfirmSheet(
            title = stringResource(R.string.rule_unsaved),
            description = stringResource(R.string.rule_unsaved_hint),
            isDestructive = true,
            cancelLabel = stringResource(R.string.config_stay),
            confirmLabel = stringResource(R.string.rule_discard),
            onConfirm = {
                asking = false
                onDismiss()
            },
            onCancel = { asking = false },
        )
    }

    // Категории — из базы geosite в самом приложении: неизвестную ядро пропустит молча, а
    // человек должен увидеть опечатку сразу (D-126).
    val categories by produceState(siteCategories) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.assets.open("geosite.dat").use { geositeCategories(it.readBytes()) } }.getOrNull()
            }
            siteCategories = value
        }
    }

    // Приложение, выбранное до ответа службы, могло оказаться под замком. Категория без списка не
    // проходит: неизвестную ядро молча пропустит (D-126), и правило с опечаткой просто не сработает.
    val picked = apps.filter { bypass?.pickable(it) ?: true }
    val value = if (type == UserRule.Type.App) picked.firstOrNull()
    else ruleValue(type, input)?.takeIf { type != UserRule.Type.Geosite || categories?.contains(it) == true }

    // Подсказки категорий: пока пусто — частые, по мере ввода — подходящие из базы.
    val needle = input.trim().lowercase()
    val codes = remember(type, categories, needle) {
        when {
            type != UserRule.Type.Geosite -> emptyList()
            needle.isEmpty() -> POPULAR_SITES
            else -> categories.orEmpty().filter { needle in it }
                .sortedWith(compareBy({ !it.startsWith(needle) }, { it.length }, { it }))
                .take(SUGGESTIONS)
        }
    }
    // After the recomposition that enables the button: a disabled one takes no focus.
    LaunchedEffect(marked) {
        if (marked != null) addFocus.requestFocus()
    }

    // Недописанная категория с подходящими подсказками — ещё не ошибка.
    val choosing = type == UserRule.Type.Geosite && value == null && needle.isNotEmpty() && codes.isNotEmpty()
    // Список категорий ещё читается — «Добавить» ждёт, но ошибкой это не называем.
    val invalid = type != UserRule.Type.App && input.isNotBlank() && value == null && !choosing &&
        !(type == UserRule.Type.Geosite && categories == null)

    fun choose(next: UserRule.Type) {
        if (next == type) return
        type = next
        input = ""
    }

    val air = LocalAirPalette.current
    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.rule_new),
        busy = false,
        onAsk = if (entered) ({ asking = true }) else null,
        onDismiss = onDismiss,
        onClosed = onClosed,
        scrollable = air == null,
        compact = true,
    ) {
        val floating = LocalFloatingSheet.current
        val form: @Composable (Boolean) -> Unit = { pinned ->
            val density = LocalDensity.current
            val ime = WindowInsets.ime
            val imeSource = WindowInsets.imeAnimationSource
            val imeTarget = WindowInsets.imeAnimationTarget
            val keyboard by remember(density, ime, imeSource, imeTarget) {
                derivedStateOf { maxOf(ime.getBottom(density), imeSource.getBottom(density), imeTarget.getBottom(density)) > 0 }
            }
            Column(
                modifier = Modifier.fillMaxWidth()
                    .then(if (floating && !pinned) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                verticalArrangement = Arrangement.spacedBy(if (floating) 8.dp else 16.dp),
            ) {
                // No «Что» above the kinds: the pills say themselves what is chosen (D-326).
                if (floating) RuleKindGrid(selected = type, onSelect = ::choose)
                else KindPills(selected = type, onSelect = ::choose)

                Column(
                    modifier = Modifier.fillMaxWidth()
                        .then(if (pinned) Modifier.weight(1f, fill = false) else Modifier)
                        .then(if (floating && !keyboard) Modifier.animateContentSize(AirSizeSpring) else Modifier)
                        .then(if (pinned && type != UserRule.Type.App) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                ) {
                    if (type == UserRule.Type.App) {
                        AppPicker(
                            selected = apps,
                            existing = remember(rules) { rules.filter { it.type == UserRule.Type.App }.associate { it.value to it.target } },
                            bypass = bypass,
                            list = appList,
                            marked = marked,
                            markedFocus = appFocus,
                            pinned = pinned,
                            // A tap marks an app, a second one lets it go (D-326).
                            onSelect = {
                                val add = it !in apps

                                apps = if (add) apps + it else apps - it
                                if (tv) marked = it.takeIf { add }
                            },
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetField(
                                value = input,
                                onValue = { input = it },
                                placeholder = stringResource(
                                    when (type) {
                                        UserRule.Type.Site -> R.string.rule_site_hint
                                        UserRule.Type.Keyword -> R.string.rule_keyword_hint
                                        UserRule.Type.Geosite -> R.string.rule_geosite_hint
                                        UserRule.Type.Geoip -> R.string.rule_geoip_hint
                                        else -> R.string.rule_ip_hint
                                    },
                                ),
                                enabled = true,
                                error = invalid,
                                next = addFocus,
                                machine = true,
                            )

                            val note = when {
                                invalid -> when (type) {
                                    UserRule.Type.Site -> R.string.rule_invalid_site
                                    UserRule.Type.Keyword -> R.string.rule_invalid_keyword
                                    UserRule.Type.Geosite -> R.string.rule_invalid_geosite
                                    UserRule.Type.Geoip -> R.string.rule_invalid_geoip
                                    else -> R.string.rule_invalid_ip
                                }
                                floating -> null
                                choosing -> R.string.rule_geosite_choose
                                type == UserRule.Type.Geosite -> R.string.rule_geosite_about
                                type == UserRule.Type.Geoip -> R.string.rule_geoip_about
                                else -> null
                            }

                            if (note != null) {
                                Text(
                                    text = stringResource(note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (type == UserRule.Type.Geosite) {
                                if (floating) {
                                    RulePresetGrid(
                                        POPULAR_SITES.map { it to categoryLabel(context, it) },
                                        selected = needle,
                                        wideFirstPreset = true,
                                        onPick = { input = it },
                                    )
                                    val matches = codes.filterNot { it in POPULAR_SITES }
                                    if (matches.isNotEmpty()) {
                                        RulePresetGrid(
                                            matches.map { it to categoryLabel(context, it) },
                                            selected = value,
                                            onPick = { input = it },
                                        )
                                    }
                                } else {
                                    Suggestions(codes.map { it to categoryLabel(context, it) }, selected = value, onPick = { input = it })
                                }
                            }

                            if (type == UserRule.Type.Geoip) {
                                val options = COUNTRIES.map { it to Locale.Builder().setRegion(it).build().displayCountry }
                                if (floating) RulePresetGrid(options, selected = value, onPick = { input = it })
                                else Suggestions(options, selected = value, onPick = { input = it })
                            }
                        }
                    }
                }

                Labeled(
                    stringResource(if (floating) R.string.rule_action else R.string.rule_where),
                    modifier = if (floating) Modifier.padding(top = 8.dp) else Modifier,
                ) {
                    val targets = listOf(UserRule.Target.Direct, UserRule.Target.Proxy, UserRule.Target.Block)
                    val scheme = MaterialTheme.colorScheme
                    val block = target == UserRule.Target.Block
                    val air = LocalAirPalette.current != null

                    PillSegments(
                        labels = targets.map { stringResource(targetLabel(it)) },
                        selected = targets.indexOf(target),
                        onSelect = { target = targets[it] },
                        // Air keeps its own pill for the plain choices; only «Блокировать» turns red.
                        selectedContainerColor = if (floating) {
                            if (block) scheme.error.copy(alpha = 0.10f) else if (air) null else scheme.primaryContainer
                        } else null,
                        selectedContentColor = if (floating) {
                            if (block) scheme.error else if (air) null else scheme.onPrimaryContainer
                        } else null,
                        // Only to a row still composed: the list may have scrolled it away since, then Up goes as usual.
                        modifier = Modifier.onPreviewKeyEvent { event ->
                            val back = marked?.takeIf { app ->
                                type == UserRule.Type.App && appList.layoutInfo.visibleItemsInfo.any { it.key == app }
                            }

                            if (back == null || event.key != Key.DirectionUp) return@onPreviewKeyEvent false
                            if (event.type == KeyEventType.KeyDown) appFocus.requestFocus()
                            true
                        },
                    )
                }

                // Several apps: the count on the button, as the picked rows may be scrolled away.
                val count = if (type == UserRule.Type.App) picked.size else 0

                SheetButton(
                    text = stringResource(R.string.add) + if (count > 1) stringResource(R.string.separator) + formatCount(count) else "",
                    busyText = "",
                    busy = false,
                    enabled = value != null,
                    onClick = {
                        if (type == UserRule.Type.App) onAdd(picked.map { UserRule(type, it, target) })
                        else value?.let { onAdd(listOf(UserRule(type, it, target))) }
                    },
                    modifier = Modifier.focusRequester(addFocus),
                )
            }
        }
        if (floating) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Below this the fixed sections would leave no tappable list area.
                form(maxHeight >= 330.dp && LocalDensity.current.fontScale <= 1.4f)
            }
        } else {
            form(false)
        }
    }
}

/** Готовые значения пилюлями: нажал — оно в поле. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Suggestions(options: List<Pair<String, String>>, selected: String?, onPick: (String) -> Unit) {
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (code, label) ->
            Pill(text = label, onClick = { onPick(code) }, selected = code == selected, role = Role.RadioButton)
        }
    }
}

/**
 * Шесть видов правила пилюлями со значками (D-326), двумя рядами: частые сверху, новые (D-126) под ними. Ряд
 * делится по длине подписей, как кнопки журнала (D-114): по ширине подписи пилюли ложились в три ряда, а
 * плитки были ещё выше — с «Приложением» кнопка «Добавить» уезжала под край панели.
 */
@Composable
private fun KindPills(selected: UserRule.Type, onSelect: (UserRule.Type) -> Unit) {
    val rows = listOf(
        listOf(UserRule.Type.Site to R.string.rule_site, UserRule.Type.App to R.string.rule_app, UserRule.Type.Ip to R.string.rule_ip),
        listOf(
            UserRule.Type.Keyword to R.string.rule_keyword,
            UserRule.Type.Geosite to R.string.rule_geosite,
            UserRule.Type.Geoip to R.string.rule_geoip,
        ),
    )

    val kinds = rows.flatten()
    val labels = kinds.map { stringResource(it.second) }
    val weights = labelWeights(labels, MaterialTheme.typography.labelLarge, KIND_PILL_ROOM)
    val enlarged = LocalDensity.current.fontScale > 1f

    BoxWithConstraints(Modifier.selectableGroup()) {
        val gap = with(LocalDensity.current) { KIND_PILL_GAP.toPx() }
        // Under an enlarged system font the pills keep their size and take more rows: three in a row on a narrow
        // phone shrank their labels to a few pixels. At the normal size the two rows stay as they were.
        val perRow = if (!enlarged) 3 else (3 downTo 1).firstOrNull { n ->
            weights.chunked(n).all { it.sum() + gap * (it.size - 1) <= constraints.maxWidth }
        } ?: 1

        Column {
            kinds.indices.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KIND_PILL_GAP)) {
                    row.forEach { i ->
                        val kind = kinds[i].first

                        Pill(
                            text = labels[i],
                            onClick = { onSelect(kind) },
                            modifier = Modifier.weight(weights[i]),
                            selected = kind == selected,
                            icon = typeIcon(kind),
                            role = Role.RadioButton,
                            fit = true,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Выбор приложения поиском: приложений сотни, листать все не хочется. Идущие мимо туннеля — с
 * замком и причиной: правило на них не сработает. У приложения с правилом видно, какое оно, —
 * новое его заменит (D-135).
 *
 * System apps show only with «Системные» beside the search, as on «Приложения».
 */
@Composable
private fun AppPicker(
    selected: List<String>,
    existing: Map<String, UserRule.Target>,
    bypass: Bypass?,
    list: LazyListState,
    /** The app the remote marked last; its row takes [markedFocus]. */
    marked: String?,
    markedFocus: FocusRequester,
    pinned: Boolean,
    onSelect: (String) -> Unit,
) {
    val context = LocalContext.current
    val air = LocalAirPalette.current?.takeIf { LocalFloatingSheet.current }
    val apps by produceState<List<AppRow>?>(null) {
        value = withContext(Dispatchers.IO) {
            loadApps(context).sortedWith(compareBy<AppRow> { it.system }.thenBy { it.label.lowercase() })
        }
    }
    var query by remember { mutableStateOf("") }
    var system by remember { mutableStateOf(false) }
    // «Готово» on a TV takes the frame to the first app found (D-377).
    val first = remember { FocusRequester() }

    Column(verticalArrangement = Arrangement.spacedBy(if (air != null) 8.dp else 16.dp)) {
        // Share a row so the app list can use the remaining height.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KIND_PILL_GAP)) {
            Box(Modifier.weight(1f)) {
                SheetField(
                    value = query,
                    onValue = { query = it },
                    placeholder = stringResource(R.string.rule_find_app),
                    enabled = true,
                    next = first,
                    compact = air != null,
                )
            }

            if (air != null) {
                RuleSystemFilter(stringResource(R.string.apps_system_short), system) { system = !system }
            } else Pill(
                text = stringResource(R.string.apps_system_short),
                onClick = { system = !system },
                selected = system,
                role = Role.Switch,
                fit = true,
            )
        }

        Box(
            Modifier.fillMaxWidth()
                .then(if (pinned) Modifier.weight(1f, fill = false) else Modifier)
                .then(
                    if (air != null) Modifier.heightIn(min = 140.dp, max = PICKER_HEIGHT)
                        .fillMaxHeight()
                        .sheetSurface(RoundedCornerShape(20.dp))
                    else Modifier.height(PICKER_HEIGHT),
                ),
            contentAlignment = Alignment.Center,
        ) {
            val shown = apps

            if (shown == null) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                val needle = query.trim()
                val filtered = remember(shown, needle, system) {
                    shown.filter {
                        (system || !it.system) &&
                            (needle.isEmpty() || it.label.contains(needle, true) || it.packageName.contains(needle, true))
                    }
                }

                // A gap between the rows, or several marked one after another merge into one black block (D-326).
                val chosenColor = air?.proxySelectedSurface ?: chosenFill()
                LazyColumn(
                    Modifier.fillMaxSize().then(if (air != null) Modifier.ruleScrollFade(list, air.sheetNestedSurface) else Modifier),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val chosen = app.packageName in selected
                        val reason = bypass?.reason(app.packageName)
                        // The provider's rows open for a rule stand as any other, with their note (D-471).
                        val outside = reason?.takeIf { it != Bypass.Reason.Reversible }
                        val rule = existing[app.packageName]
                        val note = when {
                            outside == Bypass.Reason.Provider -> stringResource(R.string.rule_app_provider)
                            outside == Bypass.Reason.Access -> stringResource(R.string.rule_app_access)
                            reason == Bypass.Reason.Reversible -> stringResource(R.string.rule_app_provider_open)
                            rule != null -> stringResource(R.string.rule_app_exists, stringResource(targetLabel(rule)))
                            bypass != null && !bypass.locked && app.packageName in bypass.reversed -> stringResource(R.string.apps_changed_by_you)
                            else -> null
                        }

                        // The chosen row is filled like the chosen subscription (D-101): the former grey
                        // was next to invisible on the sheet in both themes. The fill flows in, and the
                        // text changes color exactly halfway.
                        val fill by animateFloatAsState(if (chosen) 1f else 0f, tween(240), label = "appFill")
                        val filled = fill > 0.5f
                        val ink = when {
                            filled -> MaterialTheme.colorScheme.onPrimaryContainer
                            outside == null -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val quiet = if (filled) ink else MaterialTheme.colorScheme.onSurfaceVariant

                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(chosenColor.copy(alpha = chosenColor.alpha * fill))
                                .then(if (app.packageName == marked) Modifier.focusRequester(markedFocus) else Modifier)
                                .then(if (app === filtered.first()) Modifier.focusRequester(first) else Modifier)
                                // No press wave: it is tinted for the unfilled row, played over the fresh fill
                                // and dimmed the text for a third of a second (D-292). The fill is the answer.
                                .toggleable(
                                    value = chosen,
                                    interactionSource = null,
                                    indication = null,
                                    enabled = outside == null,
                                    role = Role.Checkbox,
                                ) { onSelect(app.packageName) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppIcon(
                                app.packageName,
                                32.dp,
                                Modifier.clip(MaterialTheme.shapes.small).alpha(if (outside == null) 1f else DIMMED),
                            )

                            Column(Modifier.weight(1f)) {
                                Text(
                                    app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                if (note != null) {
                                    Text(
                                        note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = quiet,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (air != null) {
                                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                    if (outside != null) {
                                        Icon(Symbols.Lock, null, Modifier.size(18.dp), tint = quiet)
                                    } else if (fill > 0f) {
                                        Box(
                                            Modifier.fillMaxSize().alpha(fill).background(air.proxySelectionBadge, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Symbols.Check, null, Modifier.size(14.dp), tint = air.onProxySelectionBadge)
                                        }
                                    }
                                }
                            } else if (outside != null) {
                                Icon(
                                    Symbols.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = quiet,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Labeled(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // In an Air sheet the label reads like the subscription editor's field labels.
    val sheet = LocalAirPalette.current != null && LocalFloatingSheet.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (sheet) 5.dp else 8.dp)) {
        Text(
            text = label,
            modifier = if (sheet) Modifier.padding(start = 4.dp) else Modifier,
            style = if (sheet) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        content()
    }
}

private val PICKER_HEIGHT = 260.dp
private const val DIMMED = 0.5f
private const val SUGGESTIONS = 8

/** Half of [Pill]'s room around a label with an icon: 10 + 18 + 6 + 14 = 48 in all. */
private val KIND_PILL_ROOM = 24.dp
private val KIND_PILL_GAP = 6.dp
