package com.r3.ncr.api.service

import com.r3.ncr.api.model.ServiceProvider
import com.r3.ncr.api.repository.ServiceProviderRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface ServiceProviderService {

    fun createServiceProvider(serviceProvider: ServiceProvider): String
    fun getServiceProviderById(serviceProviderId: String): ServiceProvider
    fun listActiveServiceProvider(pageable: Pageable): Page<ServiceProvider>
    fun deleteServiceProvider(serviceProviderId: String)
    fun updateServiceProvider(serviceProviderId: String, modifiedServiceProvider: ServiceProvider): ServiceProvider
}

@Service
class ServiceProviderServiceImpl(private val serviceProviderRepository: ServiceProviderRepository) : ServiceProviderService {

    override fun createServiceProvider(serviceProvider: ServiceProvider): String {
        if (serviceProviderRepository.findByProviderNbr(serviceProvider.providerNbr).isPresent)
            throw DataIntegrityViolationException("ServiceProvider either marked deleted or exists with serviceProviderNbr ${serviceProvider.providerNbr}")
        val savedServiceProvider = serviceProviderRepository.save(serviceProvider)
        return savedServiceProvider.id!!
    }

    override fun getServiceProviderById(serviceProviderId: String): ServiceProvider = serviceProviderRepository.findById(serviceProviderId).get()

    override fun listActiveServiceProvider(pageable: Pageable): Page<ServiceProvider> {
        return serviceProviderRepository.listActiveServiceProviderWithPagination(pageable)
    }

    override fun updateServiceProvider(serviceProviderId: String, modifiedServiceProvider: ServiceProvider): ServiceProvider {
        val serviceProvider = serviceProviderRepository.getOne(serviceProviderId)
        return serviceProviderRepository.save(
            serviceProvider.copy(
                providerName = modifiedServiceProvider.providerName,
                primaryEmail = modifiedServiceProvider.primaryEmail?:serviceProvider.primaryEmail,
                primaryPhone = modifiedServiceProvider.primaryPhone?:serviceProvider.primaryPhone,
                addressLine1 = modifiedServiceProvider.addressLine1?:serviceProvider.addressLine1,
                addressLine2 = modifiedServiceProvider.addressLine2?:serviceProvider.addressLine2,
                state = modifiedServiceProvider.state?:serviceProvider.state,
                city = modifiedServiceProvider.city?:serviceProvider.city,
                postalCode = modifiedServiceProvider.postalCode?:serviceProvider.postalCode,
                country = modifiedServiceProvider.country?:serviceProvider.country,
                updatedBy = modifiedServiceProvider.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun deleteServiceProvider(serviceProviderId: String) {
        serviceProviderRepository.findById(serviceProviderId).orElseThrow {
            error("ServiceProvider Id:$serviceProviderId  does not exist")
        }
        serviceProviderRepository.deleteServiceProvider(serviceProviderId)
    }

}