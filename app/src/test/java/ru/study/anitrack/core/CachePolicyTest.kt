package ru.study.anitrack.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CachePolicyTest {

    @Test
    fun `missing timestamp is treated as expired`() {
        assertTrue(
            CachePolicy.isExpired(updatedAt = null, now = 1_000L, ttlMillis = 500L)
        )
    }

    @Test
    fun `fresh cache is not expired`() {
        assertFalse(
            CachePolicy.isExpired(updatedAt = 1_000L, now = 1_400L, ttlMillis = 500L)
        )
    }

    @Test
    fun `cache older than ttl is expired`() {
        assertTrue(
            CachePolicy.isExpired(updatedAt = 1_000L, now = 1_600L, ttlMillis = 500L)
        )
    }
}
