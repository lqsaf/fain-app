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
    fun testExtractChangelog_noChangelogSectionReturnsNull() {
        val body = """
            <div align="center">logo</div>

            [![virustotal check](https://img.shields.io/badge/vt)](https://www.virustotal.com/gui/file/abc)
        """.trimIndent()

        assertNull(UpdateChecker.extractChangelog(body))
        assertNull(UpdateChecker.extractChangelog(""))
    }
}
