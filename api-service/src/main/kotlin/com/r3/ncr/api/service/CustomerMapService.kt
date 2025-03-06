package com.r3.ncr.api.service

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.filter.CustomerMapFilter
import com.r3.ncr.api.dto.toCustomerMapDto
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerMapAuditLogRepository
import com.r3.ncr.api.repository.ServiceTypeRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.service.import.ImportFieldValidation
import org.springframework.core.io.ByteArrayResource
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import com.r3.ncr.api.dto.CustomerMapLookupDto
import org.slf4j.Logger
import org.slf4j.LoggerFactory

interface CustomerMapService {
    fun listCustomerMap(paramMap: Map<String, String>, pageable: Pageable): Page<CustomerMapDto>
    fun exportCustomerMap(paramMap: Map<String, String>): String
    fun createCustomerMaps(customerMaps: List<CustomerMapDto>): List<CustomerMapDto>
    fun updateCustomerMaps(customerMaps: List<CustomerMapDto>): List<CustomerMapDto>
    fun deleteCustomerMaps(customerMaps: List<CustomerMapDto>)
    fun triggerAutomationRulesSync()
    fun getLookupData(): CustomerMapLookupDto
}

@Service
class CustomerMapServiceImpl(
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val assetAuditService: AssetAuditService,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val customerMapAuditLogRepository: CustomerMapAuditLogRepository,
    private val assetRepository: AssetRepository
) : CustomerMapService {

    private val logger: Logger = LoggerFactory.getLogger(CustomerMapServiceImpl::class.java)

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
                item.annualRate.toString(),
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

    override fun createCustomerMaps(customerMaps: List<CustomerMapDto>): List<CustomerMapDto> {
        // Validate service IDs first
        customerMaps.forEach { customerMap ->
            if (!serviceTypeRepository.existsById(customerMap.serviceId.id!!)) {
                throw IllegalArgumentException("Service ID ${customerMap.serviceId.serviceNbr} does not exist")
            }

            // Validate fields based on ImportFieldValidation rules
            validateCustomerMapFields(customerMap)
        }

        // Prepare entities to be created
        val created = customerMaps.map { customerMap ->
            AssetClassServiceMap(
                id = null,
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceId = customerMap.serviceId,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate,
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                createdBy = "ncr-admin",
                updatedBy = "ncr-admin",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        }

        // Prepare audit logs in batch
        val auditLogs = customerMaps.map { customerMap ->
            CustomerMapAuditLog(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceNbr = customerMap.serviceId.serviceNbr,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate.toString(),
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                uploadedBy = "ncr-admin",
                uploadedAt = LocalDateTime.now(),
                executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}",
                executionStatus = "Success"
            )
        }

        // Save all audit logs in a single batch operation
        customerMapAuditLogRepository.saveAll(auditLogs)

        // Save all entities in a single batch operation
        val result = assetClassServiceMapRepository.saveAll(created).map { it.toCustomerMapDto() }
        
        // Mark affected assets for scan processing
        markAffectedAssetsForScanProcessing(customerMaps)
        
        return result
    }

    override fun updateCustomerMaps(customerMaps: List<CustomerMapDto>): List<CustomerMapDto> {
        // Validate service IDs and existence of customer maps
        val updates = customerMaps.map { customerMap ->
            if (!serviceTypeRepository.existsById(customerMap.serviceId.id!!)) {
                throw IllegalArgumentException("Service ID ${customerMap.serviceId.serviceNbr} does not exist")
            }

            // Validate fields based on ImportFieldValidation rules
            validateCustomerMapFields(customerMap)

            val existing = assetClassServiceMapRepository.findById(customerMap.id!!)
                .orElseThrow { Exception("Customer map not found for id: ${customerMap.id}") }

            existing.copy(
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceId = customerMap.serviceId,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate,
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                updatedBy = "ncr-admin",
                updatedAt = LocalDateTime.now()
            )
        }

        // Prepare audit logs in batch
        val auditLogs = customerMaps.map { customerMap ->
            CustomerMapAuditLog(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceNbr = customerMap.serviceId.serviceNbr,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate.toString(),
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                uploadedBy = "ncr-admin",
                uploadedAt = LocalDateTime.now(),
                executionSummary = "Record Updated, Timestamp: ${LocalDateTime.now()}",
                executionStatus = "Success"
            )
        }

        // Save all audit logs in a single batch operation
        customerMapAuditLogRepository.saveAll(auditLogs)

        // Save all updates in a single batch operation
        val result = assetClassServiceMapRepository.saveAll(updates).map { it.toCustomerMapDto() }
        
        // Mark affected assets for scan processing
        markAffectedAssetsForScanProcessing(customerMaps)
        
        return result
    }

    override fun deleteCustomerMaps(customerMaps: List<CustomerMapDto>) {
        val ids = customerMaps.mapNotNull { it.id }

        if (ids.isEmpty()) {
            throw Exception("No valid IDs provided for deletion")
        }

        // Validate all IDs exist before proceeding with any deletions
        val existingMaps = ids.map { id ->
            assetClassServiceMapRepository.findById(id).orElseThrow {
                Exception("Customer map not found for id: $id")
            }
        }

        // Create audit logs for all deletions
        val auditLogs = existingMaps.map { existing ->
            CustomerMapAuditLog(
                customerNbr = existing.customerNbr,
                assetClass = existing.assetClass,
                productId = existing.productId,
                serviceNbr = existing.serviceId?.serviceNbr,
                serviceDescription = existing.serviceDescription,
                annualRate = existing.annualRate.toString(),
                coverage = existing.coverage,
                quoteNbr = existing.quoteNbr,
                uploadedBy = "ncr-admin",
                uploadedAt = LocalDateTime.now(),
                executionSummary = "Record Deleted, Timestamp: ${LocalDateTime.now()}",
                executionStatus = "Success"
            )
        }

        // Save all audit logs in a single batch operation
        customerMapAuditLogRepository.saveAll(auditLogs)
        
        // Mark affected assets for scan processing
        markAffectedAssetsForScanProcessing(customerMaps)

        // Perform the soft delete
        assetClassServiceMapRepository.softDeleteByIds(ids)
    }

    override fun triggerAutomationRulesSync() {
        assetAuditService.auditAssets()
    }

    override fun getLookupData(): CustomerMapLookupDto {
        // Get unique coverage codes
        val coverageCodes = assetClassServiceMapRepository.findDistinctCoverage()

        // Get unique product IDs
        val productIds = assetClassServiceMapRepository.findDistinctProductIds()
            .filterNot { it.isBlank() }

        // Get all service types
        val serviceTypes = serviceTypeRepository.findAll()
            .filter { it.serviceNbr != null }
            
        // Get distinct service numbers
        val serviceNbrs = serviceTypes
            .map { it.serviceNbr!! }
            .distinct()
            
        // Create Service types map - key: serviceNbr, value: list of service types
        val serviceTypesMap = serviceTypes
            .groupBy { it.serviceNbr!! }
            .mapValues { (_, services) -> 
                services.mapNotNull { it.serviceType }.distinct()
            }

        return CustomerMapLookupDto(
            coverageCodes = coverageCodes,
            productIds = productIds,
            serviceNbrs = serviceNbrs,
            serviceTypes = serviceTypesMap
        )
    }
    
    /**
     * Finds assets affected by customer map changes and marks them for scan processing
     * This ensures that the /sync endpoint will pick up these assets for processing
     */
    private fun markAffectedAssetsForScanProcessing(customerMaps: List<CustomerMapDto>) {
        val assetIdsToProcess = mutableSetOf<String>()
        
        customerMaps.forEach { customerMap ->
            try {
                // Find assets matching the customer number, asset class, and product ID (if available)
                val assetIds = if (!customerMap.productId.isNullOrBlank()) {
                    // If product ID exists
                    assetRepository.findAssetIdByCustomerAssetClassAndProductId(
                        customerMap.customerNbr,
                        customerMap.assetClass,
                        customerMap.productId!!
                    )
                } else {
                    // Else query with just customer and asset class
                    assetRepository.findAssetIdByCustomerAndAssetClass(
                        customerMap.customerNbr,
                        customerMap.assetClass
                    )
                }
                
                if (assetIds.isNotEmpty()) {
                    logger.info("Found ${assetIds.size} assets for customer ${customerMap.customerNbr}, asset class ${customerMap.assetClass}${if (!customerMap.productId.isNullOrBlank()) ", and product ID ${customerMap.productId}" else ""}")
                    assetIdsToProcess.addAll(assetIds)
                } else {
                    logger.info("No assets found for customer ${customerMap.customerNbr}, asset class ${customerMap.assetClass}${if (!customerMap.productId.isNullOrBlank()) ", and product ID ${customerMap.productId}" else ""}")
                }
            } catch (e: Exception) {
                logger.error("Error finding assets for customer ${customerMap.customerNbr}, asset class ${customerMap.assetClass}${if (!customerMap.productId.isNullOrBlank()) ", and product ID ${customerMap.productId}" else ""}: ${e.message}")
            }
        }
        
        // Mark all found assets for scan processing
        if (assetIdsToProcess.isNotEmpty()) {
            logger.info("Marking ${assetIdsToProcess.size} assets for scan processing")
            assetRepository.markScanProcessRequire(assetIdsToProcess.toList())
        }
    }

    private fun validateCustomerMapFields(customerMap: CustomerMapDto) {
        val errorMessages = mutableListOf<String>()

        // Validate customerNbr
        if (customerMap.customerNbr.isBlank()) {
            errorMessages.add("Customer Number is required")
        } else if (customerMap.customerNbr.length < ImportFieldValidation.CustomerNbrValidation.minLength ||
            customerMap.customerNbr.length > ImportFieldValidation.CustomerNbrValidation.maxLength) {
            errorMessages.add("Customer Number must be between ${ImportFieldValidation.CustomerNbrValidation.minLength} and ${ImportFieldValidation.CustomerNbrValidation.maxLength} characters")
        }

        // Validate assetClass
        if (customerMap.assetClass.isBlank()) {
            errorMessages.add("Asset Class is required")
        }

        // Validate productId if present
        customerMap.productId?.let {
            if (it.isNotBlank() && (it.length < ImportFieldValidation.ProductIdValidation.minLength ||
                        it.length > ImportFieldValidation.ProductIdValidation.maxLength)) {
                errorMessages.add("Product ID must be between ${ImportFieldValidation.ProductIdValidation.minLength} and ${ImportFieldValidation.ProductIdValidation.maxLength} characters")
            }
        }

        // Validate serviceId
        if (customerMap.serviceId.serviceNbr!!.isBlank()) {
            errorMessages.add("Service Number is required")
        } else if (customerMap.serviceId.serviceNbr.length < ImportFieldValidation.ServiceNbrValidation.minLength ||
            customerMap.serviceId.serviceNbr.length > ImportFieldValidation.ServiceNbrValidation.maxLength) {
            errorMessages.add("Service Number must be between ${ImportFieldValidation.ServiceNbrValidation.minLength} and ${ImportFieldValidation.ServiceNbrValidation.maxLength} characters")
        }

        // Throw exception if any validation errors
        if (errorMessages.isNotEmpty()) {
            throw IllegalArgumentException(errorMessages.joinToString("; "))
        }
    }
}