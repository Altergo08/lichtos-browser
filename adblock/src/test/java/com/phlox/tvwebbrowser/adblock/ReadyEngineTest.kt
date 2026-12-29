package com.phlox.tvwebbrowser.adblock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Собирает фильтр рекламы, который вкладывается в программу: `-PadblockLists=<папка>` со списками и
 * `-PadblockReady=<файл>`, куда его положить. Без них пропускается. Зовёт его `browser/lists.sh`.
 */
class ReadyEngineTest {
    @Test
    fun build() {
        val lists = System.getProperty("adblock.lists")?.let(::File)
        val target = System.getProperty("adblock.ready")?.let(::File)
        assumeTrue("no lists or no target", lists != null && target != null)
        val compiler = FilterCompiler()
        for (name in listOf("easylist", "easyprivacy", "ruadlist")) {
            File(lists, "$name.txt").bufferedReader().useLines { compiler.addList(it) }
        }
        target!!.parentFile.mkdirs()
        compiler.build(TestPsl.psl).writeTo(target)
        val ready = FilterEngine.load(target, TestPsl.psl)
        assertTrue("${ready.filterCount}", ready.filterCount > 50_000)
        assertEquals(MatchResult.BLOCK, ready.match("https://securepubads.g.doubleclick.net/tag/js/gpt.js",
            "securepubads.g.doubleclick.net", "https://sinoptik.ua/", "sinoptik.ua", ResourceType.SCRIPT))
        println("ready: ${ready.filterCount} filters, ${target.length() / 1024} KB")
    }
}
