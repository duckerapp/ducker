package com.github.kr328.clash.ui.features

import org.junit.Assert.assertEquals
import org.junit.Test

class AirConnectionsTest {
    private val telegram = ConnectionApp("tg", ConnectionApp.Kind.App, "Telegram")
    private val chrome = ConnectionApp("chrome", ConnectionApp.Kind.App, "Chrome")

    private fun row(id: String, app: ConnectionApp, start: Long, node: String) =
        ConnectionRow(id, app, site = "$id.example", port = 443, route = "", speed = 0, total = 10, start = start, node = node)

    private val rows = listOf(
        row("a", telegram, 3, "Frankfurt"),
        row("b", chrome, 2, "DIRECT"),
        row("c", telegram, 1, "Frankfurt"),
    )

    @Test
    fun groupsEachAppOnceWhereItsNewestStands() {
        val groups = rows.filtered(null, null).byApp()
        assertEquals(listOf("tg", "chrome"), groups.map { it.app.key })
        assertEquals(listOf("a", "c"), groups.first().rows.map { it.id })
        assertEquals(20L, groups.first().total)
    }

    @Test
    fun filtersByWhereTheConnectionWent() {
        assertEquals(listOf("a", "c"), rows.filtered(null, null, via = ConnectionVia.Vpn).map { it.id })
        assertEquals(listOf("b"), rows.filtered(null, null, via = ConnectionVia.Direct).map { it.id })
        assertEquals(3, rows.filtered(null, null, via = ConnectionVia.All).size)
    }
}
