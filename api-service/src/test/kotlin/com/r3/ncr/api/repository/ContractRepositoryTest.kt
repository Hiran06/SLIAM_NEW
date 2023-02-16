package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.util.*


@ExtendWith(SpringExtension::class)
@DataJpaTest
open class ContractRepositoryTest {

    @Autowired
    lateinit var contractRepository: ContractRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
        contractRepository.deleteAll()
    }

    @Test
    @DirtiesContext
    fun should_get_all_contracts() {
        //Given
        val customerId = UUID.randomUUID().toString()
        contractRepository.save(Contract("CR-"+Random().nextInt(), customerId))
        //When
        val contractList: List<Contract> = contractRepository.findAll()
        //Then
        assertThat(contractList.size).isEqualTo(1)
        assertThat(contractList[0].contractNbr).startsWith("CR")
        assertThat(contractList[0].customer).isEqualTo(customerId)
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
        val saved = Contract( "CR-32534674", "Test Contract 1")
        val returned: Contract = contractRepository.save(saved)
        assertThat(returned).isNotNull
        assertThat(returned.contractNbr).isNotEmpty()
        assertThat(returned.customer).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun should_delete_contract() {
        val saved = Contract("CR-"+Random().nextInt(), "Test Contract 2")
        contractRepository.save(saved)
        contractRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            contractRepository.findById(UUID.randomUUID().toString()).get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }


}