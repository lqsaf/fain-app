package cc.liqs.fain.domain

import cc.liqs.fain.newsItem
import org.junit.Assert.assertEquals
import org.junit.Test

class NewItemsTest {

    private val items = listOf(newsItem("a"), newsItem("b"), newsItem("c"))

    @Test
    fun returnsOnlyIdsMissingFromPreviousList() {
        assertEquals(
            listOf("b", "c"),
            newUnreadItems(previousIds = setOf("a"), next = items, readIds = emptyMap()).map { it.id },
        )
    }

    @Test
    fun skipsAlreadyReadItems() {
        assertEquals(
            listOf("b"),
            newUnreadItems(previousIds = setOf("a"), next = items, readIds = mapOf("c" to 1L)).map { it.id },
        )
    }

    @Test
    fun nothingNewWhenAllKnown() {
        assertEquals(
            emptyList<Any>(),
            newUnreadItems(previousIds = setOf("a", "b", "c"), next = items, readIds = emptyMap()),
        )
    }
}
