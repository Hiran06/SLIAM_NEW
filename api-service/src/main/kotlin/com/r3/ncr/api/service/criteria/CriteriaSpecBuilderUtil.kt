package com.r3.ncr.api.service.criteria

import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import org.springframework.data.jpa.domain.Specification
import java.util.*
import javax.persistence.criteria.Predicate

object CriteriaSpecBuilderUtil {

    fun buildAssetSpecification(assetRequestFilter: AssetRequestFilter?): Specification<Asset?> {
        return Specification<Asset?> { asset, cq, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("isdeleted"), false)))

            assetRequestFilter?.let{
                if (assetRequestFilter.status != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("status"), assetRequestFilter.status)))
                }

                if (assetRequestFilter.itemInstance != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("itemInstance"), assetRequestFilter.itemInstance)))
                }

                if (assetRequestFilter.productId != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("productId"), assetRequestFilter.productId)))
                }

                if (assetRequestFilter.manufacturer != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("manufacturer"), assetRequestFilter.manufacturer)))
                }

                if (assetRequestFilter.serialNbr != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("serialNbr"), assetRequestFilter.serialNbr)))
                }

                if (assetRequestFilter.retired != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("isretired"), assetRequestFilter.retired)))
                }

                if (assetRequestFilter.contractId != null) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                asset.join<Asset, Contract>("asset").get<Any>("id")
                            ).value(assetRequestFilter.contractId)
                        )
                    )
                }

                if (assetRequestFilter.atDestination != null) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.equal(asset.get<Any>("atDestination"), assetRequestFilter.atDestination)))
                }

            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    /*fun findByPagingCriteria(employeeName: String?, pageable: Pageable?): List<Asset?>? {
        val page: Page<*> = employeeDAO.findAll(Specification<Any?> { root, query, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()
            if (employeeName != null) {
                predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("employeeName"), employeeName)))
            }
            criteriaBuilder.and(*predicates.toTypedArray())
        }, pageable)
        page.totalElements // get total elements
        page.totalPages // get total pages
        return page.content // get List of Employee
    }*/

}
