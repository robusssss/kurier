package com.example.domain

import org.json.JSONObject

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val publishedAt: String,
    val body: String,
)

object AppUpdateEvaluator {

    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/robusssss/kurier/releases/latest"
    const val LATEST_APK_DOWNLOAD_URL =
        "https://github.com/robusssss/kurier/releases/latest/download/kurier.apk"

    fun parseReleaseJson(jsonString: String): GitHubReleaseInfo? {
        if (jsonString.isBlank()) return null
        return runCatching {
            val json = JSONObject(jsonString)
            val publishedAt = json.optString("published_at", "").trim()
            if (publishedAt.isEmpty()) return null
            val tagName = json.optString("tag_name", "").trim()
            val name = json.optString("name", "").trim()
            val body = json.optString("body", "").trim()
            GitHubReleaseInfo(
                tagName = tagName,
                title = name.ifEmpty { tagName },
                publishedAt = publishedAt,
                body = body,
            )
        }.getOrNull()
    }

    /**
     * Determines whether the remote release differs from the stored release metadata
     * (`published_at` or `body`), or represents a newer version tag when no baseline
     * has been recorded yet.
     */
    fun shouldPromptUpdate(
        remote: GitHubReleaseInfo,
        savedPublishedAt: String?,
        savedBody: String?,
        currentVersionName: String,
    ): Boolean {
        if (savedPublishedAt == null && savedBody == null) {
            return isTagNewerThan(remote.tagName, currentVersionName)
        }
        return remote.publishedAt != savedPublishedAt || remote.body != savedBody
    }

    fun isTagNewerThan(remoteTag: String, currentVersionName: String): Boolean {
        val remoteParts = extractVersionParts(remoteTag)
        val localParts = extractVersionParts(currentVersionName)
        if (remoteParts.isEmpty() || localParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun extractVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val numericPrefix = Regex("""^\d+(?:\.\d+)*""").find(cleaned)?.value ?: return emptyList()
        return numericPrefix.split('.').mapNotNull { it.toIntOrNull() }
    }
}
