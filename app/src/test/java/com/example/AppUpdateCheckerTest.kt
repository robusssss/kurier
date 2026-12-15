package com.example

import com.example.domain.AppUpdateEvaluator as Updates
import org.junit.Assert.*
import org.junit.Test

class AppUpdateCheckerTest {
    @Test fun onlyNewerBuildPrompts() {
        assertTrue(Updates.isNewer(11, 10))
        assertFalse(Updates.isNewer(11, 11))
        assertFalse(Updates.isNewer(10, 11))
    }

    @Test fun fixedTagUsesNumberFromReleaseTitle() {
        assertEquals(10, Updates.buildNumber("Kuriér Denník 1.10"))
        assertNull(Updates.buildNumber("latest"))
        assertNull(Updates.buildNumber("Kuriér Denník 1.2147483647"))
        assertNull(Updates.buildNumber("Kuriér Denník 1.10 beta"))
    }
}
