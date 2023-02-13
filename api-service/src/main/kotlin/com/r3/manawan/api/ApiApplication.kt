package com.r3.manawan.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableAsync
@EnableScheduling
@EntityScan("com.r3.manawan.api.model")
@EnableJpaRepositories("com.r3.manawan.api.repository")
open class ApiApplication

fun main(args: Array<String>) {
	runApplication<ApiApplication>(*args)
}
