package com.r3.ncr.api.service.support

import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import org.springframework.stereotype.Service
import java.util.*

interface CachingService {

    fun refreshCustomerCache()
    fun refreshCustomerSiteCache()
    fun refreshCustomerAssetClassServiceCache()
    fun getCustomerCache(customerNbr: String): CustomerCacheRecord?
    fun getCustomerSiteCache(customerNbr: String): List<CustomerSiteCacheRecord>?
    fun getCustomerAssetClassServiceCache(customerNbr: String): Map<String, AssetClassServiceCacheRecord>?
    fun purgeCustomerCache()
    fun purgeCustomerSiteCache()
    fun purgeCustomerAssetClassServiceCache()
    fun purgeAllCache()

}

@Service
class CachingServiceImpl(
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : CachingService {

    private val customerCacheMap: MutableMap<String, CustomerCacheRecord> = HashMap()
    private val customerSiteCacheMap: MutableMap<String, List<CustomerSiteCacheRecord>?> = HashMap()
    private val customerAssetClassServiceCacheMap: MutableMap<String, Map<String, AssetClassServiceCacheRecord>?> =
        mutableMapOf()

    private var isCustomerCacheBuild = false
    private var isCustomerSiteCacheBuild = false
    private var isCustomerAssetClassServiceCacheBuild = false
    override fun refreshCustomerCache() {
        val customerList = customerRepository.findAll()
        customerCacheMap.clear()
        customerCacheMap.putAll(customerList.associate {
            it.customerNbr!! to CustomerCacheRecord(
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
        customerList.forEach { customer ->
            customerAssetClassServiceCacheMap[customer.customerNbr!!] = null  //Initialize Lazily to reduce memory usage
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
                        longitude = it.longitude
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
                customerAssetClassServiceCacheMap[customerNbr] =
                    assetClassServiceMapRepository.findByCustomerNbr(customerNbr).associateBy(
                        { it.assetClass + "_" + it.serviceId },
                        {
                            AssetClassServiceCacheRecord(annualRate = it.annualRate, coverage = it.coverage)
                        }
                    )
            }
            customerAssetClassServiceCacheMap[customerNbr]
        } else null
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

    override fun purgeAllCache() {
        customerCacheMap.clear()
        customerSiteCacheMap.clear()
        customerAssetClassServiceCacheMap.clear()
        isCustomerCacheBuild = false
        isCustomerSiteCacheBuild = false
        isCustomerAssetClassServiceCacheBuild = false
    }
}

data class CustomerCacheRecord(
    val name: String,
    val customerNbr: String
)

data class CustomerSiteCacheRecord(
    val name: String?,
    val siteNbr: String,
    val latitude: String?,
    val longitude: String?
)

data class AssetClassServiceCacheRecord(
    val annualRate: String?,
    val coverage: String?
)