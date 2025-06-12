package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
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
import kotlin.NoSuchElementException


open class ContractRepositoryTest: BaseRepository() {

    @Autowired
    lateinit var contractRepository: ContractRepository

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @Autowired
    lateinit var contractAssetsRepository: ContractAssetsRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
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
        assertThat(contractPage.content[0].contractNbr).isNotEmpty()
        assertThat(contractPage.content[0].customer?.id).isEqualTo(savedCustomer.id)
    }

    @Test
    @DirtiesContext
    fun should_get_invalid_contract() {
        val invalidId = UUID.randomUUID().toString()
        val optional = contractRepository.findById(invalidId)
        assertThat(optional).isEmpty()

        val exception = assertThrows<NoSuchElementException> {
            optional.get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun should_get_create_contract() {
        val customer = customerRepository.save(createSampleCustomerModel())
        val saved = createSampleContractModel(customer)
        val returned: Contract = contractRepository.save(saved)
        assertThat(returned).isNotNull
        assertThat(returned.id).isEqualTo(saved.id)
        assertThat(returned.contractNbr).isNotEmpty()
        assertThat(returned.customer).isNotNull
    }

    @Test
    @DirtiesContext
    fun should_delete_contract() {
        val customer = customerRepository.save(createSampleCustomerModel())
        val saved = createSampleContractModel(customer)
        contractRepository.save(saved)
        contractRepository.delete(saved)

        val optional = contractRepository.findById(saved.id!!)
        assertThat(optional).isEmpty()

        val exception: NoSuchElementException = assertThrows<NoSuchElementException> {
            optional.get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

}
