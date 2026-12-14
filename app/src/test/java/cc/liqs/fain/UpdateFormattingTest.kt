package cc.liqs.fain

import cc.liqs.fain.ui.cleanReleaseNotes
import cc.liqs.fain.ui.formatFileSize
import cc.liqs.fain.ui.formatProgressBar
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateFormattingTest {

    @Test
    fun testFormatFileSize_nonPositiveIsEmpty() {
        assertEquals("", formatFileSize(0))
        assertEquals("", formatFileSize(-1024))
    }

    @Test
    fun testFormatFileSize_kilobytesBelowOneMb() {
        assertEquals("0.5 KB", formatFileSize(512))
        assertEquals("1.0 KB", formatFileSize(1024))
        assertEquals("512.0 KB", formatFileSize(512 * 1024))
    }

    @Test
    fun testFormatFileSize_megabytesAtOneMbAndAbove() {
        assertEquals("1.0 MB", formatFileSize(1024 * 1024))
        assertEquals("2.0 MB", formatFileSize(2 * 1024 * 1024))
    }

    @Test
    fun testFormatProgressBar_emptyAndFull() {
        assertEquals("[" + " ".repeat(18) + "]", formatProgressBar(0f))
        assertEquals("[" + "=".repeat(17) + ">]", formatProgressBar(1f))
    }

    @Test
    fun testFormatProgressBar_halfAndClamping() {
        assertEquals("[" + "=".repeat(8) + ">" + " ".repeat(9) + "]", formatProgressBar(0.5f))
        assertEquals(formatProgressBar(1f), formatProgressBar(1.5f))
        assertEquals(formatProgressBar(0f), formatProgressBar(-0.5f))
    }

    @Test
    fun testCleanReleaseNotes_stripsHtmlTagsAndMarkdownHashes() {
        assertEquals(
            "Что нового\n- пункт важно",
            cleanReleaseNotes("### Что нового\n- пункт <b>важно</b>")
        )
    }

    @Test
    fun testCleanReleaseNotes_stripsBadgesImagesLinksBoldAndCode() {
        val notes = "[![virustotal check](https://img.shields.io/badge/vt)](https://www.virustotal.com/gui/file/abc)\n" +
            "![logo](https://example.com/logo.svg)\n" +
            "### Новое\n" +
            "- пункт с `код` и **жирным** и [ссылкой](https://example.com) внутри"

        assertEquals(
            "Новое\n- пункт с код и жирным и ссылкой внутри",
            cleanReleaseNotes(notes)
        )
    }

    @Test
    fun testCleanReleaseNotes_stripsHtmlComments() {
        assertEquals(
            "- пункт",
            cleanReleaseNotes("<!-- changelog:start -->\n- пункт\n<!-- changelog:end -->")
        )
    }
}
