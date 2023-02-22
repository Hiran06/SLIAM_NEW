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
open class ContractRepositoryTest {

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
        val customerId = UUID.randomUUID().toString()
        val customer = Customer("CS-"+Random().nextInt(), "Jerome").copy(id = customerId)
        customerRepository.save(customer)

        contractRepository.save(Contract("CR-"+Random().nextInt(),  customer).copy(id = UUID.randomUUID().toString()))
        contractRepository.save(Contract("CR-"+Random().nextInt(),  customer).copy(id = UUID.randomUUID().toString()))
        //When
        val pageable: Pageable = PageRequest.of(0, 50)
        val contractPage: Page<Contract> = contractRepository.listActiveContractWithPagination(pageable)
        //Then
        assertThat(contractPage.content.size).isEqualTo(2)
        assertThat(contractPage.content[0].contractNbr).startsWith("CR")
        assertThat(contractPage.content[0].customer?.id).isEqualTo(customerId)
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
        val customerId = UUID.randomUUID().toString()
        val customer = customerRepository.save(Customer("CS-"+Random().nextInt(), "Jerome").copy(id = customerId))
        val saved = Contract( "CR-"+Random().nextInt(), customer)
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
        val customerId = UUID.randomUUID().toString()
        val customer = customerRepository.save(
            Customer("CS-"+Random().nextInt(), "Jerome")
            .copy(id = customerId))

        val contractId = UUID.randomUUID().toString()
        val saved = Contract("CR-"+Random().nextInt(), customer).copy(id = contractId)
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