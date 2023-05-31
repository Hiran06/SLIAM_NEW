package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@DataJpaTest
open class AssetRepositoryTest: BaseRepository() {

    @Autowired
    lateinit var assetRepository: AssetRepository

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @BeforeEach
    fun setUp() {}

    @AfterEach
    fun destroy() {
        assetRepository.deleteAll()
    }

    @Test
    @DirtiesContext
    fun should_get_all_active_assets() {
        //Given
        assetRepository.save(createSampleAssetModel())
        assetRepository.save(createSampleAssetModel())
        //When
        val pageable: Pageable = PageRequest.of(0, 50)
        val assetPage: Page<Asset> = assetRepository.listActiveAssetWithPagination(pageable)
        //Then
        Assertions.assertThat(assetPage.content.size).isEqualTo(2)
        Assertions.assertThat(assetPage.content[0].serialNbr).startsWith("SR")
        Assertions.assertThat(assetPage.content[0].productId).startsWith("235")
    }

    @Test
    @DirtiesContext
    fun should_get_invalid_asset() {
        val exception: Exception = assertThrows {
            assetRepository.findById(UUID.randomUUID().toString()).get()
            NoSuchElementException::class.java
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun should_get_create_asset() {
        val customer = customerRepository.save(createSampleCustomerModel())
        val assetId = UUID.randomUUID().toString()
        val saved = Asset(
            id = assetId,
            itemInstance = "CR-"+Random().nextInt(),
            productId = "235-"+Random().nextInt(9999999)+"-"+Random().nextInt(99999999),
            serialNbr = "SRV-"+ Random().nextInt(9999999)+"-"+Random().nextInt(99999999),
            softwareKeyId = "v1.02",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            createdBy = "0",
            customer = customer,
            isretired = false,
            updatedBy = "0"
        )
            .copy(customer = customer)
        val returned: Asset = assetRepository.save(saved)
        Assertions.assertThat(returned).isNotNull
        Assertions.assertThat(returned.id).isEqualTo(assetId)
        Assertions.assertThat(returned.serialNbr).isNotEmpty()
        Assertions.assertThat(returned.customer).isNotNull
    }

    @Test
    @DirtiesContext
    fun should_delete_asset() {
        customerRepository.save(createSampleCustomerModel())

        val saved = createSampleAssetModel()
        val assetId = saved.id
        assetRepository.save(saved)
        assetRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            assetRepository.findById(assetId!!).get()
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }

}
