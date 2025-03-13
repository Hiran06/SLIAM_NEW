package com.r3.ncr.api.service

import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.repository.CustomerMapAuditLogRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service

interface AuditLogService {
    fun listCustomerMapAuditLog(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapAuditLog>
}

@Service
class AuditLogServiceImpl(
    private val customerMapAuditLogRepository: CustomerMapAuditLogRepository
) : AuditLogService{

    override fun listCustomerMapAuditLog(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapAuditLog> {
        return customerMapAuditLogRepository.findAll(
            CriteriaSpecBuilderUtil.buildCustomerMapAuditLogSpecification(paramMap),
            pageable
        )
    }

}