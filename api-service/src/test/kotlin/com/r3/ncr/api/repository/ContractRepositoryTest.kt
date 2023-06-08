package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import org.assertj.core.api.Assertions.*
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
open class ContractRepositoryTest: BaseRepository() {

    @Autowired
    lateinit var contractRepository: ContractRepository

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
        contractRepository.deleteAll()
    }

    @Test
    @DirtiesContext
    fun should_get_all_active_contracts() {
        //Given
        val customer = createSampleCustomerModel()
        val savedCustomer = customerRepository.save(customer)

        contractRepository.save(createSampleContractModel(savedCustomer))
        contractRepository.save(createSampleContractModel(savedCustomer))
        //When
        val pageable: Pageable = PageRequest.of(0, 50)
        val contractPage: Page<Contract> = contractRepository.listActiveContractWithPagination(pageable)
        //Then
        assertThat(contractPage.content.size).isEqualTo(2)
        assertThat(contractPage.content[0].contractNbr).startsWith("CR")
        assertThat(contractPage.content[0].customer?.id).isEqualTo(savedCustomer.id)
    }

    @Test
    @DirtiesContext
    fun should_get_invalid_contract() {
        val exception: Exception = assertThrows {
            contractRepository.findById(UUID.randomUUID().toString()).get()
            NoSuchElementException::class.java
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun should_get_create_contract() {
        val customer = customerRepository.save(createSampleCustomerModel())
        val saved = Contract( contractNbr = "CR-"+Random().nextInt(), contractModifier = "R01", customer = customer)
        val contractId = UUID.randomUUID().toString()
        val returned: Contract = contractRepository.save(saved.copy(id = contractId))
        assertThat(returned).isNotNull
        assertThat(returned.id).isEqualTo(contractId)
        assertThat(returned.contractNbr).isNotEmpty()
        assertThat(returned.customer).isNotNull
    }

    @Test
    @DirtiesContext
    fun should_delete_contract() {
        val customer = customerRepository.save(Customer("CS-"+Random().nextInt(), "Jerome"))

        val contractId = UUID.randomUUID().toString()
        val saved = Contract(id = contractId, contractNbr = "CR-"+Random().nextInt(), customer = customer, contractModifier = "R02")
        contractRepository.save(saved)
        contractRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            contractRepository.findById(contractId).get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

}
