package ru.mesh.foss.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseFeedTest {

    @Test
    fun `newer patch wins`() {
        assertTrue(ReleaseFeed.compare("v2.6.1", "2.6.0") > 0)
        assertTrue(ReleaseFeed.compare("2.6.0", "v2.6.1") < 0)
        assertEquals(0, ReleaseFeed.compare("v2.6.0", "2.6.0"))
    }

    @Test
    fun `minor and major compare numerically`() {
        assertTrue(ReleaseFeed.compare("v2.10.0", "2.9.9") > 0)
        assertTrue(ReleaseFeed.compare("v3.0.0", "2.99.99") > 0)
        assertTrue(ReleaseFeed.compare("v2.5.2", "2.5.10") < 0)
    }

    @Test
    fun `stable release beats its prerelease`() {
        assertTrue(ReleaseFeed.compare("v2.6.0", "2.6.0-rc1") > 0)
        assertTrue(ReleaseFeed.compare("2.6.0-rc1", "v2.6.0") < 0)
        assertTrue(ReleaseFeed.compare("v2.6.0-beta", "2.6.0-alpha") > 0)
    }

    @Test
    fun `missing segments count as zero`() {
        assertEquals(0, ReleaseFeed.compare("v2.6", "2.6.0"))
        assertTrue(ReleaseFeed.compare("v2.6.1", "2.6") > 0)
    }

    @Test
    fun `debug suffix and build metadata are ignored`() {
        assertEquals(0, ReleaseFeed.compare("v2.6.0-debug", "2.6.0"))
        assertEquals(0, ReleaseFeed.compare("v2.6.0+42", "2.6.0"))
        assertTrue(ReleaseFeed.compare("v2.6.1", "2.6.0-debug") > 0)
    }

    @Test
    fun `branch builds are recognised by target and tag`() {
        assertTrue(ReleaseFeed.isBranchBuild(GitHubRelease(tagName = "linux-nightly", targetCommitish = "linux")))
        assertTrue(ReleaseFeed.isBranchBuild(GitHubRelease(tagName = "v9.9.9", targetCommitish = "linux")))
        assertTrue(ReleaseFeed.isBranchBuild(GitHubRelease(tagName = "linux-v2.6.0", targetCommitish = "main")))
        assertTrue(!ReleaseFeed.isBranchBuild(GitHubRelease(tagName = "v2.6.0", targetCommitish = "main")))
    }

    @Test
    fun `latest branch build wins by publication date`() {
        val older = GitHubRelease(tagName = "linux-nightly", targetCommitish = "linux", publishedAt = "2026-11-01T10:00:00Z")
        val newer = GitHubRelease(tagName = "linux-nightly", targetCommitish = "linux", publishedAt = "2026-11-29T10:00:00Z")
        val stable = GitHubRelease(tagName = "v2.6.0", targetCommitish = "main", publishedAt = "2026-11-30T10:00:00Z")
        assertEquals(newer, ReleaseFeed.latestBranch(listOf(older, stable, newer)))
        assertEquals(null, ReleaseFeed.latestBranch(listOf(stable)))
    }
}
