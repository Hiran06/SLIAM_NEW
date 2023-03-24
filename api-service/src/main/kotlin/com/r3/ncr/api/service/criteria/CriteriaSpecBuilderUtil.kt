package com.r3.ncr.api.service.criteria

import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.dto.filter.ContractRequestFilter
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import org.springframework.data.jpa.domain.Specification
import java.time.LocalDate
import java.util.*
import javax.persistence.criteria.Predicate

object CriteriaSpecBuilderUtil {

    fun buildAssetSpecification(assetRequestFilter: AssetRequestFilter?): Specification<Asset?> {
        return Specification<Asset?> { root, cq, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            assetRequestFilter?.let{
                if (assetRequestFilter.status != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("status"), assetRequestFilter.status)))
                }

                if (!assetRequestFilter.itemInstance.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("itemInstance"), assetRequestFilter.itemInstance)))
                }

                if (!assetRequestFilter.productId.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("productId"), assetRequestFilter.productId)))
                }

                if (!assetRequestFilter.manufacturer.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("manufacturer"), assetRequestFilter.manufacturer)))
                }

                if (!assetRequestFilter.serialNbr.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("serialNbr"), assetRequestFilter.serialNbr)))
                }

                if (assetRequestFilter.retired != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isretired"), assetRequestFilter.retired)))
                }

                if (!assetRequestFilter.contractId.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Contract>("contracts").get<Any>("id")
                            ).value(assetRequestFilter.contractId)
                        )
                    )
                }

                if (!assetRequestFilter.customerId.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Customer>("customer").get<Any>("id")
                            ).value(assetRequestFilter.customerId)
                        )
                    )
                }

                if (assetRequestFilter.atDestination != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("atDestination"), assetRequestFilter.atDestination)))
                }

            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildContractSpecification(contractRequestFilter: ContractRequestFilter?): Specification<Contract?> {
        return Specification<Contract?> { root, cq, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            contractRequestFilter?.let{
                if (contractRequestFilter.status != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("status"), contractRequestFilter.status)))
                }

                if (!contractRequestFilter.contractNbr.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("contractNbr"), contractRequestFilter.contractNbr)))
                }

                if (contractRequestFilter.category != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("category"), contractRequestFilter.category)))
                }

                if (!contractRequestFilter.ncrId.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("ncrId"), contractRequestFilter.ncrId)))
                }

                if (contractRequestFilter.status != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("status"), contractRequestFilter.status)))
                }

                if (contractRequestFilter.startDate != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.greaterThanOrEqualTo(root.get<LocalDate>("startDate"), contractRequestFilter.startDate)))
                }

                if (contractRequestFilter.endDate != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.lessThanOrEqualTo(root.get<LocalDate>("endDate"), contractRequestFilter.endDate)))
                }

                if (!contractRequestFilter.customerId.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Customer>("customer").get<Any>("id")
                            ).value(contractRequestFilter.customerId)
                        )
                    )
                }

                if (!contractRequestFilter.assetId.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Asset>("assets").get<Any>("id")
                            ).value(contractRequestFilter.assetId)
                        )
                    )
                }
            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildCustomerSpecification(customerRequestFilter: CustomerRequestFilter?): Specification<Customer?> {
        return Specification<Customer?> { root, cq, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            customerRequestFilter?.let{
                if (!customerRequestFilter.customerNbr.isNullOrEmpty()) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("customerNbr"), customerRequestFilter.customerNbr)))
                }

                if (customerRequestFilter.customerName != null) {
                    predicates.add(criteriaBuilder.like(root.get("customerName"), "%" + customerRequestFilter.customerName + "%"))
                }

                if (customerRequestFilter.searchKeyword != null){
                        predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(root.get("customerNbr"), "%" + customerRequestFilter.searchKeyword + "%"),
                            criteriaBuilder.like(root.get("customerName"), "%" + customerRequestFilter.searchKeyword + "%"))
                        )
                }

            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

}