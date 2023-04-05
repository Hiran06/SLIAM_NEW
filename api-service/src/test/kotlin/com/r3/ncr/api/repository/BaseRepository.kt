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
        return Customer("CS-"+Random().nextInt(), "Jerome")
    }

    fun createSampleContractModel(customer: Customer): Contract {
        return Contract(UUID.randomUUID().toString(),"CR-"+Random().nextInt(),  customer)
    }

    fun createSampleSiteModel(): Site{
        return Site("ST-"+Random().nextInt(), "Site GT Road")
    }

}