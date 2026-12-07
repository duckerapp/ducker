package com.github.kr328.clash.ui.logs

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.kr328.clash.core.model.LogMessage
import com.github.kr328.clash.log.LogcatFilter
import com.github.kr328.clash.util.withClash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.StringWriter
import java.util.Date

data class LogsState(
    val lines: List<LogMessage> = emptyList(),
    val streaming: Boolean = false,
    /** The number of the first of [lines] among all this screen has shown: a row's key is `first + index`. */
    val first: Long = 0,
    val alertIndices: IntArray = IntArray(0),
) {
    internal fun lastRowKey(errorsOnly: Boolean): Long? {
        val index = if (errorsOnly) alertIndices.lastOrNull() ?: return null else lines.lastIndex
        return if (index >= 0) first + index else null
    }

    internal fun append(batch: List<LogMessage>): LogsState {
        if (batch.isEmpty()) return this

        val keptNew = batch.size.coerceAtMost(LIMIT)
        val keptOld = lines.size.coerceAtMost(LIMIT - keptNew)
        val next = buildList(keptOld + keptNew) {
            addAll(lines.subList(lines.size - keptOld, lines.size))
            addAll(batch.subList(batch.size - keptNew, batch.size))
        }
        val alerts = IntArray(next.size)
        var count = 0
        next.forEachIndexed { index, line ->
            if (line.level == LogMessage.Level.Warning || line.level == LogMessage.Level.Error) {
                alerts[count++] = index
            }
        }
        return copy(
            lines = next,
            first = first + (lines.size - keptOld) + (batch.size - keptNew),
            alertIndices = alerts.copyOf(count),
        )
    }

    internal fun withoutLines(): LogsState =
        if (lines.isEmpty()) this else LogsState(streaming = streaming, first = first + lines.size)
}

/** Дальше этого в памяти не держим: при уровне debug ядро пишет сотни строк в секунду. */
private const val LIMIT = 2000

/** Реже, чем раз в треть секунды, человеку и не нужно, а перерисовок это экономит много. */
private const val FLUSH_MS = 300L

/** The clipboard's share of the report: about 200 KB as the system carries text (two bytes a character). */
internal const val CLIP_CHARS = 100_000

/**
 * The newest whole lines of [text] that fit in [budget] characters, under a line that says how many older ones were
 * left out. [text] that fits is returned as it is.
 */
internal fun newestLines(text: String, budget: Int): String {
    if (text.length <= budget) return text

    val lines = text.lines().dropLastWhile { it.isEmpty() }
    var size = 0
    var kept = 0

    // A line's length and its line break; the note above them takes its own share.
    for (line in lines.asReversed()) {
        if (size + line.length + 1 > budget - NOTE_ROOM) break

        size += line.length + 1
        kept++
    }

    val note = "# ${lines.size - kept} older lines left out to fit the clipboard; Share or Save gives the whole report"

    return (listOf(note) + lines.takeLast(kept)).joinToString("\n", postfix = "\n")
}

private const val NOTE_ROOM = 120

class LogsViewModel : ViewModel() {
    private val _state = MutableStateFlow(LogsState())
    val state: StateFlow<LogsState> = _state.asStateFlow()

    /** Where the service's last reply ended: the next request asks from there (D-290). */
    private var epoch = 0L
    private var after = 0L

    /** Between Home's onStart and onStop: the poll waits for it before each request, keeping its place and rows (D-676). */
    val hostStarted = MutableStateFlow(true)

    private var pump: Job? = null
    private var clearJob: Job? = null

    fun start() {
        if (pump != null) return

        pump = viewModelScope.launch {
            _state.update { it.copy(streaming = true) }

            while (isActive) {
                hostStarted.first { it }

                val clearing = clearJob
                clearing?.join()
                if (clearing !== clearJob) continue

                // The service holds the lines, and the screen asks for the new ones (D-290). A
                // request waits while the app is hidden — the interface is unbound from the service
                // then — and the first one after the return brings what was written meanwhile.
                val slice = runCatching { withClash { queryLogs(epoch, after) } }.getOrNull()

                if (slice != null && clearing === clearJob) {
                    epoch = slice.epoch
                    after = slice.next

                    if (slice.lines.isNotEmpty()) {
                        val previous = _state.value
                        val next = withContext(Dispatchers.Default) { previous.append(slice.lines) }
                        // A clear can arrive while a batch is being read or assembled.
                        if (clearing === clearJob) _state.value = next
                    }
                }

                delay(FLUSH_MS)
            }
        }
    }

    fun stop() {
        pump?.cancel()
        pump = null

        _state.update { it.copy(streaming = false) }
    }

    fun clear() {
        _state.update { it.withoutLines() }

        // The service's copy too: otherwise the lines come back once this process is evicted.
        val previous = clearJob
        clearJob = viewModelScope.launch {
            previous?.join()
            runCatching { withClash { clearLogs() } }
        }
    }

    /**
     * Текст для отправки в поддержку. Тем же фильтром, что и выгрузка в файл: адреса узлов,
     * ключи и идентификатор устройства прячутся (инвариант 4).
     *
     * Кроме строк с этого экрана — справка о телефоне и записи самописца службы (D-111):
     * сбой обычно случается не тогда, когда журнал открыт. Читается с диска, поэтому не в
     * главном потоке.
     */
    suspend fun report(context: Context): String = parts(context).let { (device, events) -> device + events }

    /**
     * The report for the clipboard: at most [CLIP_CHARS], the device part whole and then the newest of the rest
     * ([newestLines]). The whole report went to the clipboard in one piece — the black box alone holds up to 1500
     * lines — and a phone hung on it (a Mi 9T); one call to the system carries about 1 MB at most, and a larger
     * clip fails. «Отправить» and «Сохранить» keep the whole report.
     */
    suspend fun clipReport(context: Context): String =
        parts(context).let { (device, events) -> device + newestLines(events, CLIP_CHARS - device.length) }

    /** The report in two parts: the device's own, then what happened — the black box, crashes, this screen's lines. */
    private suspend fun parts(context: Context): Pair<String, String> = withContext(Dispatchers.IO) {
        val device = StringWriter()
        val events = StringWriter()

        LogcatFilter(device, context).use { filter ->
            filter.writeHeader(Date())
            filter.writeDevice()
            filter.writeExitReasons()
        }
        LogcatFilter(events, context).use { filter ->
            filter.writeFlight()
            filter.writeCrashes()

            _state.value.lines.forEach(filter::writeMessage)
        }

        device.toString() to events.toString()
    }

    override fun onCleared() {
        stop()

        super.onCleared()
    }
}
