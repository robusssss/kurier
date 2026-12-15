package com.example

import com.example.domain.AppUpdateEvaluator
import com.example.domain.GitHubReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun isTagNewerThan_comparesSemanticVersionsAccurately() {
        assertTrue(AppUpdateEvaluator.isTagNewerThan("v1.1", "1.0"))
        assertTrue(AppUpdateEvaluator.isTagNewerThan("1.2.0", "1.1.9"))
        assertFalse(AppUpdateEvaluator.isTagNewerThan("v1.0", "1.0"))
        assertFalse(AppUpdateEvaluator.isTagNewerThan("v1.0", "1.1"))
    }

    @Test
    fun shouldPromptUpdate_detectsChangedPublishedAtOrBody() {
        val baseline = GitHubReleaseInfo(
            tagName = "v1.1",
            title = "Verzia 1.1",
            publishedAt = "2026-12-14T10:00:00Z",
            body = "Opravy chýb",
        )

        // Same published_at and same body -> no prompt
        assertFalse(
            AppUpdateEvaluator.shouldPromptUpdate(
                remote = baseline,
                savedPublishedAt = "2026-12-14T10:00:00Z",
                savedBody = "Opravy chýb",
                currentVersionName = "1.1",
            ),
        )

        // Changed published_at -> prompt
        assertTrue(
            AppUpdateEvaluator.shouldPromptUpdate(
                remote = baseline.copy(publishedAt = "2026-12-15T10:00:00Z"),
                savedPublishedAt = "2026-12-14T10:00:00Z",
                savedBody = "Opravy chýb",
                currentVersionName = "1.1",
            ),
        )

        // Changed body -> prompt
        assertTrue(
            AppUpdateEvaluator.shouldPromptUpdate(
                remote = baseline.copy(body = "Nové funkcie"),
                savedPublishedAt = "2026-12-14T10:00:00Z",
                savedBody = "Opravy chýb",
                currentVersionName = "1.1",
            ),
        )
    }

    @Test
    fun shouldPromptUpdate_whenNoBaselineStored_usesTagComparison() {
        val newerRemote = GitHubReleaseInfo(
            tagName = "v1.2",
            title = "Verzia 1.2",
            publishedAt = "2026-12-14T10:00:00Z",
            body = "Nové vydanie",
        )
        assertTrue(
            AppUpdateEvaluator.shouldPromptUpdate(
                remote = newerRemote,
                savedPublishedAt = null,
                savedBody = null,
                currentVersionName = "1.0",
            ),
        )

        val sameRemote = newerRemote.copy(tagName = "v1.0")
        assertFalse(
            AppUpdateEvaluator.shouldPromptUpdate(
                remote = sameRemote,
                savedPublishedAt = null,
                savedBody = null,
                currentVersionName = "1.0",
            ),
        )
    }

    @Test
    fun constants_matchRequestedGitHubRepositoryAndDownloadUrl() {
        assertEquals(
            "https://api.github.com/repos/robusssss/kurier/releases/latest",
            AppUpdateEvaluator.LATEST_RELEASE_API_URL,
        )
        assertEquals(
            "https://github.com/robusssss/kurier/releases/latest/download/kurier.apk",
            AppUpdateEvaluator.LATEST_APK_DOWNLOAD_URL,
        )
    }
}
