package com.r3.manawan.cucumber

import io.cucumber.spring.CucumberContextConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@CucumberContextConfiguration
@SpringBootTest(classes = [TestConfig::class])
open class CucumberSpringConfiguration {
}

@Configuration
open class TestConfig {

    @Bean
    open fun context() : TestContext {
        return TestContext()
    }
}