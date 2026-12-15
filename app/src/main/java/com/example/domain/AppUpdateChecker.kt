package com.example.domain

import org.json.JSONObject

data class GitHubReleaseInfo(val title: String, val versionCode: Int, val body: String)

object AppUpdateEvaluator {
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/robusssss/kurier/releases/tags/latest"
    const val LATEST_APK_DOWNLOAD_URL =
        "https://github.com/robusssss/kurier/releases/download/latest/kurier.apk"

    fun isNewer(remote: Int, installed: Int) = remote > installed

    fun buildNumber(title: String): Int? =
        Regex("""Kuriér Denník 1\.([0-9]+)""").matchEntire(title)
            ?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..2099999999 }

    fun parseReleaseJson(jsonString: String): GitHubReleaseInfo? = runCatching {
        val json = JSONObject(jsonString)
        if (json.getString("tag_name") != "latest" || json.optBoolean("draft")) return null
        val build = buildNumber(json.getString("name")) ?: return null
        val assets = json.getJSONArray("assets")
        if ((0 until assets.length()).none {
                val asset = assets.getJSONObject(it)
                asset.optString("name") == "kurier.apk" && asset.optString("state") == "uploaded" &&
                    asset.optLong("size") > 0
            }) return null
        GitHubReleaseInfo("1.$build", build + 1, "Stiahnite APK a potvrďte inštaláciu v Androide.")
    }.getOrNull()
}
