package com.r3.ncr.api.service

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.filter.CustomerMapFilter
import com.r3.ncr.api.dto.toCustomerMapDto
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.core.io.ByteArrayResource
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service

interface CustomerMapService {
    fun listCustomerMap(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapDto>
    fun exportCustomerMap(paramMap: Map<String, String>): String
}

@Service
class CustomerMapServiceImpl(
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : CustomerMapService {

    override fun listCustomerMap(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapDto> {
        val filter = buildFilter(paramMap)
        val mapList =  assetClassServiceMapRepository
            .findAll(CriteriaSpecBuilderUtil.buildCustomerMapSpecification(filter), pageable)
        return mapList.map { it.toCustomerMapDto() }
    }

    override fun exportCustomerMap(paramMap: Map<String, String>): String {
        val filter = buildFilter(paramMap)
        val mapList =  assetClassServiceMapRepository
            .findAll(CriteriaSpecBuilderUtil.buildCustomerMapSpecification(filter))
        return convertToCSV(mapList.map { it.toCustomerMapDto() })
    }

    private fun convertToCSV(mapList: List<CustomerMapDto>): String {
        val header = arrayOf(
            "Class",
            "Product ID",
            "Service ID",
            "Service Description",
            "Annual Rate",
            "Coverage",
            "Customer Number",
            "Quote Number",
            "Service Type")

        val csvBuilder = StringBuilder()
        csvBuilder.append(header.joinToString(",")).append("\n")

        for (item in mapList) {
            val row = arrayOf(
                item.assetClass,
                item.productId?:"",
                item.serviceId.serviceNbr,
                item.serviceDescription?:"",
                item.annualRate.toString()?:"",
                item.coverage?:"",
                item.customerNbr,
                item.quoteNbr?:"",
                item.serviceId.serviceType?:""
            )
            csvBuilder.append(row.joinToString(",")).append("\n")
        }
        return csvBuilder.toString()
    }

    private fun buildFilter(paramMap: Map<String, String>) =
        CustomerMapFilter(
            assetClass = paramMap["assetClass"],
            productId = paramMap["productId"],
            serviceId = paramMap["serviceId"],
            coverage = paramMap["coverage"],
            customerNbr = paramMap["customerNbr"],
            quoteNbr = paramMap["quoteNbr"],
            serviceType = paramMap["serviceType"],
            isDeleted = if(paramMap["isdeleted"] == null) false; else paramMap["isdeleted"]?.toBoolean()
        )
}