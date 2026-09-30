package com.r3.ncr.api.config

import com.github.benmanes.caffeine.cache.Caffeine
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.caffeine.CaffeineCache
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.beans.factory.SmartInitializingSingleton
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import java.util.concurrent.TimeUnit


@Configuration
@EnableCaching
open class CacheConfig {

    @Bean(name = ["customerCacheManager"])
    open fun customerCacheManager(): CacheManager {
        return createCacheManager(
            cacheNames = listOf("customers"),
            maximumSize = 20_000,
            expiryMinutes = 30
        )
    }

    @Bean(name = ["assetCacheManager"])
    @Primary
    open fun assetCacheManager(): CacheManager {
        return createCacheManager(
            cacheNames = listOf("assets", "assetsByItemInstance"),
            maximumSize = 50_000,
            expiryMinutes = 15
        )
    }

    @Bean(name = ["siteCacheManager"])
    open fun siteCacheManager(): CacheManager {
        return createCacheManager(
            cacheNames = listOf("sites"),
            maximumSize = 20_000,
            expiryMinutes = 30
        )
    }

    @Bean
    open fun cacheMetricsInitializer(
        meterRegistry: MeterRegistry,
        @Qualifier("assetCacheManager") assetCacheManager: CacheManager,
        @Qualifier("customerCacheManager") customerCacheManager: CacheManager,
        @Qualifier("siteCacheManager") siteCacheManager: CacheManager
    ): SmartInitializingSingleton {
        return SmartInitializingSingleton {
            registerEstimatedSizeGauges(meterRegistry, assetCacheManager)
            registerEstimatedSizeGauges(meterRegistry, customerCacheManager)
            registerEstimatedSizeGauges(meterRegistry, siteCacheManager)
        }
    }

    private fun createCacheManager(
        cacheNames: List<String>,
        maximumSize: Long,
        expiryMinutes: Long
    ): CacheManager {
        val cacheManager = CaffeineCacheManager()
        cacheManager.setCacheNames(cacheNames)
        cacheManager.setCaffeine(
            Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .expireAfterWrite(expiryMinutes, TimeUnit.MINUTES)
                .recordStats()
        )
        return cacheManager
    }

    private fun registerEstimatedSizeGauges(meterRegistry: MeterRegistry, cacheManager: CacheManager) {
        cacheManager.cacheNames.forEach { cacheName ->
            val cache = cacheManager.getCache(cacheName) as? CaffeineCache ?: return@forEach
            Gauge.builder("cache.estimated.size") {
                cache.nativeCache.estimatedSize().toDouble()
            }.tag("cache", cacheName)
                .register(meterRegistry)
        }
    }

}