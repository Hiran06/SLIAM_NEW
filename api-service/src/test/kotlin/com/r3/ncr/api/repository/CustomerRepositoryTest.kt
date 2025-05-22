package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Customer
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


open class CustomerRepositoryTest : BaseRepository(){

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
    }

    @Test
    @DirtiesContext
    fun should_get_all_customers() {
        //Given
        customerRepository.save(createSampleCustomerModel())
        customerRepository.save(createSampleCustomerModel())
        //When
        val customerList: List<Customer> = customerRepository.findAll()
        //Then
        assertThat(customerList.size).isEqualTo(2)
        assertThat(customerList[0].customerNbr).isNotEmpty()
        assertThat(customerList[0].customerName).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun testGetInvalidCustomer() {
        val invalidId = UUID.randomUUID().toString()
        val optional = customerRepository.findById(invalidId)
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
    fun testGetCreateCustomer() {
        val saved = createSampleCustomerModel()
        val returned: Customer = customerRepository.save(saved)
        assertThat(returned).isNotNull
        //assertThat(returned.id).isEqualTo(customerId)
        assertThat(returned.customerNbr).isNotEmpty()
        assertThat(returned.customerName).isNotEmpty()
    }

}