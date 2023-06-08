package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import java.time.LocalDateTime
import java.util.*

open class BaseRepository {

    fun createSampleAssetModel(): Asset{
        return Asset(
            id = UUID.randomUUID().toString(),
            itemInstance = "CR-"+Random().nextInt(),
            productId = "235-"+Random().nextInt(9999999)+"-"+Random().nextInt(99999999),
            serialNbr = "SR-"+ Random().nextInt(99999999)+"-"+Random().nextInt(99999999),
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            createdBy = "0",
            customer = null,
            isretired = false,
            updatedBy = "0",
            softwareKeyId = "v1.02"
        )
    }

    fun createSampleCustomerModel(): Customer{
        return Customer("CS-"+Random().nextInt(), "Jerome")
    }

    fun createSampleContractModel(customer: Customer): Contract {
        return Contract(id = UUID.randomUUID().toString(), contractNbr = "CR-"+Random().nextInt(),  contractModifier = "R01", customer = customer)
    }

    fun createSampleSiteModel(): Site{
        return Site("ST-"+Random().nextInt(), "Site GT Road")
    }

}