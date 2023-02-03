package com.r3.manawan.api.corda

import com.r3.manawan.api.repository.ApprovalRepository
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.api.repository.FileRepository
import com.r3.manawan.api.repository.InvestorRepository
import com.r3.manawan.api.repository.MonthlyUpdateRepository
import com.r3.manawan.api.repository.OriginatorRepository
import com.r3.manawan.api.repository.TaskRepository
import com.r3.manawan.api.service.ApprovalService
import com.r3.manawan.api.service.ApprovalServiceImpl
import com.r3.manawan.api.service.BasisTokenService
import com.r3.manawan.api.service.FileService
import com.r3.manawan.api.service.ManawanFileServiceImpl
import com.r3.manawan.api.service.ManawanPaymentService
import com.r3.manawan.api.service.ManawanTokenPerformanceService
import com.r3.manawan.api.service.ManawanTokenService
import com.r3.manawan.api.service.InvestorPaymentService
import com.r3.manawan.api.service.InvestorService
import com.r3.manawan.api.service.OffLedgerService
import com.r3.manawan.api.service.OriginatorPaymentService
import com.r3.manawan.api.service.OriginatorService
import com.r3.manawan.api.service.ScheduleTaskService
import com.r3.manawan.api.service.StubBasisTokenService
import com.r3.manawan.api.service.StubManawanPaymentService
import com.r3.manawan.api.service.StubManawanTokenPerformanceService
import com.r3.manawan.api.service.StubManawanTokenService
import com.r3.manawan.api.service.StubInvestorPaymentService
import com.r3.manawan.api.service.StubInvestorService
import com.r3.manawan.api.service.StubOriginatorPaymentService
import com.r3.manawan.api.service.StubOriginatorService
import com.r3.manawan.api.service.StubScheduleTaskService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.TaskScheduler

@Configuration
@Profile("!corda")
open class DevelopmentConfig() {

    @Value("\${keycloak.auth-server-url}")
    val authServerUrl: String = ""

    @Value("\${keycloak.realm}")
    val realm: String = "Manawan"

    @Value("\${keycloak.resource}")
    val clientId: String = "manawan-client"

    @Bean
    open fun manawanTokenService(): ManawanTokenService {
        return StubManawanTokenService()
    }

    @Bean
    open fun basisTokenService(@Autowired basisTokenRepository: BasisTokenRepository): BasisTokenService {
        return StubBasisTokenService(basisTokenRepository)
    }

    @Bean
    open fun investorService(@Autowired repo: InvestorRepository): InvestorService {
        return StubInvestorService(repo)
    }

    @Bean
    open fun originatorService(@Autowired originatorRepository: OriginatorRepository): OriginatorService {
        return StubOriginatorService(originatorRepository)
    }

    @Bean
    open fun fileStorageService(@Autowired fileRepository: FileRepository): FileService {
        return ManawanFileServiceImpl(fileRepository)
    }

    @Bean
    open fun approvalService(@Autowired approvalRepository: ApprovalRepository): ApprovalService {
        return ApprovalServiceImpl(approvalRepository)
    }

    @Bean
    open fun offLedgerService(
        @Autowired basisTokenRepository: BasisTokenRepository,
        @Autowired monthlyReportRepository: MonthlyUpdateRepository

    ): OffLedgerService {
        return OffLedgerService(basisTokenRepository, monthlyReportRepository)
    }

    @Bean
    open fun manawanPaymentService(): ManawanPaymentService {
        return StubManawanPaymentService()
    }

    @Bean
    open fun investorPaymentService(): InvestorPaymentService {
        return StubInvestorPaymentService()
    }

    @Bean
    open fun scheduleTaskService(
        @Autowired scheduler: TaskScheduler,
        @Autowired taskRepository: TaskRepository
    ): ScheduleTaskService {
        return StubScheduleTaskService(scheduler, taskRepository)
    }


    @Bean
    open fun originatorPaymentService(): OriginatorPaymentService {
        return StubOriginatorPaymentService()
    }

    @Bean
    open fun manawanPerformanceService(): ManawanTokenPerformanceService {
        return StubManawanTokenPerformanceService()
    }
}

