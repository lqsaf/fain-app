package cc.liqs.fain.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.liqs.fain.data.NewsRepository
import cc.liqs.fain.data.local.BookmarksRepository
import cc.liqs.fain.data.local.NewsCacheRepository
import cc.liqs.fain.data.local.ReadIdsRepository
import cc.liqs.fain.data.model.CachedFeed
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.data.remote.NewsSource
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.ui.feed.FeedScreen
import cc.liqs.fain.ui.feed.FeedViewModel
import cc.liqs.fain.ui.theme.FainTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeedScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class MemoryCache(var stored: CachedFeed = CachedFeed()) : NewsCacheRepository {
        override fun load(): CachedFeed = stored
        override fun save(feed: CachedFeed) {
            stored = feed
        }
    }

    private fun newsItem(
        id: String,
        title: String = "Title $id",
        summary: String = "Summary $id",
        analysis: String? = null,
    ) = NewsItem(
        id = id,
        title = title,
        url = "https://example.com/$id",
        source = "Source",
        publishedAt = "2026-12-14T10:00:00.000Z",
        summary = summary,
        analysis = analysis,
    )

    private class MemoryReadIds : ReadIdsRepository {
        val ids = mutableMapOf<String, Long>()
        override fun load(now: Long): Map<String, Long> = ids
        override fun markRead(id: String, at: Long) {
            ids[id] = at
        }
    }

    private class MemoryBookmarks : BookmarksRepository {
        private var ids = emptySet<String>()
        override fun load(): Set<String> = ids
        override fun toggle(id: String): Set<String> {
            ids = if (id in ids) ids - id else ids + id
            return ids
        }
    }

    private fun setFeed(
        cachedItems: List<cc.liqs.fain.data.model.NewsItem> = emptyList(),
        onOpenSettings: () -> Unit = {},
    ): MemoryReadIds {
        val readIds = MemoryReadIds()
        val repository = NewsRepository(
            source = NewsSource { """{"updated_at":"2026-12-14T11:00:00.000Z","items":[]}""" },
            cache = MemoryCache(CachedFeed(updatedAt = "2026-12-14T11:00:00.000Z", items = cachedItems)),
            readIds = readIds,
        )
        val viewModel = FeedViewModel(repository, MemoryBookmarks())
        composeRule.setContent {
            FainTheme(settings = UserSettings(language = FainLanguage.RU)) {
                FeedScreen(
                    viewModel = viewModel,
                    settings = UserSettings(language = FainLanguage.RU),
                    onOpenSettings = onOpenSettings,
                )
            }
        }
        return readIds
    }

    @Test
    fun showsCachedItemTitleAndSummary() {
        setFeed(listOf(newsItem("id1", title = "Кэшированный заголовок", summary = "Кэшированное описание")))
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Кэшированный заголовок").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Кэшированный заголовок").assertIsDisplayed()
        composeRule.onNodeWithText("Кэшированное описание").assertIsDisplayed()
    }

    @Test
    fun clickingTitleExpandsAnalysis() {
        setFeed(listOf(newsItem("id1", title = "Новость", analysis = "Глубокий ИИ-анализ")))
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Новость").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Новость").performClick()
        composeRule.onNodeWithText("Глубокий ИИ-анализ").assertIsDisplayed()
    }

    @Test
    fun clickingDescriptionMarksItemReadAndShowsAllRead() {
        val readIds = setFeed(listOf(newsItem("id1", title = "Новость", summary = "Описание")))
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Описание").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Описание").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("все новости прочитаны").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("все новости прочитаны").assertIsDisplayed()
        assertTrue(readIds.ids.containsKey("id1"))
    }

    @Test
    fun emptyFeedShowsEmptyState() {
        setFeed()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("нет свежих новостей").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("нет свежих новостей").assertIsDisplayed()
    }

    @Test
    fun gearOpensSettings() {
        var opened = false
        setFeed(onOpenSettings = { opened = true })
        composeRule.onNodeWithContentDescription("Настройки").performClick()
        assertTrue(opened)
    }
}
