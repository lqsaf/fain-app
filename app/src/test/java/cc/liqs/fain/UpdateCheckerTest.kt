package cc.liqs.fain

import cc.liqs.fain.ui.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun testIsNewerVersion_newerMajorMinorPatch() {
        assertTrue(UpdateChecker.isNewerVersion("0.4", "v0.5"))
        assertTrue(UpdateChecker.isNewerVersion("0.4", "0.5"))
        assertTrue(UpdateChecker.isNewerVersion("0.4.0", "v0.4.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.0", "v2.0.0"))
        assertTrue(UpdateChecker.isNewerVersion("0.4", "v1.0"))
    }

    @Test
    fun testIsNewerVersion_sameOrOlderVersion() {
        assertFalse(UpdateChecker.isNewerVersion("0.4", "v0.4"))
        assertFalse(UpdateChecker.isNewerVersion("0.4", "0.4.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.5", "v0.4"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.3", "v1.2.3"))
    }

    @Test
    fun testIsNewerVersion_withSuffixes() {
        assertTrue(UpdateChecker.isNewerVersion("0.4", "v0.5-beta"))
        assertFalse(UpdateChecker.isNewerVersion("0.5", "v0.5-alpha"))
    }

    @Test
    fun testExtractChangelog_betweenMarkers() {
        val body = """
            <div align="center">logo</div>

            [![virustotal check](https://img.shields.io/badge/vt)](https://www.virustotal.com/gui/file/abc)

            ## Что изменилось в v0.5.2

            <!-- changelog:start -->
            ### Новое

            - Первый пункт
            - Второй пункт
            <!-- changelog:end -->
        """.trimIndent()

        assertEquals(
            "### Новое\n\n- Первый пункт\n- Второй пункт",
            UpdateChecker.extractChangelog(body)
        )
    }

    @Test
    fun testExtractChangelog_headingWithoutMarkers() {
        val body = """
            Шапка релиза

            ## Что изменилось в v0.4

            - Пункт один

            ## Совместимость

            Этот хвост не должен попасть в список изменений
        """.trimIndent()

        assertEquals("- Пункт один", UpdateChecker.extractChangelog(body))
    }

    @Test
    fun testExtractChangelogFromRenderedHtml_atomFallback() {
        val html = """
            <div align="center"><img src="logo.svg" alt="fain logo"></div>
            <p><a href="https://www.virustotal.com/gui/file/abc"><img src="badge"></a></p>
            <h2>Что изменилось в v1.3.1</h2>
            <h3>Исправления</h3>
            <ul>
            <li>Ползунок больше не сбрасывает палец</li>
            <li>Уведомления о новых новостях</li>
            </ul>
            <h2>Совместимость</h2>
            <p>Этот хвост не должен попасть в список изменений</p>
        """.trimIndent()

        assertEquals(
            "Исправления\n- Ползунок больше не сбрасывает палец\n- Уведомления о новых новостях",
            UpdateChecker.extractChangelogFromRenderedHtml(html)
        )
    }

    @Test
    fun testExtractChangelogFromRenderedHtml_unescapesEntities() {
        val html = "<h2>Что изменилось</h2><p>AT&amp;T и &quot;кавычки&quot;</p>"
        assertEquals("AT&T и \"кавычки\"", UpdateChecker.extractChangelogFromRenderedHtml(html))
    }

    @Test
    fun testExtractChangelogFromRenderedHtml_withoutSectionReturnsNull() {
        assertNull(UpdateChecker.extractChangelogFromRenderedHtml("<div>только шапка</div>"))
        assertNull(UpdateChecker.extractChangelogFromRenderedHtml(""))
    }

    @Test
    fun testExtractChangelog_noChangelogSectionReturnsNull() {
        val body = """
            <div align="center">logo</div>

            [![virustotal check](https://img.shields.io/badge/vt)](https://www.virustotal.com/gui/file/abc)
        """.trimIndent()

        assertNull(UpdateChecker.extractChangelog(body))
        assertNull(UpdateChecker.extractChangelog(""))
    }
}
