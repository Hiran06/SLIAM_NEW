package com.r3.ncr.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.web.servlet.config.annotation.CorsRegistry

import org.springframework.web.servlet.config.annotation.WebMvcConfigurer




@SpringBootApplication
@EnableAsync
@EnableScheduling
@EntityScan("com.r3.ncr.api.model")
@EnableJpaRepositories("com.r3.ncr.api.repository")
open class NcrAppApplication

fun main(args: Array<String>) {
	runApplication<com.r3.ncr.api.NcrAppApplication>(*args)
}
