package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Customer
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
open class CustomerRepositoryTest {

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
        customerRepository.deleteAll()
    }

    @Test
    @DirtiesContext
    fun testGetAllCustomers() {
        //Given
        customerRepository.saveAndFlush(Customer("CS-"+Random().nextInt(), "Jerome"))
        //When
        val customerList: List<Customer> = customerRepository.findAll()
        //Then
        Assertions.assertThat(customerList.size).isEqualTo(1)
        Assertions.assertThat(customerList[0].customerNbr).startsWith("CS")
        Assertions.assertThat(customerList[0].customerName).isEqualTo("Jerome")
    }

    @Test
    @DirtiesContext
    fun testGetInvalidCustomer() {
        val exception: Exception = assertThrows {
            customerRepository.findById(UUID.randomUUID().toString()).get()
            NoSuchElementException::class.java
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun testGetCreateCustomer() {
        val saved = Customer( "CS-32534674", "Test Bank 1")
        val returned: Customer = customerRepository.save(saved)
        Assertions.assertThat(returned).isNotNull
        Assertions.assertThat(returned.customerNbr).isNotEmpty()
        Assertions.assertThat(returned.customerName).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun testDeleteCustomer() {
        val saved = Customer("CS-"+Random().nextInt(), "Test Bank 2")
        customerRepository.save(saved)
        customerRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            customerRepository.findById(UUID.randomUUID().toString()).get()
        }
        Assertions.assertThat(exception).isNotNull()
        Assertions.assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        Assertions.assertThat(exception.message).isEqualTo("No value present")
    }


}