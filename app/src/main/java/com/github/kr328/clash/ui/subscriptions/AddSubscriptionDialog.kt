package com.github.kr328.clash.ui.subscriptions

import com.github.kr328.clash.ui.components.GlassTextButton
import com.github.kr328.clash.ui.components.sheetButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import com.github.kr328.clash.ui.components.Symbols
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.kr328.clash.ui.theme.LocalAirPalette
import kotlinx.coroutines.delay
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.SecureWindow
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetCreepingProgress
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.LocalTv
import com.github.kr328.clash.ui.components.LocalFloatingSheet
import com.github.kr328.clash.ui.components.labelWeights
import io.nayuki.qrcodegen.QrCode

/**
 * Добавление подписки (D-17, D-99): ссылка, QR-код, вставка из буфера и одиночные ссылки
 * протоколов.
 *
 * Панелью снизу, в языке остального приложения: поле — как поиск узлов, «Вставить» и
 * «Сканировать QR» — плитками, «Добавить» — чёрной пилюлей, как кнопка на панели вкладок.
 * Прежнее окно было стандартным диалогом, оставшимся от CMFA: серые текстовые кнопки,
 * поле с рамкой, а на время загрузки всё просто серело, как будто зависло. Теперь
 * загрузку показывает сама кнопка — крутящимся кольцом и словами.
 *
 * Поля «имя» нет: у подписки провайдер и так присылает название заголовком
 * `profile-title`, а до первого обновления сойдёт домен. Лишний ввод на этом шаге —
 * лишний повод бросить его на полпути.
 *
 * На телевизоре (D-162) слева от ввода — QR: подписку присылает телефон, а пультом ссылку
 * набирают, только если телефона с ducker нет. «Сканировать QR» там нет: у телевизора нет камеры.
 */
@Composable
fun AddSubscriptionDialog(
    open: Boolean,
    value: String,
    /** [value] is only the beginning of a long text (F-268): it is shown, not edited. */
    longText: Boolean = false,
    error: String,
    /** The age key of an encrypted subscription (D-442): its field shows after a download said so. */
    key: String = "",
    keyShown: Boolean = false,
    onKey: (String) -> Unit = {},
    /** The picked OpenVPN file needs a username and password (D-671): [value] is its name, read-only. */
    login: Boolean = false,
    user: String = "",
    onUser: (String) -> Unit = {},
    password: String = "",
    onPassword: (String) -> Unit = {},
    /** «Замок на ссылку и конфиг» is on (D-415): no screenshots while the key is on screen. */
    secure: Boolean = false,
    busy: Boolean,
    /** Доля загрузки подписки, 0..1 (D-212); `null` — пока неизвестна. */
    progress: Float? = null,
    /** The core asks a backup address of the subscription (stage 21): the line under the button says so. */
    backup: Boolean = false,
    onValue: (String) -> Unit,
    onPaste: () -> Unit,
    onScan: () -> Unit,
    onFile: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    /** Air: «×» beside the filling button stops the download and leaves the sheet open. */
    onCancel: () -> Unit = onDismiss,
    /** Air: the subscription is in; the button says so while the sheet leaves. */
    added: Boolean = false,
    /** Телевизор: что на месте QR. */
    receive: Receive? = null,
    onNewCode: () -> Unit = {},
) {
    val tv = LocalTv.current
    // Closing stops the reception at once and clears its code: the sheet, still sliding down, keeps the code it
    // showed, not an empty frame.
    val last = remember { arrayOf(receive) }
    if (open) last[0] = receive
    // «Готово» on a TV takes the frame to «Добавить» (D-377).
    val add = remember { FocusRequester() }
    val airPhone = LocalAirPalette.current != null && !tv
    // Air: a long download says so in the subtitle, in place of the rows that used to open under the button.
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(busy) {
        slow = false
        if (busy) {
            delay(SLOW_ADD_MS)
            slow = true
        }
    }
    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.add_subscription),
        hint = stringResource(
            when {
                login -> R.string.add_login_hint
                tv -> R.string.receive_hint
                airPhone && busy && backup -> R.string.subscription_trying_backup
                airPhone && busy && slow -> R.string.adding_hint
                else -> R.string.subscription_link_hint
            },
        ),
        // Закрывается и во время загрузки — это её отмена: провайдер может не ответить вовсе.
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
    ) {
        val manual: @Composable ColumnScope.() -> Unit = {
            val air = LocalFloatingSheet.current
            val field: @Composable () -> Unit = {
                SheetField(
                    value = value,
                    onValue = onValue,
                    placeholder = stringResource(R.string.subscription_link_placeholder),
                    enabled = !busy,
                    error = error.isNotEmpty(),
                    maxLines = 4,
                    readOnly = longText || login,
                    next = add,
                    machine = true,
                )
            }
            val hint = stringResource(R.string.subscription_input_long)
            if (air) {
                Column {
                    field()
                    AirSubscriptionFieldNotices(value, error, hint, showHint = longText, busy = busy, errorElsewhere = true)
                }
            } else {
                field()
                if (longText) {
                    Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                if (error.isNotEmpty()) FailureText(error)
            }

            if (keyShown) {
                SecureWindow(secure)
                SheetField(
                    value = key,
                    onValue = onKey,
                    placeholder = stringResource(R.string.subscription_age_key),
                    enabled = !busy,
                    next = add,
                    machine = true,
                )
            }

            if (login) {
                var visible by remember { mutableStateOf(false) }
                SecureWindow(secure)
                SheetField(
                    value = user,
                    onValue = onUser,
                    placeholder = stringResource(R.string.share_login),
                    enabled = !busy,
                    machine = true,
                )
                SheetField(
                    value = password,
                    onValue = onPassword,
                    placeholder = stringResource(R.string.backup_password),
                    enabled = !busy,
                    next = add,
                    machine = true,
                    passwordVisible = visible,
                    trailing = {
                        TextButton(enabled = !busy, onClick = { visible = !visible }) {
                            Text(stringResource(if (visible) R.string.backup_hide_password else R.string.backup_show_password))
                        }
                    },
                )
            }

            if (!air && !login) SubscriptionHttpWarning(value)

            if (air) AirAddErrorOrActions(error, busy) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionQuickAction(Symbols.ContentPaste, stringResource(R.string.paste), !busy, onPaste, Modifier.weight(1f))
                    SubscriptionQuickAction(
                        Symbols.QrCodeScanner,
                        stringResource(R.string.subscription_qr_short),
                        !busy,
                        onScan,
                        Modifier.weight(1f),
                        actionLabel = stringResource(R.string.scan_qr),
                    )
                    SubscriptionQuickAction(Symbols.FileOpen, stringResource(R.string.add_from_file), !busy, onFile, Modifier.weight(1f))
                }
            } else {
                val sources = listOfNotNull(
                    Triple(Symbols.ContentPaste, stringResource(R.string.paste), onPaste),
                    Triple(Symbols.QrCodeScanner, stringResource(R.string.scan_qr), onScan).takeIf { !tv },
                    Triple(Symbols.FileOpen, stringResource(R.string.add_from_file), onFile),
                )
                val weights = labelWeights(sources.map { it.second }, MaterialTheme.typography.labelLarge, TILE_PADDING)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sources.forEachIndexed { i, (icon, label, onClick) ->
                        SourceTile(icon, label, enabled = !busy, onClick = onClick, modifier = Modifier.weight(weights[i]))
                    }
                }
            }

            // The rows' gap is their own padding, not the sheet's spacing: it unfolds with them.
            Column {
                SheetCreepingProgress(busy = airPhone && busy, progress = progress) { shown ->
                    SheetButton(
                        text = stringResource(R.string.add),
                        busyText = stringResource(R.string.adding),
                        busy = busy,
                        enabled = value.isNotBlank() && (!login || user.isNotBlank()),
                        progress = shown,
                        onClick = onConfirm,
                        modifier = Modifier.focusRequester(add),
                        onCancel = if (airPhone) onCancel else null,
                        doneText = if (airPhone && added) stringResource(R.string.subscription_added) else null,
                    )
                }

                // Air: the subtitle and «×» say all this, and the sheet keeps its height while it works.
                if (airPhone) return@Column

                // Elsewhere only a fade: the panel (DuckerSheet) leads the height. Air's floating sheet does not, so the rows
                // unfold on the error's curve (SheetFold) and the two trade places in one move.
                AnimatedVisibility(
                    visible = busy,
                    enter = (if (air) expandVertically(SheetFold, expandFrom = Alignment.Top) else EnterTransition.None) +
                        fadeIn(tween(260, delayMillis = 120)),
                    exit = (if (air) shrinkVertically(SheetFold, shrinkTowards = Alignment.Top) else ExitTransition.None) +
                        fadeOut(tween(120)),
                ) {
                    Column(Modifier.padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Crossfade(backup, label = "addingHint") { trying ->
                            Text(
                                text = stringResource(if (trying) R.string.subscription_trying_backup else R.string.adding_hint),
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        GlassTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
        }

        if (tv) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ReceiveCode(last[0], onNewCode, Modifier.size(CODE_SIZE))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp), content = manual)
            }
        } else {
            manual()
        }
    }
}

@Composable
private fun ReceiveCode(receive: Receive?, onNewCode: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium

    if (receive is Receive.Waiting) {
        val qr = remember(receive.link) { QrCode.encodeText(receive.link, QrCode.Ecc.MEDIUM) }
        val label = stringResource(R.string.receive_code)
        val view = LocalView.current

        // Экран не гаснет, пока код показан: заставка закрыла бы его посреди сканирования.
        DisposableEffect(view) {
            view.keepScreenOn = true

            onDispose { view.keepScreenOn = false }
        }

        Box(modifier.clip(shape).qr(qr).semantics { contentDescription = label })

        return
    }

    Column(
        modifier = modifier.clip(shape).background(scheme.surface).border(1.dp, scheme.outlineVariant, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val text = when (receive) {
            Receive.Received -> R.string.receive_received
            Receive.NoNetwork -> R.string.receive_no_network
            Receive.Expired -> R.string.receive_expired
            else -> null
        }

        if (text != null) {
            Text(
                text = stringResource(text),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (receive == Receive.Expired) {
            GlassTextButton(onClick = onNewCode) { Text(stringResource(R.string.receive_again)) }
        }
    }
}

/** «Вставить», «Сканировать QR» и «Файл» — плитками, а не серыми надписями (D-99). */
@Composable
internal fun SourceTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier.sheetButton(shape, enabled, onClick = onClick)
                .padding(vertical = 16.dp, horizontal = TILE_PADDING).alpha(if (enabled) 1f else 0.5f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            FitLabel(label, MaterialTheme.typography.labelLarge)
        }
    }
}

private val TILE_PADDING = 8.dp

/** How every age key starts; the post-quantum ones go on `PQ-1`. */
internal const val AGE_KEY_PLACEHOLDER = "AGE-SECRET-KEY-1…"
private val CODE_SIZE = 248.dp

/**
 * A download's failure under the link field: the explanation in the error colour, and the core's own text for an
 * unknown error under it small and grey, as on the subscription's card (D-227) — support needs it, the person not.
 * The explanation is always one line, so the first line break parts them.
 */
@Composable
internal fun FailureText(error: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = error.substringBefore('\n'),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )

        val detail = error.substringAfter('\n', "")

        if (detail.isNotBlank()) {
            Text(
                text = detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/** After this long the subtitle says a download may take up to a minute. */
private const val SLOW_ADD_MS = 3_000L
