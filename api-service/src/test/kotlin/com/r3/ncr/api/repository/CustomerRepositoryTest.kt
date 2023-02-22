package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Customer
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
    fun should_get_all_customers() {
        //Given
        customerRepository.save(Customer("CS-"+Random().nextInt(), "Jerome").copy(id = UUID.randomUUID().toString()))
        customerRepository.save(Customer("CS-"+Random().nextInt(), "Jerome").copy(id = UUID.randomUUID().toString()))
        //When
        val customerList: List<Customer> = customerRepository.findAll()
        //Then
        assertThat(customerList.size).isEqualTo(2)
        assertThat(customerList[0].customerNbr).startsWith("CS")
        assertThat(customerList[0].customerName).isEqualTo("Jerome")
    }

    @Test
    @DirtiesContext
    fun testGetInvalidCustomer() {
        val exception: Exception = assertThrows {
            customerRepository.findById(UUID.randomUUID().toString()).get()
            NoSuchElementException::class.java
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun testGetCreateCustomer() {
        val saved = Customer( "CS-32534674", "Test Bank 1")
        val customerId = UUID.randomUUID().toString()
        val returned: Customer = customerRepository.save(saved.copy(id = customerId))
        assertThat(returned).isNotNull
        assertThat(returned.id).isEqualTo(customerId)
        assertThat(returned.customerNbr).isNotEmpty()
        assertThat(returned.customerName).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun testDeleteCustomer() {
        val uuid = UUID.randomUUID().toString()
        val saved = Customer("CS-"+Random().nextInt(), "Test Bank 2").copy(id = uuid)
        customerRepository.save(saved)
        customerRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            customerRepository.findById(uuid).get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

}