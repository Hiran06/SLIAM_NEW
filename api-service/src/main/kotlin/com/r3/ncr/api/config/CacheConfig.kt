package com.r3.ncr.api.config

import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.concurrent.ConcurrentMapCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary


@Configuration
@EnableCaching
open class CacheConfig {

    @Bean(name = ["customerCacheManager"])
    open fun customerCacheManager(): CacheManager? {
        return ConcurrentMapCacheManager("customers")
    }

    @Bean(name = ["assetCacheManager"])
    @Primary
    open fun assetCacheManager(): CacheManager? {
        return ConcurrentMapCacheManager("assets", "assetsByItemInstance")
    }

    @Bean(name = ["siteCacheManager"])
    open fun siteCacheManager(): CacheManager? {
        return ConcurrentMapCacheManager("sites")
    }

}