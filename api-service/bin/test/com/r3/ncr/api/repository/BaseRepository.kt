package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import java.util.*

open class BaseRepository {

    fun createSampleAssetModel(): Asset{
        return Asset(UUID.randomUUID().toString(),"CR-"+ Random().nextInt(),  "PR-"+ Random().nextInt())
    }

    fun createSampleCustomerModel(): Customer{
        return Customer("CS-"+Random().nextInt(), "Jerome").copy(id = UUID.randomUUID().toString())
    }

    fun createSampleContractModel(customer: Customer): Contract {
        return Contract("CR-"+Random().nextInt(),  customer).copy(id = UUID.randomUUID().toString())
    }

    fun createSampleSiteModel(): Site{
        return Site("ST-"+Random().nextInt(), "GT Road").copy(id = UUID.randomUUID().toString())
    }

}