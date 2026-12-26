package io.github.mangi.eta.ui.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the English default `values/` tree against regressions to untranslated Chinese text. */
class EnglishDefaultResourcesGuardTest {
    @Test
    fun defaultResourcesContainNoChinese() {
        val candidates = listOf(File("src/main/res/values"), File("app/src/main/res/values"))
        val dir = candidates.firstOrNull { it.isDirectory }
        assertTrue("Default values resources directory not found", dir != null)
        val cjk = Regex("[\\u4e00-\\u9fff]")
        val offenders = dir!!.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
            .orEmpty()
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (cjk.containsMatchIn(line)) "${file.name}:${index + 1}: $line" else null
                }
            }
        assertTrue("Default English resources contain Chinese:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }
}
