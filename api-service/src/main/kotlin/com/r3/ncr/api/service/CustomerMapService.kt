package com.r3.ncr.api.service

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.CustomerMapLookupDto
import com.r3.ncr.api.dto.filter.CustomerMapFilter
import com.r3.ncr.api.dto.toCustomerMapDto
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.service.import.ImportFieldValidation
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime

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
    private val assetRepository: AssetRepository,
    private val pidRepository: PIDMasterRepository,
    private val coverageRepository: ServiceCoverageRepository,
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
                item.annualRate,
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
            hasProductId = paramMap["hasProductId"],
            serviceId = paramMap["serviceId"],
            coverage = paramMap["coverage"],
            customerNbr = paramMap["customerNbr"],
            quoteNbr = paramMap["quoteNbr"],
            serviceType = paramMap["serviceType"],
            isDeleted = if(paramMap["isdeleted"] == null) false; else paramMap["isdeleted"]?.toBoolean()
        )

    override fun createCustomerMaps(customerMaps: List<CustomerMapDto>): List<CustomerMapDto> {
        val serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        val pidSet = pidRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()
        val coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()

        // First validate all maps and fetch corresponding ServiceType entities
        val customerMapsWithServiceTypes = customerMaps.map { customerMap ->
            // Validate fields based on ImportFieldValidation rules
            CustomerMapValidator.validate(customerMap, pidSet, serviceSet, coverageSet)

            // Find the corresponding ServiceType
            val serviceType = serviceTypeRepository.findByServiceNbrAndServiceType(
                customerMap.serviceId.serviceNbr!!,
                customerMap.serviceId.serviceType!!
            ) ?: throw IllegalArgumentException(
                "Service Type not found for service number ${customerMap.serviceId.serviceNbr} " +
                "and service type ${customerMap.serviceId.serviceType}"
            )

            // Check for duplicate combination
            if (assetClassServiceMapRepository.existsByCustomerNbrAndAssetClassAndProductIdAndServiceNbr(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId ?: "",
                serviceNbr = customerMap.serviceId.serviceNbr
            )) {
                throw IllegalArgumentException(
                    "Duplicate record exists for customer ${customerMap.customerNbr}, " +
                    "asset class ${customerMap.assetClass}, " +
                    "product ID ${customerMap.productId}, " +
                    "and service number ${customerMap.serviceId.serviceNbr}"
                )
            }
            // Reactivate Deleted Record if exist
            val deletedEntry = assetClassServiceMapRepository.findDeletedCustomerMapRecord(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId ?: "",
                serviceNbr = customerMap.serviceId.serviceNbr
            )
            if(deletedEntry!=null){
                customerMap.id = deletedEntry.id
            }

            customerMap to serviceType
        }

        // Prepare entities to be created
        val created = customerMapsWithServiceTypes.map { (customerMap, serviceType) ->
            AssetClassServiceMap(
                id = customerMap.id,
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceId = serviceType,
                serviceDescription = customerMap.serviceDescription,
                annualRate = CustomerMapValidator.formatAnnualRate(customerMap.annualRate!!).toBigDecimal(),
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                createdBy = "ncr-admin",
                updatedBy = "ncr-admin",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        }

        // Prepare audit logs in batch
        val auditLogs = customerMapsWithServiceTypes.map { (customerMap, _) ->
            CustomerMapAuditLog(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceNbr = customerMap.serviceId.serviceNbr,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate,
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
        val serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        val pidSet = pidRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()
        val coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()

        // Validate all maps and fetch corresponding ServiceType entities
        val customerMapsWithServiceTypes = customerMaps.map { customerMap ->
            // Validate fields based on ImportFieldValidation rules
            CustomerMapValidator.validate(customerMap, pidSet, serviceSet, coverageSet)

            // Find the corresponding ServiceType
            val serviceType = serviceTypeRepository.findByServiceNbrAndServiceType(
                customerMap.serviceId.serviceNbr!!,
                customerMap.serviceId.serviceType!!
            ) ?: throw IllegalArgumentException(
                "Service Type not found for service number ${customerMap.serviceId.serviceNbr} " +
                "and service type ${customerMap.serviceId.serviceType}"
            )

            // Check if the customer map exists
            val existing = assetClassServiceMapRepository.findById(customerMap.id!!)
                .orElseThrow { Exception("Customer map not found for id: ${customerMap.id}") }

            // Check for duplicate combination (excluding the current record)
            val duplicateExists = assetClassServiceMapRepository.existsByCustomerNbrAndAssetClassAndProductIdAndServiceNbrId(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId ?: "",
                serviceNbr = customerMap.serviceId.serviceNbr,
                id = customerMap.id!!
            )

            if (duplicateExists) {
                throw IllegalArgumentException(
                    "Duplicate record exists for customer ${customerMap.customerNbr}, " +
                    "asset class ${customerMap.assetClass}, " +
                    "product ID ${customerMap.productId}, " +
                    "and service number ${customerMap.serviceId.serviceNbr}"
                )
            }

            Triple(customerMap, serviceType, existing)
        }

        // Prepare updates
        val updates = customerMapsWithServiceTypes.map { (customerMap, serviceType, existing) ->
            existing.copy(
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceId = serviceType,
                serviceDescription = customerMap.serviceDescription,
                annualRate = CustomerMapValidator.formatAnnualRate(customerMap.annualRate!!).toBigDecimal(),
                coverage = customerMap.coverage,
                quoteNbr = customerMap.quoteNbr,
                updatedBy = "ncr-admin",
                updatedAt = LocalDateTime.now()
            )
        }

        // Prepare audit logs in batch
        val auditLogs = customerMapsWithServiceTypes.map { (customerMap, _, _) ->
            CustomerMapAuditLog(
                customerNbr = customerMap.customerNbr,
                assetClass = customerMap.assetClass,
                productId = customerMap.productId,
                serviceNbr = customerMap.serviceId.serviceNbr,
                serviceDescription = customerMap.serviceDescription,
                annualRate = customerMap.annualRate,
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
        
        // Mark affected assets for scan processing for both old and new values
        customerMapsWithServiceTypes.forEach { (newMap, _, existingMap) ->
            // Mark assets affected by old values
            markAffectedAssetsForScanProcessing(listOf(CustomerMapDto(
                id = existingMap.id,
                customerNbr = existingMap.customerNbr,
                assetClass = existingMap.assetClass,
                productId = existingMap.productId,
                serviceId = existingMap.serviceId!!,
                serviceDescription = existingMap.serviceDescription,
                annualRate = existingMap.annualRate?.toPlainString(),
                coverage = existingMap.coverage,
                quoteNbr = existingMap.quoteNbr,
                createdBy = existingMap.createdBy,
                updatedBy = existingMap.updatedBy,
                createdAt = existingMap.createdAt,
                updatedAt = existingMap.updatedAt
            )))
            
            // Mark assets affected by new values
            markAffectedAssetsForScanProcessing(listOf(newMap))
        }
        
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
                annualRate = existing.annualRate?.toPlainString(),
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