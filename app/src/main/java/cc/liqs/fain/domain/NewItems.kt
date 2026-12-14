package cc.liqs.fain.domain

import cc.liqs.fain.data.model.NewsItem

/**
 * Новые непрочитанные новости для уведомлений: id не было в предыдущем
 * списке и новость ещё не прочитана. Порядок исходной ленты сохраняется.
 */
fun newUnreadItems(
    previousIds: Set<String>,
    next: List<NewsItem>,
    readIds: Map<String, Long>,
): List<NewsItem> = next.filter { it.id !in previousIds && !readIds.containsKey(it.id) }
