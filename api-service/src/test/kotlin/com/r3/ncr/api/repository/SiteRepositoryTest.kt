package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Site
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
open class SiteRepositoryTest {

    @Autowired
    lateinit var siteRepository: SiteRepository

    @BeforeEach
    fun setUp() {

    }

    @AfterEach
    fun destroy() {
        siteRepository.deleteAll()
    }


    @Test
    @DirtiesContext
    open fun should_find_no_site_if_repository_is_empty() {
        val tutorials: List<Site> = siteRepository.findAll()
        assertThat(tutorials).isEmpty()
    }

    @Test
    @DirtiesContext
    fun should_get_all_sites() {
        //Given
        siteRepository.save(Site("ST-"+Random().nextInt(), "GT Road").copy(id = UUID.randomUUID().toString()))
        siteRepository.save(Site("ST-"+Random().nextInt(), "GT Road").copy(id = UUID.randomUUID().toString()))
        //When
        val siteList: List<Site> = siteRepository.findAll()
        //Then
        assertThat(siteList.size).isEqualTo(2)
        assertThat(siteList[0].ncrSiteId).startsWith("ST")
        assertThat(siteList[0].name).isEqualTo("GT Road")
    }

    @Test
    @DirtiesContext
    fun should_fail_to_get_not_existing_Site() {
        val uuid = UUID.randomUUID().toString()
        val exception: Exception = assertThrows {
            siteRepository.findById(uuid).get()
            NoSuchElementException::class.java
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

    @Test
    @DirtiesContext
    fun should_create_site() {
        val uuid = UUID.randomUUID().toString()
        val saved = Site( "ST-32534674", "Test Site 1").copy(id = uuid)
        val returned: Site = siteRepository.save(saved)
        assertThat(returned).isNotNull
        assertThat(returned.ncrSiteId).isNotEmpty()
    }

    @Test
    @DirtiesContext
    fun should_delete_site() {
        val uuid = UUID.randomUUID().toString()
        val saved = Site("ST-"+Random().nextInt(), "Test Site 2").copy(id = uuid)
        siteRepository.save(saved)
        siteRepository.delete(saved)
        val exception: NoSuchElementException = assertThrows {
            siteRepository.findById(uuid).get()
        }
        assertThat(exception).isNotNull()
        assertThat(exception.javaClass).isEqualTo(NoSuchElementException::class.java)
        assertThat(exception.message).isEqualTo("No value present")
    }

}