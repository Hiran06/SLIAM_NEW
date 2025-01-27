package com.r3.ncr.api.service

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.toCustomerMapDto
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service

interface CustomerMapService {
    fun listCustomerMap(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapDto>
}

@Service
class CustomerMapServiceImpl(
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : CustomerMapService {

    override fun listCustomerMap(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapDto> {
        val mapList =  assetClassServiceMapRepository.findAll(pageable)
        return mapList.map { it.toCustomerMapDto() }
    }
}