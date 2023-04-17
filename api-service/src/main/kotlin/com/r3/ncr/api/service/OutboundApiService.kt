package com.r3.ncr.api.service

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.offledger.Address
import com.r3.ncr.api.dto.offledger.ValidateAddressRequest
import com.r3.ncr.api.dto.offledger.ValidateAddressResponse
import com.r3.ncr.api.model.*
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.client.ClientHttpRequestFactory
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate


interface OutboundApiService {

    fun validateCustomerSiteAddress(site: Site): ValidateAddressResponse?

}

@Service
class OutboundApiServiceImpl(@Value("\${validate-address-apikey}") val validateAddressAPIkey: String?, private val isDevEnv: Boolean?) : OutboundApiService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(OutboundApiServiceImpl::class.java)
    }

    override fun validateCustomerSiteAddress(site: Site): ValidateAddressResponse? {
        logger.info("validate site Address : $site")
        return if(!validateAddressAPIkey.isNullOrBlank()){
            val validateAddressAPIUrl = "https://addressvalidation.googleapis.com/v1:validateAddress?key=$validateAddressAPIkey"
            val restTemplate = RestTemplate(getClientHttpRequestFactory())
            val headers = HttpHeaders()
            if(isDevEnv == true){
                headers["x-referer"] = listOf("https://developers-dot-devsite-v2-prod.appspot.com") //Temporary hack for testing purpose to use google map web platform api keys, bcz of no PS-Dev account available at the moment
            }
            headers["Content-Type"] = listOf("application/json")

            val addressRequest = prepareAddressRequestPayload(site)
            val request: HttpEntity<ValidateAddressRequest> = HttpEntity(ValidateAddressRequest(addressRequest, site.previousResponseId), headers)
            restTemplate.postForObject(validateAddressAPIUrl, request, ValidateAddressResponse::class.java)
        }else{
            logger.warn("No APIKey configured for Google Address Validation Service")
            null
        }

    }


    private fun prepareAddressRequestPayload(site: Site): Address{
        val addressRequest = Address(
            regionCode = site.country,
            postalCode = site.postalCode,
            administrativeArea = site.province
        )
        if(site.addressLine1 != null){
            addressRequest.addressLines.add(site.addressLine1)
        }

        if(site.addressLine2 != null){
            addressRequest.addressLines.add(site.addressLine2)
        }

        if(site.city != null){
            addressRequest.addressLines.add(site.city)
        }

        if(site.state != null){
            addressRequest.addressLines.add(site.state)
        }

        if(site.province != null){
            addressRequest.addressLines.add(site.province)
        }

        if(site.county != null){
            addressRequest.addressLines.add(site.county)
        }
        return addressRequest
    }


    private fun getClientHttpRequestFactory(): ClientHttpRequestFactory {
        val timeout = 5000
        val clientHttpRequestFactory = HttpComponentsClientHttpRequestFactory()
        clientHttpRequestFactory.setConnectTimeout(timeout)
        return clientHttpRequestFactory
    }


}