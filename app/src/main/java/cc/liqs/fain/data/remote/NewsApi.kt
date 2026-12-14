package cc.liqs.fain.data.remote

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Источник сырого news.json. Бросает исключение при сетевой/HTTP-ошибке. */
fun interface NewsSource {
    suspend fun fetch(): String
}

class HttpNewsApi(
    private val url: String = DEFAULT_NEWS_URL,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : NewsSource {

    override suspend fun fetch(): String = withContext(dispatcher) {
        var currentUrl = URL(url)
        var redirects = 0
        var connection: HttpURLConnection? = null
        try {
            while (redirects <= MAX_REDIRECTS) {
                connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "FainApp")
                }
                when (val code = connection.responseCode) {
                    in 300..399 -> {
                        val location = connection.getHeaderField("Location")
                        connection.disconnect()
                        connection = null
                        if (location.isNullOrBlank()) throw IOException("HTTP $code без Location")
                        currentUrl = URL(currentUrl, location)
                        redirects++
                    }
                    HttpURLConnection.HTTP_OK -> {
                        return@withContext connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }
                    else -> throw IOException("HTTP $code")
                }
            }
            throw IOException("Слишком много редиректов")
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val DEFAULT_NEWS_URL = "https://free-autonomy-harness.github.io/fain/data/news.json"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 5
    }
}
