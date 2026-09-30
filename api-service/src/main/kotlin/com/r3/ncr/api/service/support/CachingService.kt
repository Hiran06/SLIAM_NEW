package com.r3.ncr.api.service.support

import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.cache.CacheManager
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.util.*
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.function.Consumer

interface CachingService {

    fun refreshCustomerCache()
    fun refreshCustomerSiteCache()
    fun refreshCustomerAssetClassServiceCache()
    fun getCustomerCache(customerNbr: String): CustomerCacheRecord?
    fun getCustomerSiteCache(customerNbr: String): List<CustomerSiteCacheRecord>?
    fun getCustomerAssetClassServiceCache(customerNbr: String): Map<String, AssetClassServiceCacheRecord>?
    fun getCustomerAssetClassAllServiceCache(customerNbr: String): Map<String, List<AssetClassServiceCacheRecord>>?
    fun getCustomerAssetClassProductIdAllServiceCache(customerNbr: String): Map<String, List<AssetClassServiceCacheRecord>>?
    fun purgeCustomerCache()
    fun purgeCustomerSiteCache()
    fun purgeCustomerAssetClassServiceCache()
    fun purgeCacheScope(
        purgeCustomers: Boolean = false,
        purgeSites: Boolean = false,
        purgeAssetClassService: Boolean = false,
        purgeAssets: Boolean = false
    )
    fun evictCustomer(customerNbr: String)
    fun evictSite(siteNbr: String)
    fun evictAsset(itemInstance: String)
    fun purgeAllCache()

}

@Service
class CachingServiceImpl(
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val cacheManager: CacheManager,
    @Qualifier("customerCacheManager") private val  customerCacheManager: CacheManager,
    @Qualifier("siteCacheManager") private val  siteCacheManager: CacheManager

) : CachingService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(CachingServiceImpl::class.java)
    }


    private val customerCacheMap: MutableMap<String, CustomerCacheRecord> = HashMap()
    private val customerSiteCacheMap: MutableMap<String, List<CustomerSiteCacheRecord>?> = HashMap()
    private val customerAssetClassServiceCacheMap: MutableMap<String, Map<String, AssetClassServiceCacheRecord>?> =
        mutableMapOf()

    private val customerAssetClassAllServiceCacheMap: MutableMap<String, Map<String, List<AssetClassServiceCacheRecord>>?> =
        mutableMapOf()

    private val customerAssetClassProductIdAllServiceCacheMap: MutableMap<String, Map<String, List<AssetClassServiceCacheRecord>>?> =
        mutableMapOf()

    private var isCustomerCacheBuild = false
    private var isCustomerSiteCacheBuild = false
    private var isCustomerAssetClassServiceCacheBuild = false
    override fun refreshCustomerCache() {
        val customerList = customerRepository.findAll()
        customerCacheMap.clear()
        customerCacheMap.putAll(customerList.associate {
            it.customerNbr!! to CustomerCacheRecord(
                it.id!!,
                it.customerName!!,
                it.customerNbr
            )
        })
        isCustomerCacheBuild = true
    }

    override fun refreshCustomerSiteCache() {
        val customerList = customerRepository.findAll()
        customerSiteCacheMap.clear()
        customerList.forEach { customer ->
            customerSiteCacheMap[customer.customerNbr!!] = null  //Initialize Lazily to reduce memory usage
        }
        isCustomerSiteCacheBuild = true
    }

    override fun refreshCustomerAssetClassServiceCache() {
        val customerList = customerRepository.findAll()
        customerAssetClassServiceCacheMap.clear()
        customerAssetClassAllServiceCacheMap.clear()
        customerAssetClassProductIdAllServiceCacheMap.clear()
        customerList.forEach { customer ->
            customerAssetClassServiceCacheMap[customer.customerNbr!!] = null
            customerAssetClassAllServiceCacheMap[customer.customerNbr] = null
            customerAssetClassProductIdAllServiceCacheMap[customer.customerNbr] = null
        }
        isCustomerAssetClassServiceCacheBuild = true
    }

    override fun getCustomerCache(customerNbr: String): CustomerCacheRecord? {
        if (!isCustomerCacheBuild) {
            refreshCustomerCache()
        }
        return customerCacheMap[customerNbr]
    }

    override fun getCustomerSiteCache(customerNbr: String): List<CustomerSiteCacheRecord>? {
        if (!isCustomerSiteCacheBuild) {
            refreshCustomerSiteCache()
        }
        return if (customerSiteCacheMap.containsKey(customerNbr)) {
            if (customerSiteCacheMap[customerNbr] == null) {
                customerSiteCacheMap[customerNbr] = siteRepository.findByCustomerNbr(customerNbr).map {
                    CustomerSiteCacheRecord(
                        name = it.name,
                        siteNbr = it.ncrSiteId!!,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        siteStatusCode = it.accountSiteStatusCode,
                        addressLine1 = it.addressLine1,
                        city = it.city,
                        postalCode = it.postalCode
                    )
                }
            }
            customerSiteCacheMap[customerNbr]
        } else null
    }

    override fun getCustomerAssetClassServiceCache(customerNbr: String): Map<String, AssetClassServiceCacheRecord>? {
        if (!isCustomerAssetClassServiceCacheBuild) {
            refreshCustomerAssetClassServiceCache()
        }
        return if (customerAssetClassServiceCacheMap.containsKey(customerNbr)) {
            if (customerAssetClassServiceCacheMap[customerNbr] == null) {
                customerAssetClassServiceCacheMap[customerNbr] = assetClassServiceMapRepository.findByCustomerNbr(customerNbr).associateBy(
                    { if(it.productId == null || it.productId == "") (it.assetClass + "_" + it.serviceId?.serviceNbr) else (it.assetClass + "_" + it.productId + "_" + it.serviceId?.serviceNbr) },
                        {
                            AssetClassServiceCacheRecord(
                                serviceNbr = it.serviceId?.serviceNbr!!,
                                annualRate = it.annualRate,
                                coverage = it.coverage,
                                quoteNbr = it.quoteNbr
                            )
                        }
                    )

                customerAssetClassAllServiceCacheMap[customerNbr] =
                    assetClassServiceMapRepository.findByCustomerNbr(customerNbr).groupBy(
                        { it.assetClass },
                        {
                            AssetClassServiceCacheRecord(
                                serviceNbr = it.serviceId?.serviceNbr!!,
                                annualRate = it.annualRate,
                                coverage = it.coverage,
                                quoteNbr = it.quoteNbr
                            )
                        }
                    )

                customerAssetClassProductIdAllServiceCacheMap[customerNbr] =
                    assetClassServiceMapRepository.findByCustomerNbr(customerNbr).filter{it.productId != null}.groupBy(
                        { if(it.productId == null || it.productId == "") it.assetClass else it.assetClass + "_" + it.productId },
                        {
                            AssetClassServiceCacheRecord(
                                serviceNbr = it.serviceId?.serviceNbr!!,
                                annualRate = it.annualRate,
                                coverage = it.coverage,
                                quoteNbr = it.quoteNbr
                            )
                        }
                    )

            }
            customerAssetClassServiceCacheMap[customerNbr]
        } else null
    }

    override fun getCustomerAssetClassAllServiceCache(customerNbr: String): Map<String, List<AssetClassServiceCacheRecord>>? {
        if (!isCustomerAssetClassServiceCacheBuild) {
            refreshCustomerAssetClassServiceCache()
        }
        getCustomerAssetClassServiceCache(customerNbr)
        return customerAssetClassAllServiceCacheMap[customerNbr]
    }

    override fun getCustomerAssetClassProductIdAllServiceCache(customerNbr: String): Map<String, List<AssetClassServiceCacheRecord>>? {
        if (!isCustomerAssetClassServiceCacheBuild) {
            refreshCustomerAssetClassServiceCache()
        }
        getCustomerAssetClassServiceCache(customerNbr)
        return customerAssetClassProductIdAllServiceCacheMap[customerNbr]
    }

    override fun purgeCustomerCache() {
        customerCacheMap.clear()
        isCustomerCacheBuild = false
    }

    override fun purgeCustomerSiteCache() {
        customerSiteCacheMap.clear()
        isCustomerSiteCacheBuild = false
    }

    override fun purgeCustomerAssetClassServiceCache() {
        customerAssetClassServiceCacheMap.clear()
        isCustomerAssetClassServiceCacheBuild = false
    }

    override fun purgeCacheScope(
        purgeCustomers: Boolean,
        purgeSites: Boolean,
        purgeAssetClassService: Boolean,
        purgeAssets: Boolean
    ) {
        if (purgeCustomers) {
            purgeCustomerCache()
            customerCacheManager.getCache("customers")?.clear()
        }
        if (purgeSites) {
            purgeCustomerSiteCache()
            siteCacheManager.getCache("sites")?.clear()
        }
        if (purgeAssetClassService) {
            purgeCustomerAssetClassServiceCache()
        }
        if (purgeAssets) {
            cacheManager.getCache("assets")?.clear()
            cacheManager.getCache("assetsByItemInstance")?.clear()
        }
    }

    override fun evictCustomer(customerNbr: String) {
        customerCacheMap.remove(customerNbr)
        customerSiteCacheMap.remove(customerNbr)
        customerAssetClassServiceCacheMap.remove(customerNbr)
        customerAssetClassAllServiceCacheMap.remove(customerNbr)
        customerAssetClassProductIdAllServiceCacheMap.remove(customerNbr)
        customerCacheManager.getCache("customers")?.evict(customerNbr)
    }

    override fun evictSite(siteNbr: String) {
        siteCacheManager.getCache("sites")?.evict(siteNbr)
    }

    override fun evictAsset(itemInstance: String) {
        cacheManager.getCache("assetsByItemInstance")?.evict(itemInstance)
    }

    override fun purgeAllCache() {
        customerCacheMap.clear()
        customerSiteCacheMap.clear()
        customerAssetClassServiceCacheMap.clear()
        customerAssetClassAllServiceCacheMap.clear()
        evictAllCaches()
        isCustomerCacheBuild = false
        isCustomerSiteCacheBuild = false
        isCustomerAssetClassServiceCacheBuild = false
    }

    private fun evictAllCaches() {
        logger.debug("Before evicting all Spring Caches..")
        cacheManager.cacheNames.forEach(Consumer<String> { cacheName: String? ->
            logger.debug("cacheName -->$cacheName")
            cacheManager.getCache(cacheName)?.clear()
        })
        customerCacheManager.cacheNames.forEach(Consumer<String> { cacheName: String? ->
            logger.debug("customerCache Names -->$cacheName")
            customerCacheManager.getCache(cacheName)?.clear()
        })
        siteCacheManager.cacheNames.forEach(Consumer<String> { cacheName: String? ->
            logger.debug("siteCacheManager Cache Names -->$cacheName")
            siteCacheManager.getCache(cacheName)?.clear()
        })
        logger.debug("Successfully evicted all Spring Caches..")
    }
}

data class CustomerCacheRecord(
    val id: String,
    val name: String,
    val customerNbr: String
)

data class CustomerSiteCacheRecord(
    val name: String?,
    val siteNbr: String,
    val latitude: String?,
    val longitude: String?,
    val siteStatusCode: AccountSiteStatus?,
    val addressLine1: String?,
    val city: String?,
    val postalCode: String?
)

data class AssetClassServiceCacheRecord(
    val serviceNbr: String,
    val annualRate: BigDecimal?,
    val coverage: String?,
    val quoteNbr: String?

)