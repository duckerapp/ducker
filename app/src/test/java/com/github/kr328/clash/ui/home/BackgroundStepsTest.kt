package com.github.kr328.clash.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackgroundStepsTest {
    @Test
    fun splitsLatinAndChineseSentences() {
        assertEquals(listOf("Open A.", "Then B."), sentences("Open A. Then B."))
        assertEquals(listOf("打开电池。", "然后锁定。"), sentences("打开电池。然后锁定。"))
    }

    @Test
    fun boldsQuotedMenuNamesWithoutQuotes() {
        val text = stepText("Откройте «Батарея» и “Autostart”.", Color.Black)
        assertEquals("Откройте Батарея и Autostart.", text.text)
        assertEquals(listOf("Батарея", "Autostart"), text.spanStyles.map { text.text.substring(it.start, it.end) })
        assertTrue(text.spanStyles.all { it.item.fontWeight == FontWeight.SemiBold })
    }

    @Test
    fun boldsMarkedMenuNames() {
        val text = stepText("Откройте **Батарея** (также **Автозапуск**).", Color.Black)
        assertEquals("Откройте Батарея (также Автозапуск).", text.text)
        assertEquals(2, text.spanStyles.size)
    }

    /** The written English and Russian steps: two or three per phone, at most two menu names each, marks closed. */
    @Test
    fun writtenStepsAreShort() {
        listOf("values", "values-ru").forEach { dir ->
            val arrays = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(File("src/main/res/$dir/background_steps.xml")).getElementsByTagName("string-array")
            assertEquals(11, arrays.length, dir)
            for (i in 0 until arrays.length) {
                val array = arrays.item(i)
                val name = array.attributes.getNamedItem("name").nodeValue
                val items = (0 until array.childNodes.length).map { array.childNodes.item(it) }
                    .filter { it.nodeName == "item" }.map { it.textContent }
                assertTrue(items.size in 2..3, "$dir/$name: ${items.size} steps")
                items.forEach { step ->
                    val marks = Regex("""\*\*""").findAll(step).count()
                    assertTrue(marks % 2 == 0 && marks / 2 <= 2, "$dir/$name: $step")
                    assertTrue(step.count { it == '«' } == 0, "$dir/$name: quotes would add a bold name: $step")
                }
            }
        }
    }

    /** Every shipped translation must split into a short list of steps, or the Air sheet shows one long block. */
    @Test
    fun everyTranslationSplitsIntoSteps() {
        val res = File("src/main/res")
        val files = res.listFiles { dir -> dir.name.startsWith("values") }.orEmpty()
            .map { File(it, "strings.xml") }.filter { it.exists() }
        var checked = 0

        files.forEach { file ->
            val strings = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
            for (i in 0 until strings.length) {
                val node = strings.item(i)
                val name = node.attributes.getNamedItem("name").nodeValue
                if (!name.startsWith("background_steps_") && name != "background_sheet_text") continue

                val count = sentences(node.textContent.replace("\\'", "'")).size
                assertTrue(count in 2..4, "${file.parentFile.name}/$name: $count steps")
                checked++
            }
        }
        assertTrue(checked >= 11 * 12, "checked $checked strings")
    }
}
