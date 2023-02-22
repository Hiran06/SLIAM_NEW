package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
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
import java.util.*

@ExtendWith(SpringExtension::class)
@DataJpaTest
open class AssetRepositoryTest {

    @Autowired
    lateinit var assetRepository: AssetRepository

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
        assetRepository.deleteAll()
    }

    @Test
    @DirtiesContext
    fun should_get_all_active_assets() {
        //Given
        assetRepository.save(Asset(UUID.randomUUID().toString(),"CR-"+ Random().nextInt(),  "PR-"+ Random().nextInt()))
        assetRepository.save(Asset(UUID.randomUUID().toString(),"CR-"+ Random().nextInt(),  "PR-"+ Random().nextInt()))
        //When
        val pageable: Pageable = PageRequest.of(0, 50)
        val assetPage: Page<Asset> = assetRepository.listActiveAssetWithPagination(pageable)
        //Then
        Assertions.assertThat(assetPage.content.size).isEqualTo(2)
        Assertions.assertThat(assetPage.content[0].serialNbr).startsWith("CR")
        Assertions.assertThat(assetPage.content[0].productId).startsWith("PR")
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
        val customerId = UUID.randomUUID().toString()
        val customer = customerRepository.save(Customer("CS-"+ Random().nextInt(), "Jerome").copy(id = customerId))
        val assetId = UUID.randomUUID().toString()
        val saved = Asset(assetId, "CR-"+Random().nextInt(), "PR-"+Random().nextInt()).copy(customer = customer)
        val returned: Asset = assetRepository.save(saved)
        Assertions.assertThat(returned).isNotNull
        Assertions.assertThat(returned.id).isEqualTo(assetId)
        Assertions.assertThat(returned.serialNbr).isNotEmpty()
        Assertions.assertThat(returned.customer).isNotNull
    }

    @Test
    @DirtiesContext
    fun should_delete_asset() {
        val customerId = UUID.randomUUID().toString()
        val customer = customerRepository.save(
            Customer("CS-"+ Random().nextInt(), "Jerome")
                .copy(id = customerId))

        val assetId = UUID.randomUUID().toString()
        val saved = Asset(assetId,"CR-"+ Random().nextInt(),  "PR-"+ Random().nextInt())
        assetRepository.save(saved)
        assetRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            assetRepository.findById(assetId).get()
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }

}