package com.r3.ncr.api.service

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.StringValidity
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.PIDMaster
import com.r3.ncr.api.model.ServiceType
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import org.springframework.stereotype.Service
import java.math.BigDecimal

@Service
class CustomerMapValidator {

    companion object {

        fun validate(
            customerMapDto: CustomerMapDto,
            pidSet: Map<String, PIDMaster>,
            serviceSet: Map<String, ServiceType>,
            coverageSet: MutableSet<String>
        ): Boolean {
            val errorMessage = StringBuilder()
            try {
                errorMessage.append(listOf(
                    customerMapDto.assetClass.validate(
                        fieldName = "Class", mandatory = true, maxLen = 4
                    ),
                    customerMapDto.annualRate.validate(
                        fieldName = "Annual Rate", mandatory = true
                    ),
                    validateAnnualRate(
                        customerMapDto.annualRate!!
                    ),
                    customerMapDto.productId.validate(
                        fieldName = "Product Id",
                        maxLen = ProductIdValidation.maxLength,
                        minLen = ProductIdValidation.minLength
                    ),
                    validateProductID(
                        customerMapDto.productId!!, pidSet
                    ),
                    customerMapDto.serviceId.serviceNbr.validate(
                        fieldName = "ServiceID",
                        mandatory = true,
                        maxLen = ServiceNbrValidation.maxLength,
                        minLen = ServiceNbrValidation.minLength
                    ),
                    validateServiceID(
                        customerMapDto.serviceId.serviceNbr!!, serviceSet
                    ),
                    customerMapDto.serviceDescription.validate(
                        fieldName = "ServiceDescription", mandatory = true, maxLen = 132
                    ),
                    customerMapDto.customerNbr.validate(
                        fieldName = "Customer Nbr",
                        mandatory = true,
                        maxLen = CustomerNbrValidation.maxLength,
                        minLen = CustomerNbrValidation.minLength,
                        rules = CustomerNbrValidation.rules
                    ),
                    customerMapDto.coverage.validate(
                        fieldName = "Coverage", mandatory = false, maxLen = 15
                    ),
                    validateCoverage(
                        customerMapDto.coverage, coverageSet
                    ),
                    customerMapDto.quoteNbr.validate(
                        fieldName = "Quote Number", mandatory = true , maxLen = 16
                    ),
                    validateQuoteNumber(
                        customerMapDto.quoteNbr!!
                    )
                ).filter { it.message.isNotEmpty() }.joinToString { it.message })
            } catch (e: Exception) {
                throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
            }
            if (errorMessage.isNotBlank()) {
                throw RecordValidationFailedException(errorMessage.toString())
            }
            return true
        }

        fun formatAnnualRate(value: String): String {
            return value.replace(",", "")
        }

        private fun validateAnnualRate(annualRateStr: String): StringValidity {
            return try {
                val annualRate = formatAnnualRate(annualRateStr)
                if(annualRate.isBlank()) {
                    return StringValidity(false, "")
                }
                // Checking if the number contains a decimal point
                val hasDecimalPoint = annualRate.contains(".")

                // For numbers with decimal point, setting maxLen to 41 chars (40 digits + 1 decimal point)
                // For numbers without decimal point, setting it to only 40 chars
                val maxLength = if (hasDecimalPoint) 41 else 40

                if (annualRate.length > maxLength) {
                    return StringValidity(false, " # Annual Rate cannot exceed 40 characters in total length.")
                }
                val rate = annualRate.toBigDecimal()
                //checking if annualRate value is a positive number with at most 29 decimal places
                if (rate < BigDecimal.ZERO) {
                    StringValidity(false, " # Annual Rate value cannot be negative ")
                } else if(rate.scale() > 29) {
                    StringValidity(false, " # Annual Rate cannot have more than 29 decimal places.")
                } else {
                    StringValidity(true, "")
                }
            }catch (e: Exception) {
                StringValidity(false, " # Annual Rate must be a valid number.")
            }
        }

        private fun validateQuoteNumber(quoteNbr: String): StringValidity {
            if(quoteNbr.isBlank()) {
                return StringValidity(false, "")
            }
            val quoteNumberPattern = Regex("^\\d+-\\d+$")
            return if(quoteNbr.matches(quoteNumberPattern)) {
                StringValidity(true, "")
            }else{
                StringValidity(false ," # Quote Number is not in the correct format.")
            }
        }

        private fun validateCoverage(coverage: String?, coverageSet: MutableSet<String>): StringValidity {
            if(coverageSet.contains(coverage)){
                return StringValidity(true,"")
            }else{
                return StringValidity(false," # Coverage $coverage not found in Coverage Map.")
            }
        }

        fun isValidCoverageCode(coverage: String, coverageSet: Set<String>): Boolean{
            if(coverageSet.contains(coverage)) return true;
            return false;
        }

        private fun validateServiceID(serviceId: String, serviceSet: Map<String, ServiceType>): StringValidity {
            return if(serviceSet.contains(serviceId)){
                StringValidity(true,"")
            }else{
                StringValidity(false," # Service ID $serviceId not found.")
            }
        }

        private fun validateProductID(productId: String, pidSet: Map<String, PIDMaster>): StringValidity {
            return if(productId.trim().isBlank() || pidSet.contains(productId)){
                StringValidity(true,"")
            }else{
                StringValidity(false," # ProductId ID $productId not found.")
            }
        }
    }
}