package com.github.kr328.clash.service.util

import com.github.kr328.clash.core.model.ProfileNetwork
import com.github.kr328.clash.service.model.AccessControlMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Главное, что здесь проверяется: галочка человека не отменяет список провайдера.
 * Если это сломается, у людей при включённом VPN отвалятся банк и госуслуги, а причину
 * они не найдут — в интерфейсе-то галочка снята.
 */
class PackageFilterTest {
    private val bank = "ru.bank"
    private val gov = "ru.gov"
    private val browser = "org.mozilla.firefox"

    private val profile = ProfileNetwork(excludePackage = listOf(bank, gov))

    private fun inTunnel(
        packageName: String,
        mode: AccessControlMode,
        chosen: Set<String>,
        profile: ProfileNetwork = this.profile,
    ) = PackageFilter.inTunnel(packageName, PackageFilter.decide(mode, chosen, profile))

    @Test
    fun `без профиля и без выбора в туннель идут все`() {
        assertTrue(inTunnel(browser, AccessControlMode.AcceptAll, emptySet(), ProfileNetwork()))
    }

    @Test
    fun `профильный список выводит приложение мимо туннеля в любом режиме`() {
        for (mode in AccessControlMode.entries) {
            assertFalse(inTunnel(bank, mode, emptySet()), "режим $mode")
        }
    }

    @Test
    fun `человек не может вернуть в туннель то, что вывел провайдер`() {
        // Даже отметив банк в режиме «только выбранные», человек не пустит его в туннель.
        assertFalse(inTunnel(bank, AccessControlMode.AcceptSelected, setOf(bank, browser)))
        assertTrue(inTunnel(browser, AccessControlMode.AcceptSelected, setOf(bank, browser)))
    }

    @Test
    fun `выбор человека складывается с профильным`() {
        val chosen = setOf(browser)
        val decision = PackageFilter.decide(AccessControlMode.DenySelected, chosen, profile)

        assertTrue(decision.allowed == null)
        assertTrue(decision.denied.containsAll(listOf(bank, gov, browser)))
    }

    @Test
    fun `include-package пускает в туннель только перечисленных`() {
        val only = ProfileNetwork(includePackage = listOf(browser), excludePackage = listOf(bank))

        assertTrue(inTunnel(browser, AccessControlMode.AcceptAll, emptySet(), only))
        assertFalse(inTunnel("com.other", AccessControlMode.AcceptAll, emptySet(), only))
        // The marks neither narrow nor widen it: its rows are reversed one by one (D-471).
        assertTrue(inTunnel(browser, AccessControlMode.AcceptSelected, setOf("com.other"), only))
        assertFalse(inTunnel("com.other", AccessControlMode.AcceptSelected, setOf("com.other"), only))
    }

    @Test
    fun `a reversed row goes the other way than the provider put it, in every mode`() {
        val only = ProfileNetwork(includePackage = listOf(browser), excludePackage = listOf(bank))

        for (mode in AccessControlMode.entries) for (chosen in listOf(emptySet(), setOf(bank, browser))) {
            fun decided(lists: ProfileNetwork, reversed: Set<String>) =
                PackageFilter.decide(mode, chosen, lists, PackageFilter.Changes(reversed = reversed))

            assertTrue(PackageFilter.inTunnel(bank, decided(profile, setOf(bank))), "$mode, $chosen")
            assertFalse(PackageFilter.inTunnel(gov, decided(profile, setOf(bank))), "$mode, $chosen")

            assertFalse(PackageFilter.inTunnel(browser, decided(only, setOf(browser))), "$mode, $chosen")
            assertTrue(PackageFilter.inTunnel(bank, decided(only, setOf(bank))), "$mode, $chosen")
            // Only the config's rows are reversed: a stale name, or an app the allowlist leaves out, stays put.
            assertFalse(PackageFilter.inTunnel("com.other", decided(only, setOf("com.other"))), "$mode, $chosen")
        }

        assertTrue(
            PackageFilter.decide(AccessControlMode.AcceptAll, emptySet(), ProfileNetwork(), PackageFilter.Changes(setOf(browser))) ==
                PackageFilter.decide(AccessControlMode.AcceptAll, emptySet(), ProfileNetwork())
        )
    }

    @Test
    fun `a rule takes the config's app into the tunnel, over a reversal, and only a listed one`() {
        val only = ProfileNetwork(includePackage = listOf(browser), excludePackage = listOf(bank))

        for (mode in AccessControlMode.entries) {
            fun inside(app: String, lists: ProfileNetwork, changes: PackageFilter.Changes) =
                PackageFilter.inTunnel(app, PackageFilter.decide(mode, setOf(gov), lists, changes))

            assertTrue(inside(bank, profile, PackageFilter.Changes(ruled = setOf(bank))), "$mode")
            // Reversed into the tunnel and ruled: still in it, not flipped twice.
            assertTrue(inside(bank, profile, PackageFilter.Changes(setOf(bank), setOf(bank))), "$mode")
            assertTrue(inside(browser, only, PackageFilter.Changes(setOf(browser), setOf(browser))), "$mode")
            assertFalse(inside("com.other", only, PackageFilter.Changes(ruled = setOf("com.other"))), "$mode")
        }
    }

    @Test
    fun `через VPN без отметок в туннель идут все, кроме списка провайдера`() {
        assertTrue(inTunnel(browser, AccessControlMode.AcceptSelected, emptySet()))
        assertFalse(inTunnel(bank, AccessControlMode.AcceptSelected, emptySet()))

        val only = ProfileNetwork(includePackage = listOf(browser))
        assertTrue(inTunnel(browser, AccessControlMode.AcceptSelected, emptySet(), only))
        assertFalse(inTunnel("com.other", AccessControlMode.AcceptSelected, emptySet(), only))

        // Галочка при этом не заблокирована: с неё начинается выбор.
        assertFalse(PackageFilter.lockedByProfile(browser, AccessControlMode.AcceptSelected, emptySet(), profile))
    }

    @Test
    fun `marks the provider's list takes past the tunnel leave all the others in it, not Ducker alone`() {
        val decision = PackageFilter.decide(AccessControlMode.AcceptSelected, setOf(bank), profile)

        assertEquals(PackageFilter.Decision(null, setOf(bank, gov)), decision)
        assertTrue(PackageFilter.inTunnel(browser, decision))
        // One mark left past the list keeps the narrowed tunnel.
        assertFalse(inTunnel(browser, AccessControlMode.AcceptSelected, setOf(bank, "com.other")))
    }

    @Test
    fun `заблокированным считается тот, чью судьбу галочка не меняет`() {
        assertTrue(PackageFilter.lockedByProfile(bank, AccessControlMode.DenySelected, emptySet(), profile))
        assertFalse(PackageFilter.lockedByProfile(browser, AccessControlMode.DenySelected, emptySet(), profile))

        // В режиме «все» галочки не значат ничего, поэтому заблокировано всё: экран
        // в этом режиме список и не показывает.
        assertTrue(PackageFilter.lockedByProfile(browser, AccessControlMode.AcceptAll, emptySet(), profile))
    }

    @Test
    fun `ответ для списка совпадает с поштучным при любых отметках и списках провайдера`() {
        val universe = listOf(bank, gov, browser, "com.other")

        fun subsets(): List<Set<String>> = (0 until (1 shl universe.size)).map { bits ->
            universe.filterIndexedTo(HashSet()) { i, _ -> bits and (1 shl i) != 0 }
        }

        for (mode in AccessControlMode.entries) for (include in subsets()) for (exclude in subsets()) {
            val lists = ProfileNetwork(includePackage = include.toList(), excludePackage = exclude.toList())
            val batch = PackageFilter.lockedByProfile(universe, mode, lists)

            for (chosen in subsets()) for (app in universe) {
                assertTrue(
                    (app in batch) == PackageFilter.lockedByProfile(app, mode, chosen, lists),
                    "$app, режим $mode, include $include, exclude $exclude, отмечены $chosen",
                )
            }
        }
    }
}
