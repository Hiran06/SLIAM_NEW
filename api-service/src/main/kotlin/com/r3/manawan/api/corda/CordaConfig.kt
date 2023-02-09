package com.r3.manawan.api.corda

import com.r3.manawan.api.controller.DemoService
import com.r3.manawan.api.repository.ApprovalRepository
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.api.repository.FileRepository
import com.r3.manawan.api.repository.ManawanTokenCompanyConcentrationRepository
import com.r3.manawan.api.repository.ManawanTokenIndustryConcentrationRepository
import com.r3.manawan.api.repository.ManawanTokenMonthlyReportRepository
import com.r3.manawan.api.repository.InvestorRepository
import com.r3.manawan.api.repository.MonthlyUpdateRepository
import com.r3.manawan.api.repository.OriginatorRepository
import com.r3.manawan.api.repository.TaskRepository
import com.r3.manawan.api.service.ApprovalService
import com.r3.manawan.api.service.ApprovalServiceImpl
import com.r3.manawan.api.service.BIService
import com.r3.manawan.api.service.BIServiceImpl
import com.r3.manawan.api.service.BasisTokenService
import com.r3.manawan.api.service.BasisTokenServiceImpl
import com.r3.manawan.api.service.ClockService
import com.r3.manawan.api.service.ClockServiceImpl
import com.r3.manawan.api.service.FileService
import com.r3.manawan.api.service.ManawanFileServiceImpl
import com.r3.manawan.api.service.ManawanPaymentService
import com.r3.manawan.api.service.ManawanPaymentServiceImpl
import com.r3.manawan.api.service.ManawanTokenPerformanceService
import com.r3.manawan.api.service.ManawanTokenPerformanceServiceImpl
import com.r3.manawan.api.service.ManawanTokenService
import com.r3.manawan.api.service.ManawanTokenServiceImpl
import com.r3.manawan.api.service.InvestorPaymentService
import com.r3.manawan.api.service.InvestorPaymentServiceImpl
import com.r3.manawan.api.service.InvestorService
import com.r3.manawan.api.service.InvestorServiceImpl
import com.r3.manawan.api.service.OffLedgerService
import com.r3.manawan.api.service.OriginatorPaymentService
import com.r3.manawan.api.service.OriginatorPaymentServiceImpl
import com.r3.manawan.api.service.OriginatorService
import com.r3.manawan.api.service.OriginatorServiceImpl
import com.r3.manawan.api.service.ScheduleTaskService
import com.r3.manawan.api.service.ScheduleTaskServiceImpl
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.TaskScheduler

@Configuration
@Profile("corda")
open class CordaConfig {

    @Bean
    open fun manawanTokenService(@Autowired nodeRPCConnection: NodeRPCConnection): ManawanTokenService {
        return ManawanTokenServiceImpl(nodeRPCConnection.manawanRpcConnection)
    }

    @Bean
    open fun basisTokenService(
        @Autowired basisTokenRepository: BasisTokenRepository,
        @Autowired nodeRPCConnection: NodeRPCConnection
    ): BasisTokenService {
        return BasisTokenServiceImpl(basisTokenRepository, nodeRPCConnection.originatorRpcConnection)
    }

    @Bean
    open fun investorService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired investorRepository: InvestorRepository
    ): InvestorService {
        return InvestorServiceImpl(nodeRPCConnection.investorRpcConnection, investorRepository)
    }

    @Bean
    open fun originatorService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired originatorRepository: OriginatorRepository
    ): OriginatorService {
        return OriginatorServiceImpl(nodeRPCConnection.originatorRpcConnection, originatorRepository)
    }

    @Bean
    open fun fileService(@Autowired fileRepository: FileRepository): FileService {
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
    open fun manawanPaymentService(@Autowired nodeRPCConnection: NodeRPCConnection): ManawanPaymentService {
        return ManawanPaymentServiceImpl(nodeRPCConnection.manawanRpcConnection)
    }

    @Bean
    open fun originatorPaymentService(@Autowired nodeRPCConnection: NodeRPCConnection): OriginatorPaymentService {
        return OriginatorPaymentServiceImpl(nodeRPCConnection.originatorRpcConnection)
    }

    @Bean
    open fun investorPaymentService(@Autowired nodeRPCConnection: NodeRPCConnection): InvestorPaymentService {
        return InvestorPaymentServiceImpl(nodeRPCConnection.investorRpcConnection)
    }

    @Bean
    open fun scheduleTaskService(
        @Autowired scheduler: TaskScheduler,
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired taskRepository: TaskRepository
    ): ScheduleTaskService {
        return ScheduleTaskServiceImpl(scheduler, nodeRPCConnection.manawanRpcConnection, taskRepository)
    }

    @Bean
    open fun clockService(@Autowired nodeRPCConnection: NodeRPCConnection): ClockService {
        return ClockServiceImpl(
            listOfNotNull(
                nodeRPCConnection.manawanRpcConnection, nodeRPCConnection.investorRpcConnection,
                nodeRPCConnection.originatorRpcConnection, nodeRPCConnection.notaryRpcConnection
            ).toSet()
        )
    }

    @Bean
    open fun manawanPerformanceService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired manawanTokenMonthlyReportRepository: ManawanTokenMonthlyReportRepository,
        @Autowired manawanTokenIndustryConcentrationRepository: ManawanTokenIndustryConcentrationRepository,
        @Autowired manawanTokenCompanyConcentrationRepository: ManawanTokenCompanyConcentrationRepository
    ): ManawanTokenPerformanceService {
        return ManawanTokenPerformanceServiceImpl(
            nodeRPCConnection.manawanRpcConnection,
            manawanTokenMonthlyReportRepository,
            manawanTokenIndustryConcentrationRepository,
            manawanTokenCompanyConcentrationRepository
        )
    }

    @Bean
    open fun demoService(@Autowired nodeRPCConnection: NodeRPCConnection): DemoService {
        return DemoService(nodeRPCConnection.manawanRpcConnection)
    }

    @Bean
    open fun biService(@Autowired nodeRPCConnection: NodeRPCConnection): BIService {
        return BIServiceImpl(nodeRPCConnection.manawanRpcConnection)
    }
}