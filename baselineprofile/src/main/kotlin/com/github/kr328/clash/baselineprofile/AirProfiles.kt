package com.github.kr328.clash.baselineprofile

import android.os.Build
import android.widget.EditText
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Condition
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.util.regex.Pattern
import kotlin.concurrent.thread

/** Run with baselineprofile/generate.sh on a disposable emulator: fixture setup clears app data. */
class AirProfiles {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun collectProfiles() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val target = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: "app.ducker.android"
        val device = UiDevice.getInstance(instrumentation)
        // The connected Home timer emits accessibility updates every second.
        Configurator.getInstance().waitForIdleTimeout = 1_000

        check(device.executeShellCommand("pm clear $target").trim() == "Success") {
            "Could not clear the app before collecting profiles."
        }
        if (Build.VERSION.SDK_INT >= 33) {
            device.executeShellCommand("pm grant $target android.permission.POST_NOTIFICATIONS")
            device.executeShellCommand("cmd locale set-app-locales $target --locales en")
        }

        rule.collect(packageName = target, outputFilePrefix = "welcome", includeInStartupProfile = true) {
            launchFromHome()
            need(By.text("Add subscription"))
        }

        serveSubscription().use { server ->
            val link = "http://${ownAddress()}:${server.localPort}/sub.yaml"
            var imported = false
            rule.collect(packageName = target, outputFilePrefix = "air-tour", includeInStartupProfile = false) {
                launchFromHome()
                if (!imported) {
                    addSubscription(link)
                    imported = true
                }
                tour()
            }

            rule.collect(packageName = target, outputFilePrefix = "subscribed", includeInStartupProfile = true) {
                launchFromHome()
                need(By.desc("Connect"))
            }
        }
    }

    private fun MacrobenchmarkScope.launchFromHome() {
        pressHome()
        startActivityAndWait()
    }

    /** Первое добавление — тем же путём, что у человека: кнопка, ссылка в поле, «Добавить». */
    private fun MacrobenchmarkScope.addSubscription(link: String) {
        tap(By.text("Add subscription"))
        need(By.clazz(EditText::class.java)).text = link
        // Кнопка оживает, когда поле приняло ссылку; нажатие раньше уходит в пустоту.
        need(By.text(link))
        tap(By.text("Add"))

        // Панель уезжает, только когда подписка скачана и принята ядром; с ошибкой она остаётся.
        check(device.wait(Until.gone(By.clazz(EditText::class.java)), 30_000)) { "Подписка не добавилась. ${seen()}" }
    }

    private fun MacrobenchmarkScope.tour() {
        val width = device.displayWidth
        val middle = device.displayHeight / 2

        fun nextTab(tab: String, mark: BySelector) {
            device.waitForIdle()
            // Start below the Hero button, whose drag handler consumes horizontal gestures.
            val y = middle * 3 / 2
            device.swipe(width * 5 / 6, y, width / 6, y, 8)
            if (!device.wait(Until.hasObject(mark), 5_000)) tap(By.desc(tab))
            need(mark)
        }

        // Ленивый список подтягивает свои пути отдельно от всего остального.
        fun scroll() {
            repeat(2) { device.swipe(width / 2, middle + middle / 2, width / 2, middle / 2, 8); device.waitForIdle() }
            repeat(2) { device.swipe(width / 2, middle / 2, width / 2, middle + middle / 2, 8); device.waitForIdle() }
        }

        connectVpn()
        restartUiWithVpn()

        // «Прокси»: прокрутка, замер задержек и выбор узла.
        // The check is shown in an open group. A later pass may restore the group's expanded state.
        val group = named("Main")
        nextTab("Proxies", group)
        val groupCheck = By.desc(CHECKING_OR_CHECK)
        if (!device.hasObject(groupCheck)) reach(groupCheck) { tap(group) }
        scroll()
        check(device.wait(Until.gone(By.desc(CHECKING)), 20_000)) { "Automatic check did not finish. ${seen()}" }
        tap(By.desc("Check"))
        device.wait(Until.hasObject(By.desc(CHECKING)), 2_000)
        check(device.wait(Until.gone(By.desc(CHECKING)), 20_000)) { "Замер задержек не закончился. ${seen()}" }
        // Имя выбранного узла стоит на экране дважды — на карточке и в шапке группы. Берём
        // невыбранный: от прошлого прохода выбор остаётся, а нажатие на шапку группу сворачивает.
        val chosen = checkNotNull(NODES.take(2).firstOrNull { device.findObjects(named(it)).size == 1 }) {
            "Нет невыбранного узла. ${seen()}"
        }
        val node = named(chosen)
        tap(node)
        check(device.wait(Condition<UiDevice, Boolean> { it.findObjects(node).size > 1 }, 10_000)) {
            "Узел не выбрался. ${seen()}"
        }

        val actions = By.desc("Actions")
        nextTab("Profiles", actions)
        tap(actions)
        reach(By.text("My rules")) { tap(By.desc("Edit")) }
        reach(By.text("Add rule")) { tap(By.text("My rules")) }
        device.pressBack()
        need(actions)

        reach(By.desc("Settings")) { tap(By.desc("Home")) }

        pickFromHome(chosen)

        // Настройки открываются шестерёнкой в шапке главной; «Приложения» — на странице «Connection».
        reach(By.text("Connection")) { tap(By.desc("Settings")) }
        reach(By.text("Apps")) { tap(By.text("Connection")) }
        scroll()
        reach(By.text(Pattern.compile("All except|Only selected"))) { tap(By.text("Apps")) }
        scroll()
        device.pressBack()
        need(By.text("Apps"))
        device.pressBack()
        need(By.text("Connection"))
        device.pressBack()

        tap(By.desc("Disconnect"))
        need(By.desc("Connect"))
        check(device.wait(Until.gone(CONNECTED_TIMER), 10_000)) { "VPN did not disconnect. ${seen()}" }
    }

    private fun MacrobenchmarkScope.connectVpn() {
        tap(By.desc("Connect"))
        val allow = By.res("android:id/button1")
        val preamble = By.text("Android will now ask about VPN")
        val permission = device.wait(Condition<UiDevice, Boolean> {
            it.hasObject(preamble) || it.hasObject(allow) || it.hasObject(CONNECTED_TIMER)
        }, 15_000)
        check(permission) { "VPN consent or connection did not appear. ${seen()}" }
        if (device.hasObject(preamble)) {
            tap(By.text("Continue"))
            tap(allow)
        } else {
            device.findObject(allow)?.click()
        }

        val backgroundTip = By.text("Keep the VPN running")
        if (device.wait(Until.hasObject(backgroundTip), 4_000)) {
            device.pressBack()
            check(device.wait(Until.gone(backgroundTip), 10_000)) { "VPN tip did not close. ${seen()}" }
        }
        need(CONNECTED_TIMER)
    }

    private fun MacrobenchmarkScope.restartUiWithVpn() {
        val service = "$packageName:background"
        val servicePid = device.executeShellCommand("pidof $service").trim()
        check(servicePid.isNotEmpty()) { "VPN service process is missing." }

        // AndroidX stops the package between passes. Restart just the UI here while the tunnel is up.
        pressHome()
        check(device.wait(Condition<UiDevice, Boolean> {
            it.executeShellCommand("am kill $packageName")
            it.executeShellCommand("pidof $packageName").isBlank()
        }, 10_000)) { "The UI process did not stop." }
        check(device.executeShellCommand("pidof $service").trim() == servicePid) { "VPN service stopped with the UI." }
        startActivityAndWait()
        need(CONNECTED_TIMER)
    }

    private fun MacrobenchmarkScope.pickFromHome(currentNode: String) {
        val sheet = By.text("All nodes")
        reach(sheet) { tap(named(currentNode)) }
        need(named(NODES.first()))

        // Use tile bounds so the swipe starts inside the grid and the sheet handle stays untouched.
        val visible = device.findObjects(FIXTURE_NODES).mapNotNull { tile ->
            runCatching { tile.text.trim('\u2068', '\u2069') to tile.visibleBounds }.getOrNull()
        }.filterNot { (_, bounds) -> bounds.isEmpty }
        check(visible.isNotEmpty()) { "No test nodes are visible in the Home picker. ${seen()}" }
        val first = visible.minBy { it.second.centerY() }.second
        val last = visible.maxBy { it.second.centerY() }.second
        check(last.centerY() > first.centerY()) { "Picker has fewer than two visible rows. ${seen()}" }
        device.swipe(last.centerX(), last.centerY(), last.centerX(), first.centerY(), 12)

        val visibleBefore = visible.map { it.first }.toSet()
        val next = checkNotNull(device.wait(Condition<UiDevice, String?> { screen ->
            screen.findObjects(FIXTURE_NODES).firstNotNullOfOrNull { tile ->
                runCatching { tile.text.trim('\u2068', '\u2069') }.getOrNull()
                    ?.takeUnless { it == currentNode || it in visibleBefore }
            }
        }, 5_000)) { "No new node became visible after scrolling the Home picker. ${seen()}" }
        tap(named(next))
        check(device.wait(Until.gone(sheet), 10_000)) { "Home picker did not close after selecting a node. ${seen()}" }
        need(By.desc("Settings"))
        need(named(next))
    }

    private fun MacrobenchmarkScope.need(what: BySelector, timeout: Long = 10_000) =
        checkNotNull(device.wait(Until.findObject(what), timeout)) { "Сценарий устарел — нет $what. ${seen()}" }

    /**
     * Жест и экран, к которому он ведёт. Жест, начатый, пока закрывается панель или доезжает
     * вкладка, приложение не принимает, поэтому повторяем его, пока экран не покажется.
     */
    private fun MacrobenchmarkScope.reach(mark: BySelector, gesture: () -> Unit) {
        repeat(3) {
            gesture()

            if (device.wait(Until.hasObject(mark), 3_000)) return
        }

        need(mark)
    }

    /**
     * Нажать, когда экран успокоился: касание посреди прокрутки её останавливает, а не нажимает.
     * Список после прокрутки ещё и пересобирается, и найденное успевает устареть — ищем заново.
     */
    private fun MacrobenchmarkScope.tap(what: BySelector) {
        device.waitForIdle()

        repeat(2) {
            try {
                return need(what).click()
            } catch (_: StaleObjectException) {
            }
        }

        need(what).click()
    }

    /** Подписи с экрана — в сообщение об ошибке: по ним видно, где сценарий разошёлся с приложением. */
    private fun MacrobenchmarkScope.seen(): String {
        val anyLabel = Pattern.compile(".+")
        val texts = device.findObjects(By.text(anyLabel)).mapNotNull { runCatching { it.text }.getOrNull() }
        val descriptions = device.findObjects(By.desc(anyLabel))
            .mapNotNull { runCatching { it.contentDescription }.getOrNull() }
        return "On screen: " + (texts + descriptions).distinct().joinToString(" | ")
    }
}

/** Подпись кружка замера, пока замер идёт. */
private val CHECKING = Pattern.compile("Checking.*")
private val CHECKING_OR_CHECK = Pattern.compile("Check.*")
private val CONNECTED_TIMER = By.text(Pattern.compile("[0-9]+:[0-9]{2}:[0-9]{2}"))

private val NODES = listOf("🇩🇪 Frankfurt", "🇳🇱 Amsterdam", "🇫🇮 Helsinki", "🇺🇸 New York")
    .flatMap { city -> (1..6).map { "$city $it" } }
private val FIXTURE_NODES = By.text(Pattern.compile(NODES.joinToString("|") { "⁨?${Pattern.quote(it)}⁩?" }))

/** A node's name on screen: the app wraps names in direction isolates (`String.isolated()`), not everywhere. */
private fun named(name: String): BySelector =
    By.text(Pattern.compile("⁨?" + Pattern.quote(name) + "⁩?"))

/**
 * Проверочная подписка. Узлы типа `direct`: ни чужих адресов, ни секретов, а VPN и замер
 * задержек на них работают по-настоящему. Групп несколько, узлов больше экрана — как у
 * настоящего провайдера.
 */
private val CONFIG = buildString {
    val nodes = NODES.joinToString { "\"$it\"" }

    appendLine("mode: rule")
    appendLine("log-level: warning")
    appendLine("dns: {enable: true, enhanced-mode: fake-ip, nameserver: [1.1.1.1, 8.8.8.8]}")
    appendLine("proxies:")
    NODES.forEach { appendLine("  - {name: \"$it\", type: direct}") }
    appendLine("proxy-groups:")
    appendLine("  - {name: Main, type: select, proxies: [Auto, $nodes]}")
    appendLine("  - {name: Auto, type: url-test, url: \"https://www.gstatic.com/generate_204\", interval: 300, proxies: [$nodes]}")
    appendLine("  - {name: Streaming, type: select, proxies: [Main, $nodes]}")
    appendLine("rules:")
    appendLine("  - MATCH,Main")
}

/**
 * Адрес устройства в его сети. По 127.0.0.1 ядро подписку не скачает: свои запросы оно
 * привязывает к сетевому интерфейсу. Пакетов этот сокет не шлёт — система лишь выбирает,
 * с какого адреса пошла бы наружу.
 */
private fun ownAddress() = DatagramSocket().use {
    it.connect(InetAddress.getByName("192.0.2.1"), 9)
    it.localAddress.hostAddress
}

/**
 * Раздаёт подписку приложению с этого же устройства. Заголовки — те, по которым главная
 * рисует карточки провайдера: объявление, срок, трафик, поддержка.
 */
private fun serveSubscription(): ServerSocket {
    val body = CONFIG.toByteArray()
    val head = buildString {
        append("HTTP/1.1 200 OK\r\n")
        append("Content-Type: text/yaml; charset=utf-8\r\n")
        append("Content-Length: ${body.size}\r\n")
        append("Connection: close\r\n")
        append("profile-title: Baseline\r\n")
        append("announce: Test subscription for the baseline profile\r\n")
        append("support-url: https://example.com/\r\n")
        append("subscription-userinfo: upload=0; download=15000000000; total=500000000000; expire=1900000000\r\n")
        append("\r\n")
    }.toByteArray()

    val server = ServerSocket(0)

    thread(isDaemon = true) {
        while (true) {
            val client = runCatching { server.accept() }.getOrNull() ?: break

            runCatching {
                client.use {
                    val request = it.getInputStream().bufferedReader()
                    while (!request.readLine().isNullOrEmpty()) Unit

                    it.getOutputStream().run { write(head); write(body); flush() }
                }
            }
        }
    }

    return server
}
