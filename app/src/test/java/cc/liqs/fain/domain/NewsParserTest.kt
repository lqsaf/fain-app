package cc.liqs.fain.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsParserTest {

    @Test
    fun parsesValidFeed() {
        val feed = NewsParser.parse(
            """
            {
              "updated_at": "2026-12-14T14:58:31.853Z",
              "sources": ["OpenAI", "TechCrunch AI"],
              "items": [
                {"id": "fain_1", "title": "T1", "url": "https://a/1", "source": "OpenAI",
                 "publishedAt": "2026-12-14T10:00:00.000Z", "summary": "S1",
                 "title_ru": "Т1", "analysis": "Анализ", "lang": "en"}
              ]
            }
            """.trimIndent()
        )

        assertEquals("2026-12-14T14:58:31.853Z", feed.updatedAt)
        assertEquals(listOf("OpenAI", "TechCrunch AI"), feed.sources)
        assertEquals(1, feed.items.size)
        val item = feed.items.first()
        assertEquals("fain_1", item.id)
        assertEquals("Т1", item.displayTitle)
        assertEquals("Анализ", item.analysis)
    }

    @Test
    fun skipsInvalidItemsButKeepsValidOnes() {
        val feed = NewsParser.parse(
            """
            {"items": [
              {"id": "ok", "title": "T", "url": "https://a", "source": "S",
               "publishedAt": "2026-12-14T10:00:00.000Z", "summary": "S"},
              {"id": "no-url", "title": "T", "source": "S",
               "publishedAt": "2026-12-14T10:00:00.000Z", "summary": "S"},
              {"title": "no-id", "url": "https://a", "source": "S",
               "publishedAt": "2026-12-14T10:00:00.000Z", "summary": "S"}
            ]}
            """.trimIndent()
        )
        assertEquals(listOf("ok"), feed.items.map { it.id })
    }

    @Test
    fun acceptsNumericIdLikeWebValidator() {
        val feed = NewsParser.parse(
            """{"items": [{"id": 42, "title": "T", "url": "https://a", "source": "S",
               "publishedAt": "2026-12-14T10:00:00.000Z", "summary": "S"}]}"""
        )
        assertEquals("42", feed.items.single().id)
    }

    @Test
    fun rejectsRootWithoutItemsArray() {
        assertThrows(NewsParser.FormatException::class.java) { NewsParser.parse("{}") }
        assertThrows(NewsParser.FormatException::class.java) { NewsParser.parse("""{"items": {}}""") }
        assertThrows(NewsParser.FormatException::class.java) { NewsParser.parse("[]") }
        assertThrows(NewsParser.FormatException::class.java) { NewsParser.parse("<html>oops</html>") }
    }

    @Test
    fun emptySeedIsValidEmptyFeed() {
        val feed = NewsParser.parse("""{"updated_at": null, "sources": [], "items": []}""")
        assertNull(feed.updatedAt)
        assertTrue(feed.items.isEmpty())
        assertTrue(feed.sources.isEmpty())
    }
}
