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
    fun boldsMarkedMenuNames() {
        val text = stepText("Откройте **Батарея** (также **Автозапуск**).", Color.Black)
        assertEquals("Откройте Батарея (также Автозапуск).", text.text)
        assertEquals(listOf("Батарея", "Автозапуск"), text.spanStyles.map { text.text.substring(it.start, it.end) })
        assertTrue(text.spanStyles.all { it.item.fontWeight == FontWeight.SemiBold })
    }

    /** The written steps of every language: two to four per phone (D-604 amendment), at most two menu names each, marks closed. */
    @Test
    fun writtenStepsAreShort() {
        val dirs = File("src/main/res").listFiles { dir -> File(dir, "strings.xml").exists() && dir.name.startsWith("values") }
            .orEmpty().map { it.name }.filter { "television" !in it && it != "values-night" }
        assertEquals(11, dirs.size, dirs.toString())
        dirs.forEach { dir ->
            val arrays = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(File("src/main/res/$dir/background_steps.xml")).getElementsByTagName("string-array")
            assertEquals(11, arrays.length, dir)
            for (i in 0 until arrays.length) {
                val array = arrays.item(i)
                val name = array.attributes.getNamedItem("name").nodeValue
                val items = (0 until array.childNodes.length).map { array.childNodes.item(it) }
                    .filter { it.nodeName == "item" }.map { it.textContent }
                assertTrue(items.size in 2..4, "$dir/$name: ${items.size} steps")
                items.forEach { step ->
                    val marks = Regex("""\*\*""").findAll(step).count()
                    assertTrue(marks % 2 == 0 && marks / 2 <= 2, "$dir/$name: $step")
                }
            }
        }
    }

    /** The Allow sheet shows the first sentence as its reason and the rest on a plate, in every language. */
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
                if (name != "background_sheet_text") continue

                val count = sentences(node.textContent.replace("\\'", "'")).size
                assertTrue(count in 2..4, "${file.parentFile.name}/$name: $count steps")
                checked++
            }
        }
        assertEquals(11, checked)
    }
}
