package com.example.data

import com.example.BuildConfig
import com.example.domain.AppUpdateEvaluator
import com.example.domain.GitHubReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckOutcome {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data object Skipped : UpdateCheckOutcome
}

class GitHubUpdateRepository {
    suspend fun checkForUpdates(): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val remote = fetchLatestRelease() ?: return@withContext UpdateCheckOutcome.Skipped
        if (AppUpdateEvaluator.isNewer(remote.versionCode, BuildConfig.VERSION_CODE)) {
            UpdateCheckOutcome.UpdateAvailable(remote)
        } else {
            UpdateCheckOutcome.UpToDate
        }
    }

    private fun fetchLatestRelease(): GitHubReleaseInfo? {
        return runCatching {
            val url = URL(AppUpdateEvaluator.LATEST_RELEASE_API_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                useCaches = false
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Kurier-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return null
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                AppUpdateEvaluator.parseReleaseJson(body)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

}
