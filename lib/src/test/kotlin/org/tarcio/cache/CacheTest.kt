package org.tarcio.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MockTicker : Ticker {
    private var callback: (() -> Unit)? = null

    override fun start(onTick: () -> Unit) { callback = onTick }
    override fun stop() { callback = null }
    fun tick() { callback?.invoke() }
}

class CacheTest {

    @Test
    fun `set - stores a key that can be retrieved`() {
        val cache = Cache()
        cache.set("key", "value", 1.minutes)
        assertEquals("value", cache.get("key"))
    }

    @Test
    fun `set - overwrites an existing key`() {
        val cache = Cache()
        cache.set("key", "first", 1.minutes)
        cache.set("key", "second", 1.minutes)
        assertEquals("second", cache.get("key"))
    }

    @Test
    fun `get - returns null for missing key`() {
        val cache = Cache()
        assertNull(cache.get("missing"))
    }

    @Test
    fun `get - returns null for expired key`() {
        val cache = Cache()
        cache.set("key", "value", -1.seconds)
        assertNull(cache.get("key"))
    }

    @Test
    fun `delete - returns value and removes key`() {
        val cache = Cache()
        cache.set("key", "value", 1.minutes)
        assertEquals("value", cache.delete("key"))
        assertNull(cache.get("key"))
    }

    @Test
    fun `delete - returns null for non-existent key`() {
        val cache = Cache()
        assertNull(cache.delete("missing"))
    }

    @Test
    fun `cleanup - removes expired items on tick`() {
        val cache = Cache()
        cache.set("expired", "value", -1.seconds)
        val ticker = MockTicker()
        cache.startCleanup(ticker)
        ticker.tick()
        assertNull(cache.get("expired"))
    }

    @Test
    fun `cleanup - keeps non-expired items on tick`() {
        val cache = Cache()
        cache.set("valid", "value", 1.minutes)
        val ticker = MockTicker()
        cache.startCleanup(ticker)
        ticker.tick()
        assertEquals("value", cache.get("valid"))
    }
}
