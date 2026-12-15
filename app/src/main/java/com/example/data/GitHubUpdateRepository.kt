package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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

class GitHubUpdateRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("app_update_prefs", Context.MODE_PRIVATE)

    init {
        val savedVersionCode = prefs.getInt(KEY_APP_VERSION_CODE, -1)
        if (savedVersionCode != BuildConfig.VERSION_CODE) {
            // Reset stored baseline when a newly installed app version launches
            prefs.edit()
                .remove(KEY_PUBLISHED_AT)
                .remove(KEY_BODY)
                .putInt(KEY_APP_VERSION_CODE, BuildConfig.VERSION_CODE)
                .apply()
        }
    }

    suspend fun checkForUpdates(): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        if (!hasInternetConnection()) {
            return@withContext UpdateCheckOutcome.Skipped
        }

        val remote = fetchLatestRelease() ?: return@withContext UpdateCheckOutcome.Skipped
        val savedPublishedAt = prefs.getString(KEY_PUBLISHED_AT, null)
        val savedBody = prefs.getString(KEY_BODY, null)

        if (savedPublishedAt == null && savedBody == null) {
            val isNewerTag = AppUpdateEvaluator.isTagNewerThan(
                remoteTag = remote.tagName,
                currentVersionName = BuildConfig.VERSION_NAME,
            )
            if (isNewerTag) {
                return@withContext UpdateCheckOutcome.UpdateAvailable(remote)
            } else {
                saveBaseline(remote)
                return@withContext UpdateCheckOutcome.UpToDate
            }
        }

        val hasChanged = AppUpdateEvaluator.shouldPromptUpdate(
            remote = remote,
            savedPublishedAt = savedPublishedAt,
            savedBody = savedBody,
            currentVersionName = BuildConfig.VERSION_NAME,
        )
        if (hasChanged) {
            UpdateCheckOutcome.UpdateAvailable(remote)
        } else {
            UpdateCheckOutcome.UpToDate
        }
    }

    fun markReleaseSeen(release: GitHubReleaseInfo) {
        saveBaseline(release)
    }

    private fun saveBaseline(release: GitHubReleaseInfo) {
        prefs.edit()
            .putString(KEY_PUBLISHED_AT, release.publishedAt)
            .putString(KEY_BODY, release.body)
            .putInt(KEY_APP_VERSION_CODE, BuildConfig.VERSION_CODE)
            .apply()
    }

    private fun hasInternetConnection(): Boolean {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun fetchLatestRelease(): GitHubReleaseInfo? {
        return runCatching {
            val url = URL(AppUpdateEvaluator.LATEST_RELEASE_API_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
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

    companion object {
        private const val KEY_PUBLISHED_AT = "saved_published_at"
        private const val KEY_BODY = "saved_body"
        private const val KEY_APP_VERSION_CODE = "saved_app_version_code"
    }
}
