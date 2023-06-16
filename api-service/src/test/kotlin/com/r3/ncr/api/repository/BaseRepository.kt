package com.r3.ncr.api.repository

import com.r3.ncr.api.controller.TestKeycloakConfiguration
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    classes = [com.r3.ncr.api.NcrAppApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Sql(scripts = ["/cleanup-data.sql"])
open class BaseRepository {

    fun createSampleAssetModel(): Asset {
        return Asset(
            id = UUID.randomUUID().toString(),
            itemInstance = Random().nextInt(99999999).toString(),
            productId = "235-" + Random().nextInt(999) + "-" + Random().nextInt(999),
            serialNbr = "41-" + Random().nextInt(99999999),
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            status = AssetStatus.Initialized,
            createdBy = "0",
            customer = null,
            isretired = false,
            updatedBy = "0",
            softwareKeyId = "v1.02"
        )
    }

    fun createSampleCustomerModel(): Customer {
        return Customer(
            customerNbr = Random().nextInt(999).toString(),
            customerName = "Test Customer",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }

    fun createSampleContractModel(customer: Customer): Contract {
        return Contract(
            id = UUID.randomUUID().toString(),
            contractNbr = Random().nextInt(9999999).toString(),
            contractModifier = "R"+Random().nextInt(99).toString(),
            customer = customer,
            status = ContractStatus.ACTIVE,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusMonths(24),
            createdAt = LocalDateTime.now()
        )
    }

    fun createSampleSiteModel(): Site {
        return Site(
            ncrSiteId = Random().nextInt(999999).toString(),
            name = "Site GT Road",
            createdAt = LocalDateTime.now()
        )
    }

}