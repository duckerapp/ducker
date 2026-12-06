package com.github.kr328.clash.service.data

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

/** Saved picks across D-658's renames of the built-in groups (D-661 item 1). */
class SelectionTest {
    private val uuid = UUID.randomUUID()
    private val renamed = setOf("Основной сервер", "⚡ Auto")

    @Test
    fun `a pick under an old name moves to the new group, the old fallback's name with it`() {
        val saved = listOf(
            Selection(uuid, "Основной профиль", "⚡ AUTO"),
            Selection(uuid, "⚡ AUTO", "NL"),
            Selection(uuid, "Google Поиск", "Без VPN"),
        )

        assertEquals(
            listOf(
                Selection(uuid, "Основной сервер", "⚡ Auto"),
                Selection(uuid, "⚡ Auto", "NL"),
                Selection(uuid, "Google Поиск", "Без VPN"),
            ),
            saved.renamedFor(renamed),
        )
        assertEquals(
            listOf(Selection(uuid, "Основной сервер", "DE")),
            listOf(Selection(uuid, "Основной профиль", "DE")).renamedFor(renamed),
        )
    }

    @Test
    fun `a config with the old group, without the new one, or a pick already under the new name stays`() {
        val old = listOf(Selection(uuid, "Основной профиль", "⚡ AUTO"))

        assertEquals(old, old.renamedFor(setOf("Основной профиль", "Основной сервер")))
        assertEquals(old, old.renamedFor(setOf("Proxy", "⚡ Auto")))

        val both = old + Selection(uuid, "Основной сервер", "DE")
        assertEquals(both, both.renamedFor(renamed))
    }
}
