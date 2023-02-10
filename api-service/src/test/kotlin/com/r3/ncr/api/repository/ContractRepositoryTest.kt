package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import org.assertj.core.api.Assertions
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
//@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
//@AutoConfigureTestDatabase(connection = EmbeddedDatabaseConnection.H2.H2)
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
    fun testGetAllContracts() {
        //Given
        val customerId = UUID.randomUUID().toString()
        contractRepository.saveAndFlush(Contract("CR-"+Random().nextInt(), customerId))
        //When
        val contractList: List<Contract> = contractRepository.findAll()
        //Then
        Assertions.assertThat(contractList.size).isEqualTo(1)
        Assertions.assertThat(contractList[0].contractNbr).startsWith("CR")
        Assertions.assertThat(contractList[0].customer).isEqualTo(customerId)
    }

    @Test
    @DirtiesContext
    fun testGetInvalidContract() {
        val exception: Exception = assertThrows {
            contractRepository.findById(UUID.randomUUID().toString()).get()
            NoSuchElementException::class.java
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun testGetCreateContract() {
        val saved = Contract( "CR-32534674", "Test Contract 1")
        val returned: Contract = contractRepository.save(saved)
        Assertions.assertThat(returned).isNotNull
        Assertions.assertThat(returned.contractNbr).isNotEmpty()
        Assertions.assertThat(returned.customer).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun testDeleteContract() {
        val saved = Contract("CR-"+Random().nextInt(), "Test Contract 2")
        contractRepository.save(saved)
        contractRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            contractRepository.findById(UUID.randomUUID().toString()).get()
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }


}