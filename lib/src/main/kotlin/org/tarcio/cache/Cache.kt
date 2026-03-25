package org.tarcio.cache

import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class CacheItem(
    val value: String,
    val expiration: Long
)

interface Ticker {
    fun start(onTick: () -> Unit)
    fun stop()
}

class RealTicker(private val interval: Duration) : Ticker {
    private var timer: java.util.Timer? = null

    override fun start(onTick: () -> Unit) {
        val intervalMs = interval.inWholeMilliseconds
        timer = java.util.Timer(true).apply {
            scheduleAtFixedRate(object : java.util.TimerTask() {
                override fun run() = onTick()
            }, intervalMs, intervalMs)
        }
    }

    override fun stop() {
        timer?.cancel()
    }
}

class Cache {
    private val data = mutableMapOf<String, CacheItem>()
    private val lock = ReentrantReadWriteLock()

    fun set(key: String, value: String, ttl: Duration) {
        lock.write {
            data[key] = CacheItem(
                value = value,
                expiration = System.nanoTime() + ttl.inWholeNanoseconds
            )
        }
    }

    fun get(key: String): String? {
        val item = lock.read { data[key] } ?: return null
        if (System.nanoTime() > item.expiration) {
            deleteEntry(key)
            return null
        }
        return item.value
    }

    fun delete(key: String): String? {
        val item = lock.read { data[key] } ?: return null
        deleteEntry(key)
        return item.value
    }

    fun startCleanup(ticker: Ticker = RealTicker(5.seconds)) {
        ticker.start {
            lock.write {
                val now = System.nanoTime()
                data.entries.removeIf { (_, item) -> now > item.expiration }
            }
        }
    }

    private fun deleteEntry(key: String) {
        lock.write {
            data.remove(key)
        }
    }
}

fun newCache(): Cache = Cache().also { it.startCleanup() }
