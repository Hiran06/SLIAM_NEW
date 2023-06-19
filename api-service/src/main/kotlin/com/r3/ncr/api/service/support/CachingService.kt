package com.r3.ncr.api.service.support

import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import org.springframework.stereotype.Service
import java.util.*

interface CachingService {

    fun refreshCustomerCache()
    fun refreshCustomerSiteCache()
    fun getCustomerCache(customerNbr: String): CustomerCacheRecord?
    fun getCustomerSiteCache(customerNbr: String): List<CustomerSiteCacheRecord>?
    fun purgeCustomerCache()
    fun purgeCustomerSiteCache()
    fun purgeAllCache()

}

@Service
class CachingServiceImpl(
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository
) : CachingService {

    private val customerCacheMap: MutableMap<String, CustomerCacheRecord> = HashMap()
    private val customerSiteCacheMap: MutableMap<String, List<CustomerSiteCacheRecord>?> = HashMap()
    private var isCustomerCacheBuild = false
    private var isCustomerSiteCacheBuild = false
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

    override fun getCustomerCache(customerNbr: String): CustomerCacheRecord? {
        if(!isCustomerCacheBuild){
            refreshCustomerCache()
        }
        return customerCacheMap[customerNbr]
    }

    override fun getCustomerSiteCache(customerNbr: String): List<CustomerSiteCacheRecord>? {
        if(!isCustomerSiteCacheBuild){
            refreshCustomerSiteCache()
        }
        return if (customerSiteCacheMap.containsKey(customerNbr)) {
            if(customerSiteCacheMap[customerNbr] == null){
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
        }else null
    }

    override fun purgeCustomerCache() {
        customerCacheMap.clear()
        isCustomerCacheBuild = false
    }

    override fun purgeCustomerSiteCache() {
        customerSiteCacheMap.clear()
        isCustomerSiteCacheBuild = false
    }

    override fun purgeAllCache() {
        customerCacheMap.clear()
        customerSiteCacheMap.clear()
        isCustomerCacheBuild = false
        isCustomerSiteCacheBuild = false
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