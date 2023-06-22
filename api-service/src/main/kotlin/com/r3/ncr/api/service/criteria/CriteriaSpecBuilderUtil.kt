package com.r3.ncr.api.service.criteria

import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.springframework.data.jpa.domain.Specification
import java.util.*
import javax.persistence.criteria.CriteriaBuilder
import javax.persistence.criteria.Path
import javax.persistence.criteria.Predicate
import javax.persistence.criteria.Root

object CriteriaSpecBuilderUtil {
    val queryRegex = "[^a-z|^A-Z|^0-9|^\\s]"

    fun buildAssetSpecification(paramMap: Map<String, String>?): Specification<Asset?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            paramMap?.let {
                if (!paramMap["status"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("status"),
                                AssetStatus.valueOf(paramMap["status"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["itemInstance"].isNullOrEmpty()) {
                    predicates.add(
                        buildSearchCriteria(
                            root.get<String>("itemInstance"),
                            paramMap["itemInstance"],
                            criteriaBuilder
                        )
                    )
                }

                if (!paramMap["productId"].isNullOrEmpty()) {
                    predicates.add(
                        buildSearchCriteria(
                            root.get<String>("productId"),
                            paramMap["productId"],
                            criteriaBuilder
                        )
                    )
                }

                if (!paramMap["serialNbr"].isNullOrEmpty()) {
                    predicates.add(
                        buildSearchCriteria(
                            root.get<String>("serialNbr"),
                            paramMap["serialNbr"],
                            criteriaBuilder
                        )
                    )
                }

                if (!paramMap["retired"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("isretired"),
                                paramMap["retired"]!!.toBooleanVal()
                            )
                        )
                    )
                }

                if (!paramMap["contractId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Contract>("latestActiveContract").get<Any>("id")
                            ).value(paramMap["contractId"])
                        )
                    )
                }

                if (!paramMap["contractNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Contract>("latestActiveContract").get<Any>("contractNbr")
                            ).value(paramMap["contractNbr"])
                        )
                    )
                }

                if (!paramMap["customerId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Customer>("customer").get<Any>("id")
                            ).value(paramMap["customerId"])
                        )
                    )
                }

                if (!paramMap["siteId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Site>("site").get<Any>("id")
                            ).value(paramMap["siteId"])
                        )
                    )
                }

                if (!paramMap["ncrSiteId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Site>("site").get<Any>("ncrSiteId")
                            ).value(paramMap["ncrSiteId"])
                        )
                    )
                }

                if (!paramMap["customerNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Customer>("customer").get<Any>("customerNbr")
                            ).value(paramMap["customerNbr"])
                        )
                    )
                }

                if (!paramMap["atDestination"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("atDestination"),
                                paramMap["atDestination"]!!.toBooleanVal()
                            )
                        )
                    )
                }

                if (!paramMap["serviceMismatched"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("serviceMismatched"),
                                paramMap["serviceMismatched"]!!.toBooleanVal()
                            )
                        )
                    )
                }

                if (!paramMap["actionRequired"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("actionRequired"),
                                paramMap["actionRequired"]!!.toBooleanVal()
                            )
                        )
                    )
                }

                if (!paramMap["isMissingData"].isNullOrEmpty() && paramMap["isMissingData"]!!.toBooleanVal()) {
                    predicates.add(
                        criteriaBuilder.or(
                            criteriaBuilder.isNull(root.get<Any>("missingAttributes")),
                            criteriaBuilder.notEqual(root.get<Any>("missingAttributes"), "")
                        )
                    )
                }

                if (!paramMap["locationMismatched"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("locationMismatched"),
                                paramMap["locationMismatched"]!!.toBooleanVal()
                            )
                        )
                    )
                }

                if (!paramMap["siteStatus"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Asset, Site>("site").get<Any>("siteStatus")
                            ).value(SiteStatus.valueOf(paramMap["siteStatus"]!!))
                        )
                    )
                }

            }
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildContractSpecification(paramMap: Map<String, String>?): Specification<Contract?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            paramMap?.let {
                if (!paramMap["status"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("status"),
                                ContractStatus.valueOf(paramMap["status"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["contractNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("contractNbr"),
                                paramMap["contractNbr"]
                            )
                        )
                    )
                }

                if (!paramMap["customerId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Customer>("customer").get<Any>("id")
                            ).value(paramMap["customerId"])
                        )
                    )
                }

                if (!paramMap["customerNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Customer>("customer").get<Any>("customerNbr")
                            ).value(paramMap["customerNbr"])
                        )
                    )
                }

                if (!paramMap["assetId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Asset>("assets").get<Any>("id")
                            ).value(paramMap["assetId"])
                        )
                    )
                }

                if (!paramMap["assetSerialNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Asset>("assets").get<Any>("serialNbr")
                            ).value(paramMap["assetSerialNbr"])
                        )
                    )
                }

                if (!paramMap["assetProductId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Contract, Asset>("assets").get<Any>("productId")
                            ).value(paramMap["assetProductId"])
                        )
                    )
                }
            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildCustomerSpecification(customerRequestFilter: CustomerRequestFilter?): Specification<Customer?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            customerRequestFilter?.let {
                if (!customerRequestFilter.customerNbr.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("customerNbr"),
                                customerRequestFilter.customerNbr
                            )
                        )
                    )
                }

                if (!customerRequestFilter.customerName.isNullOrEmpty()) {
                    val regexReplace = criteriaBuilder.function(
                        "regexp_replace",
                        String::class.java,
                        root.get<String>("customerName"),
                        criteriaBuilder.literal(queryRegex),
                        criteriaBuilder.literal(""),
                        criteriaBuilder.literal("g")
                    )
                    predicates.add(
                        criteriaBuilder.like(
                            criteriaBuilder.function("lower", String::class.java, regexReplace),
                            "%${
                                customerRequestFilter.customerName?.toLowerCase()
                                    ?.replace(Regex(queryRegex), "")
                            }%"
                        )
                    )
                }

                if (!customerRequestFilter.searchKeyword.isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.or(
                            criteriaBuilder.like(
                                root.get("customerNbr"),
                                "%" + customerRequestFilter.searchKeyword + "%"
                            ),
                            criteriaBuilder.like(
                                root.get("customerName"),
                                "%" + customerRequestFilter.searchKeyword + "%"
                            )
                        )
                    )
                }

            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildSiteSpecification(paramMap: Map<String, String>?): Specification<Site?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            paramMap?.let {
                if (!paramMap["siteStatus"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("siteStatus"),
                                SiteStatus.valueOf(paramMap["siteStatus"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["ncrSiteId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("ncrSiteId"),
                                paramMap["ncrSiteId"]
                            )
                        )
                    )
                }

                if (!paramMap["branchNo"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("branchNo"),
                                paramMap["branchNo"]
                            )
                        )
                    )
                }

                if (!paramMap["customerId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Site, Customer>("customer").get<Any>("id")
                            ).value(paramMap["customerId"])
                        )
                    )
                }

                if (!paramMap["customerNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.`in`(
                                root.join<Site, Customer>("customer").get<Any>("customerNbr")
                            ).value(paramMap["customerNbr"])
                        )
                    )
                }
            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildEntitlementSpecification(paramMap: Map<String, String>?): Specification<Entitlement?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isactive"), true)))
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get<Any>("isdeleted"), false)))

            paramMap?.let {
                if (!paramMap["serviceStatus"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("serviceStatus"),
                                ServiceStatus.valueOf(paramMap["serviceStatus"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["serviceNbr"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("serviceNbr"),
                                paramMap["serviceNbr"]
                            )
                        )
                    )
                }

                if (!paramMap["assetId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("assetId"),
                                paramMap["assetId"]
                            )
                        )
                    )
                }

                if (!paramMap["contractId"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("contractId"),
                                paramMap["contractId"]
                            )
                        )
                    )
                }

            }
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildFileUploadLogSpecification(paramMap: Map<String, String>?): Specification<FileUploadLog?> {
        return Specification { root, cq, criteriaBuilder ->
            val predicates: MutableList<Predicate> = ArrayList()

            cq.orderBy(criteriaBuilder.desc(root.get<Any>("uploadedAt")))
            paramMap?.let {
                if (!paramMap["progressStatus"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("progressStatus"),
                                FileUploadStatus.valueOf(paramMap["progressStatus"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["fileType"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("fileType"),
                                FileType.valueOf(paramMap["fileType"]!!)
                            )
                        )
                    )
                }

                if (!paramMap["srcFile"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("srcFile"),
                                paramMap["srcFile"]
                            )
                        )
                    )
                }

                if (!paramMap["id"].isNullOrEmpty()) {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.equal(
                                root.get<Any>("id"),
                                paramMap["id"]
                            )
                        )
                    )
                }
            }
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildSearchCriteria(
        path: Path<String>,
        searchFor: String?,
        criteriaBuilder: CriteriaBuilder
    ): Predicate {
        val regexReplace = criteriaBuilder.function(
            "regexp_replace",
            String::class.java,
            path,
            criteriaBuilder.literal(queryRegex),
            criteriaBuilder.literal(""),
            criteriaBuilder.literal("g")
        )
        return criteriaBuilder.like(
            criteriaBuilder.function("lower", String::class.java, regexReplace),
            "%${
                searchFor?.toLowerCase()?.replace(Regex(queryRegex), "")
            }%"
        )
    }

}