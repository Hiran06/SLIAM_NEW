package com.r3.ncr.api.service.criteria

import com.r3.ncr.api.dto.filter.CustomerMapFilter
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.enumValueOfOrNull
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.ManualUpdateAction
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.model.enum.SortOrder
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import jakarta.persistence.criteria.*
import org.springframework.data.jpa.domain.Specification
import java.time.LocalDate
import java.time.LocalDateTime


object CriteriaSpecBuilderUtil {
    private const val queryRegex = "[^a-z|^A-Z|^0-9|^\\s]"

    fun buildAssetSpecification(paramMap: Map<String, String>): Specification<Asset?> {
        val customerColumns = arrayOf("customerNbr", "customerName")
        val siteColumns = arrayOf("ncrSiteId", "name", "branchNo", "addressLine1", "city", "state")

        return Specification { root, criteriaQuery, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            val booleanFields = arrayOf(
                "serviceMismatched",
                "autoUpdated",
                "autoMoved",
                "updateFrozen",
                "requireContract",
                "missingAttributes",
                "locationMismatched",
                "isactive"
            )
            
            val likeFields = arrayOf("itemInstance", "productId", "serialNbr")

            val normalizedMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        "status" -> enumValueOfOrNull<AssetStatus>(it.value)
                        in booleanFields -> it.value.toBooleanVal()                      
                        else -> null
                    }
                } else "" to null
            }

            prepareEqualCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            val normalizedLikeMap = paramMap.entries.associate { entry ->
                if (!entry.value.isNullOrBlank()) {
                    entry.key to when (entry.key) {
                        in likeFields -> entry.value
                        else -> null
                    }
                } else "" to null
            }

            prepareLikeCriteria(
                paramMap = normalizedLikeMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareCriteriaGenerics<Asset, Site>(
                primaryAttribute = "site",
                paramMap = mapOf<String, Any?>(
                    "id" to paramMap["siteId"],
                    "ncrSiteId" to paramMap["ncrSiteId"],
                    "siteStatus" to enumValueOfOrNull<SiteStatus>(paramMap["siteStatus"])
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareCriteriaGenerics<Asset, Contract>(
                primaryAttribute = "latestActiveContract",
                paramMap = mapOf<String, Any?>(
                    "id" to paramMap["contractId"],
                    "contractNbr" to paramMap["contractNbr"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaGenerics<Asset, Customer>(
                primaryAttribute = "customer",
                paramMap = mapOf<String, Any?>(
                    "id" to paramMap["customerId"],
                    "customerNbr" to paramMap["customerNbr"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            if(!paramMap["sortBy"].isNullOrBlank()) {
                val sortBy = paramMap["sortBy"]
                val sortOrder = paramMap["sortOrder"]

                if(customerColumns.contains(sortBy)) {
                    prepareOrderByClauseForJoinTable<Asset, Customer>(
                        criteriaQuery = criteriaQuery,
                        root = root,
                        criteriaBuilder = criteriaBuilder,
                        sortByCol = sortBy,
                        sortOrder = sortOrder,
                        primaryAttribute = "customer"
                    )
                }else if(siteColumns.contains(sortBy)) {
                    prepareOrderByClauseForJoinTable<Asset, Site>(
                        criteriaQuery = criteriaQuery,
                        root = root,
                        criteriaBuilder = criteriaBuilder,
                        sortByCol = sortBy,
                        sortOrder = sortOrder,
                        primaryAttribute = "site"
                    )
                }else{
                    prepareOrderBy(sortBy, sortOrder, root, criteriaQuery!!, criteriaBuilder)
                }
            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildContractSpecification(paramMap: Map<String, String>): Specification<Contract?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            val booleanFields = arrayOf("autoUpdated")            
            val likeFields = arrayOf("contractNbr", "contractModifier", "serialNbr")
            val normalizedMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        "status" -> enumValueOfOrNull<ContractStatus>(it.value)
                        in booleanFields -> it.value.toBooleanVal()                        
                        else -> null
                    }
                } else "" to null
            }

            prepareEqualCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            val normalizedLikeMap = paramMap.entries.associate { entry ->
                if (!entry.value.isNullOrBlank()) {
                    entry.key to when (entry.key) {
                        in likeFields -> entry.value
                        else -> null
                    }
                } else "" to null
            }

            prepareLikeCriteria(
                paramMap = normalizedLikeMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaGenerics<Contract, Customer>(
                primaryAttribute = "customer",
                paramMap = mapOf<String, Any?>(
                    "id" to paramMap["customerId"],
                    "customerNbr" to paramMap["customerNbr"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareCriteriaGenerics<Contract, ContractAssets>(
                primaryAttribute = "assets",
                paramMap = mapOf<String, Any?>(
                    "assetId" to paramMap["assetId"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildCustomerMapAuditLogSpecification(paramMap: Map<String, String>): Specification<CustomerMapAuditLog?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            val primaryAttribute = arrayListOf("customerNbr", "assetClass", "serviceNbr")
            val stringFields = arrayOf("coverage", "quoteNbr", "uploadedBy", "executionStatus")

            val normalizedEqualsMap = paramMap.entries.associate {
                it.key to when (it.key) {
                    in primaryAttribute -> it.value
                    else -> null
                }
            }

            prepareEqualCriteria(
                paramMap = normalizedEqualsMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            val productIdVal = if (paramMap["productId"].isNullOrBlank()) "" else paramMap["productId"]
            predicates.add(
                criteriaBuilder.and(
                    criteriaBuilder.equal(
                        root.get<Any>("productId"),
                        "$productIdVal"
                    )
                )
            )

            if (!paramMap["uploadedAt"].isNullOrBlank()) {
                predicates.add(
                    criteriaBuilder.like(
                        criteriaBuilder.function(
                            "TO_CHAR",
                            String::class.java,
                            root.get<LocalDateTime>("uploadedAt"),
                            criteriaBuilder.literal("YYYY-MM-DD")
                        ),
                        "%${paramMap["uploadedAt"]}%"
                    )
                )
            }

            val normalizedLikeMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        in stringFields -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareLikeCriteria(
                paramMap = normalizedLikeMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildCustomerSpecification(customerRequestFilter: CustomerRequestFilter): Specification<Customer?> {
        return Specification { root, criteriaQuery, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()
            val sortBy = customerRequestFilter.sortBy
            val sortOrder = customerRequestFilter.sortOrder

            prepareOrderBy(sortBy, sortOrder, root, criteriaQuery!!, criteriaBuilder)

            if (!customerRequestFilter.customerNbr.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            root.get("customerNbr"),
                            "%" + customerRequestFilter.customerNbr.toString() + "%"
                        )
                    )
                )
            }

            if (customerRequestFilter.mcns != null) {
                predicates.add(root.get<Any>("customerNbr").`in`(customerRequestFilter.mcns))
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
                            customerRequestFilter.customerName.lowercase()
                                .replace(Regex(queryRegex), "")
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

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildCustomerMapSpecification(customerMapFilter: CustomerMapFilter): Specification<AssetClassServiceMap?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            predicates.add(
                criteriaBuilder.and(
                    criteriaBuilder.equal(
                        root.get<Any>("isdeleted"),
                        customerMapFilter.isDeleted
                    )
                )
            )

            if (!customerMapFilter.assetClass.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("assetClass")),
                            "%" + customerMapFilter.assetClass.lowercase() + "%"
                        )
                    )
                )
            }
            if (!customerMapFilter.productId.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("productId")),
                            "%" + customerMapFilter.productId.lowercase() + "%"
                        )
                    )
                )
            }
            if (customerMapFilter.hasProductId != null) {
                predicates.add(
                    if (customerMapFilter.hasProductId == "false") {
                        criteriaBuilder.or(
                            criteriaBuilder.isNull(root.get<String>("productId")),
                            criteriaBuilder.equal(root.get<String>("productId"), "")
                        )
                    } else {
                        criteriaBuilder.and(
                            criteriaBuilder.isNotNull(root.get<String>("productId")),
                            criteriaBuilder.notEqual(root.get<String>("productId"), "")
                        )
                    }
                )
            }
            if (!customerMapFilter.coverage.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("coverage")),
                            "%" + customerMapFilter.coverage.lowercase() + "%"
                        )
                    )
                )
            }
            if (!customerMapFilter.customerNbr.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("customerNbr")),
                            "%" + customerMapFilter.customerNbr.lowercase() + "%"
                        )
                    )
                )
            }
            if (!customerMapFilter.quoteNbr.isNullOrEmpty()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("quoteNbr")),
                            "%" + customerMapFilter.quoteNbr.lowercase() + "%"
                        )
                    )
                )
            }

            prepareLikeCriteriaGenerics<AssetClassServiceMap, ServiceType>(
                primaryAttribute = "serviceId",
                paramMap = mapOf<String, Any?>(
                    "serviceNbr" to customerMapFilter.serviceId,
                    "serviceType" to customerMapFilter.serviceType
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildSiteSpecification(paramMap: Map<String, String>): Specification<Site?> {
        return Specification { root, criteriaQuery, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            val stringFields = arrayOf("siteStatus", "ncrSiteId", "branchNo")
            val normalizedMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        "siteStatus" -> enumValueOfOrNull<SiteStatus>(it.value)
                        in stringFields -> it.value
                        else -> null
                    }
                } else "" to null
            }

            // Only Active Sites
            prepareNotEqualCriteria(
                paramMap = mapOf(Pair("accountSiteStatusCode", AccountSiteStatus.I)),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareEqualCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareCriteriaGenerics<Site, Customer>(
                primaryAttribute = "customer",
                paramMap = mapOf<String, Any?>(
                    "id" to paramMap["customerId"],
                    "customerNbr" to paramMap["customerNbr"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            if(!paramMap["sortBy"].isNullOrBlank()) {
                val sortBy = paramMap["sortBy"]
                val sortOrder = paramMap["sortOrder"]

                prepareOrderBy(sortBy, sortOrder, root, criteriaQuery!!, criteriaBuilder)
            }

            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    fun buildEntitlementSpecification(paramMap: Map<String, String>): Specification<Entitlement?> {
        return Specification { root, _, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            val stringParams = arrayOf("serviceStatus", "serviceNbr", "assetId", "contractId")
            val normalizedMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        "serviceStatus" -> enumValueOfOrNull<ServiceStatus>(it.value)
                        in stringParams -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareEqualCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )


            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    val MANUAL_UPDATE_REQUEST_FIELD_PATHS = linkedMapOf(
        "requester" to "requester",
        "requestDate" to "requestDate",
        "updatedAt" to "updatedAt",
        "closeDate" to "closeDate",
        "actionType" to "actionType",
        "status" to "status",
        "newSiteNbr" to "newSiteNbr",
        "customerNbr" to "asset.customer.customerNbr",
        "customerName" to "asset.customer.customerName",
        "productId" to "asset.productId",
        "serialNbr" to "asset.serialNbr",
        "serviceTag" to "asset.serviceTag",
        "currentSiteNbr" to "asset.site.ncrSiteId",
    )

    fun buildManualUpdateRequestSpecification(filters: Map<String, String> = emptyMap()): Specification<ManualUpdateRequest?> {
        return Specification { root, _, criteriaBuilder ->
            root.join<ManualUpdateRequest, Asset>("asset", JoinType.LEFT)
                .also { asset ->
                    asset.join<Asset, Customer>("customer", JoinType.LEFT)
                    asset.join<Asset, Site>("site", JoinType.LEFT)
                }

            val predicates = mutableListOf<Predicate>()
            filters.forEach { (fieldName, rawValue) ->
                val path = MANUAL_UPDATE_REQUEST_FIELD_PATHS[fieldName] ?: return@forEach
                val value = rawValue.trim()
                if (value.isEmpty()) return@forEach
                val field = resolveManualUpdateRequestPath(root, path)
                when (field.javaType) {
                    String::class.java -> predicates.add(
                        criteriaBuilder.like(criteriaBuilder.lower(field as Expression<String>), "%${value.lowercase()}%")
                    )
                    ManualUpdateAction::class.java, ManualUpdateStatus::class.java -> {
                        val matches = field.javaType.enumConstants.filter {
                            (it as Enum<*>).name.contains(value, ignoreCase = true)
                        }
                        predicates.add(if (matches.isEmpty()) criteriaBuilder.disjunction() else field.`in`(matches))
                    }
                    LocalDate::class.java -> predicates.add(
                        criteriaBuilder.like(
                            criteriaBuilder.function(
                                "TO_CHAR",
                                String::class.java,
                                field,
                                criteriaBuilder.literal("YYYY-MM-DD")
                            ),
                            "%$value%"
                        )
                    )
                }
            }
            if (predicates.isEmpty()) criteriaBuilder.conjunction()
            else criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    private fun resolveManualUpdateRequestPath(root: Root<*>, path: String): Path<*> {
        val segments = path.split(".")
        var from: From<*, *> = root
        segments.dropLast(1).forEach { segment ->
            from = from.joins.firstOrNull { it.attribute.name == segment }
                ?: from.join<Any, Any>(segment, JoinType.LEFT)
        }
        return from.get<Any>(segments.last())
    }

    fun buildFileUploadLogSpecification(paramMap: Map<String, String>): Specification<FileUploadLog?> {
        return Specification { root, cq, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()

            if(paramMap["sortBy"].isNullOrBlank()){
                cq.orderBy(criteriaBuilder.desc(root.get<Any>("uploadedAt")))
            }else{
                val sortBy = paramMap["sortBy"]
                val sortOrder = paramMap["sortOrder"]
                prepareOrderBy(sortBy, sortOrder, root, cq!!, criteriaBuilder)
            }

            val params = arrayOf("progressStatus", "fileType", "id", "action")
            val normalizedMap = paramMap.entries.associate {
                if (!it.value.isNullOrBlank()) {
                    it.key to when (it.key) {
                        "progressStatus" -> enumValueOfOrNull<FileUploadStatus>(it.value)
                        "fileType" -> it.value.split(",")
                            .mapNotNull { enumValueOfOrNull<FileType>(it.trim()) }
                        "action" -> enumValueOfOrNull<FileImpexAction>(it.value)
                        in params -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareEqualAndInCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    private fun prepareEqualAndInCriteria(
        paramMap: Map<String, Any?>,
        root: Root<FileUploadLog?>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (key, value) ->

            when (value) {

                is List<*> -> {
                    if (value.isNotEmpty()) {
                        predicates.add(root.get<Any>(key).`in`(value))
                    }
                }

                null -> Unit

                else -> {
                    predicates.add(criteriaBuilder.equal(root.get<Any>(key), value))
                }
            }
        }
    }

    private fun prepareEqualCriteria(
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (param, paramVal) ->
            if ((paramVal !is String && paramVal != null) || (paramVal is String && !paramVal.isNullOrBlank())) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.equal(
                            root.get<Any>(param),
                            paramVal
                        )
                    )
                )
            }
        }
    }

    private fun prepareNotEqualCriteria(
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (param, paramVal) ->
            if ((paramVal !is String && paramVal != null) || (paramVal is String && !paramVal.isNullOrBlank())) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.notEqual(
                            root.get<Any>(param),
                            paramVal
                        )
                    )
                )
            }
        }
    }

    private fun prepareLikeCriteria(
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (param, paramVal) ->
            if (paramVal is String && !paramVal.isNullOrBlank()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(criteriaBuilder.lower(
                            root.get(param)),
                            "%${paramVal.lowercase()}%"
                        )
                    )
                )
            }
        }
    }

    private fun <P : Any, C : Any> prepareCriteriaGenerics(
        primaryAttribute: String,
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (paramKey, paramVal) ->
            if ((paramVal !is String && paramVal != null) || (paramVal is String && !paramVal.isNullOrBlank())) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.`in`(
                            root.join<P, C>(primaryAttribute).get<Any>(paramKey)
                        ).value(paramVal)
                    )
                )
            }
        }
    }

    private fun <P : Any, C : Any> prepareLikeCriteriaGenerics(
        primaryAttribute: String,
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (paramKey, paramVal) ->
            if (paramVal is String && paramVal.isNotBlank()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.join<P, C>(primaryAttribute).get<String>(paramKey)),
                            "%${paramVal.lowercase()}%"
                        )
                    )
                )
            }
        }
    }


    private fun buildSearchCriteria(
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
                searchFor?.lowercase()?.replace(Regex(queryRegex), "")
            }%"
        )
    }

    private fun prepareOrderByForDateWithNullsFirstInAscOrder(
        sortBy: String,
        sortOrder: String?,
        root: Root<*>,
        criteriaQuery: CriteriaQuery<*>,
        criteriaBuilder: CriteriaBuilder
    ) {
        if (sortOrder == SortOrder.ASCENDING.value)
            criteriaQuery.orderBy(
                criteriaBuilder.asc(
                    criteriaBuilder.coalesce(
                        root.get<LocalDateTime>(sortBy),
                        LocalDateTime.of(1, 1, 1, 0, 0, 0)
                    )
                )
            )
        else
            criteriaQuery.orderBy(
                criteriaBuilder.desc(
                    criteriaBuilder.coalesce(
                        root.get<LocalDateTime>(sortBy),
                        LocalDateTime.of(1, 1, 1, 0, 0, 0)
                    )
                )
            )
    }

    private fun <P : Any, C : Any> prepareOrderByClauseForJoinTable(
        criteriaQuery: CriteriaQuery<*>,
        root: Root<*>,
        criteriaBuilder: CriteriaBuilder,
        sortByCol: String?,
        primaryAttribute: String,
        sortOrder: String?
    ) {
        if (sortOrder == SortOrder.ASCENDING.value) {
            criteriaQuery.orderBy(criteriaBuilder.asc(root.join<P, C>(primaryAttribute).get<Any>(sortByCol)))
        } else
            criteriaQuery.orderBy(criteriaBuilder.desc(root.join<P, C>(primaryAttribute).get<Any>(sortByCol)))
    }

    private fun prepareOrderBy(
        sortBy: String?,
        sortOrder: String?,
        root: Root<*>,
        criteriaQuery: CriteriaQuery<*>,
        criteriaBuilder: CriteriaBuilder
    ) {
        if (sortOrder == SortOrder.ASCENDING.value)
            criteriaQuery.orderBy(
                criteriaBuilder.asc(
                    root.get<Any>(sortBy)
                )
            )
        else
            criteriaQuery.orderBy(
                criteriaBuilder.desc(
                    root.get<Any>(sortBy)
                )
            )
    }

    private fun <P : Any, C : Any>  prepareLikeCriteriaForSiteTable(
        primaryAttribute: String,
        paramMap: Map<String, Any?>,
        addressColumns: List<String>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (paramKey, paramVal) ->
            if (paramVal is String && paramVal.isNotBlank()) {
                if (paramKey.equals("address")) {
                    val orPredicates = emptyList<Predicate>().toMutableList()
                    addressColumns.forEach {
                        orPredicates.add(criteriaBuilder.like(
                            criteriaBuilder.lower(
                                root.join<P, C>(primaryAttribute).get<String>(it)
                            ),
                            "%${paramVal.lowercase()}%"
                        ))
                    }
                    predicates.add(
                        criteriaBuilder.and(criteriaBuilder.or(*orPredicates.toTypedArray()))
                    )
                } else {
                    predicates.add(
                        criteriaBuilder.and(
                            criteriaBuilder.like(
                                criteriaBuilder.lower(root.join<P, C>(primaryAttribute).get<String>(paramKey)),
                                "%${paramVal.lowercase()}%"
                            )
                        )
                    )
                }
            }
        }
    }

    fun buildServiceTagUpdatesSpecification(paramMap: Map<String, String>): Specification<ServiceTagUpdates?> {
        return Specification { root, criteriaQuery, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()
            addSortingForServiceTagUpdates(paramMap, criteriaQuery, criteriaBuilder, root)

            if(paramMap["status"] != null) {
                prepareEqualCriteria(
                    paramMap = mapOf(
                        "status" to enumValueOfOrNull<ServiceTagUpdates.ServiceTagUpdateStatus>(paramMap["status"])
                    ),
                    root = root,
                    predicates = predicates,
                    criteriaBuilder = criteriaBuilder
                )
            }
            if(paramMap["recentlyUpdated"] != null) {
                val recentlyUpdated = paramMap["recentlyUpdated"]?.toBooleanVal()
                if(recentlyUpdated == true) {
                    val betweenPredicate1 = prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateRequestTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    )
                    val betweenPredicate2 = prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateCompleteTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    )
                    if(betweenPredicate1 != null && betweenPredicate2 != null) {
                        predicates.add(criteriaBuilder.or(betweenPredicate1, betweenPredicate2))
                    }
                } else {
                    val notBetweenPredicate1 = criteriaBuilder.not(prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateRequestTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    ))
                    val notBetweenPredicate2 = criteriaBuilder.not(prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateCompleteTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    ))
                    if(notBetweenPredicate1 != null && notBetweenPredicate2 != null) {
                        predicates.add(criteriaBuilder.and(notBetweenPredicate1, notBetweenPredicate2))
                    }
                }
            }

            val dateParams = arrayOf("updateRequestTimestamp", "updateCompleteTimestamp")

            val dateParamMap = paramMap.entries.associate {
                if (it.value.isNotBlank()) {
                    it.key to when (it.key) {
                        in dateParams -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareDateComparisonLikeCriteria(
                paramMap = dateParamMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )
            /*if (paramMap["updateRequestTimestamp"] != null) {
                val parsedDate = LocalDateTime.parse(
                    paramMap["updateRequestTimestamp"],
                    DateTimeFormatter.ofPattern("dd/MM/yyyy-HH:mm:ss")
                ).truncatedTo(ChronoUnit.SECONDS)
                val betweenPredicate = prepareBetweenCriteria(
                    paramMap = mapOf<String, Pair<*, *>>(
                        "updateRequestTimestamp" to (parsedDate to parsedDate.plusSeconds(1))
                    ),
                    root = root,
                    criteriaBuilder = criteriaBuilder
                )
                if(betweenPredicate != null)
                    predicates.add(betweenPredicate)
            }

            if (paramMap["updateCompleteTimestamp"] != null) {
                val parsedDate = LocalDateTime.parse(
                    paramMap["updateCompleteTimestamp"],
                    DateTimeFormatter.ofPattern("dd/MM/yyyy-HH:mm:ss")
                ).truncatedTo(ChronoUnit.SECONDS)
                val betweenPredicate = prepareBetweenCriteria(
                    paramMap = mapOf<String, Pair<*, *>>(
                        "updateCompleteTimestamp" to (parsedDate to parsedDate.plusSeconds(1))
                    ),
                    root = root,
                    criteriaBuilder = criteriaBuilder
                )
                if(betweenPredicate != null)
                    predicates.add(betweenPredicate)
            }*/

            val stringParams = arrayOf("oldServiceTag", "newServiceTag", "updateRequestedBy")
            val normalizedMap = paramMap.entries.associate {
                if (it.value.isNotBlank()) {
                    it.key to when (it.key) {
                        in stringParams -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareLikeCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaGenerics<ServiceTagUpdates, Asset>(
                primaryAttribute = "asset",
                paramMap = mapOf<String, Any?>(
                    "productId" to paramMap["productId"],
                    "serialNbr" to paramMap["serialNbr"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaForChainedRelations<ServiceTagUpdates, Asset, Customer>(
                primaryAttribute = "asset",
                secondaryAttribute = "customer",
                paramMap = mapOf<String, Any?>(
                    "customerNbr" to paramMap["customerNbr"],
                    "customerName" to paramMap["customerName"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    private fun prepareDateComparisonLikeCriteria(
        paramMap: Map<String, String?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (param, paramVal) ->
            if(paramVal != null) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.function(
                                "TO_CHAR",
                                String::class.java,
                                root.get<Any>(param),
                                criteriaBuilder.literal("DD/MM/YYYY")
                            ),
                            "%${paramVal}%"
                        )
                    )
                )
            }
        }
    }

    private fun addSortingForServiceTagUpdates(
        paramMap: Map<String, String>,
        criteriaQuery: CriteriaQuery<*>,
        criteriaBuilder: CriteriaBuilder,
        root: Root<ServiceTagUpdates?>
    )  {
        val serviceTagUpdatesTableColumns = arrayOf("oldServiceTag", "newServiceTag", "updateRequestedBy", "updateRequestTimestamp", "updateCompleteTimestamp", "status")
        val assetTableColumns = arrayOf("serialNbr", "productId")
        val customerTableColumns = arrayOf("customerNbr", "customerName")

        val sortBy = paramMap["sortBy"]
        val sortOrder = paramMap["sortOrder"]
        if (serviceTagUpdatesTableColumns.contains(sortBy)) {
            if (sortBy == "updateRequestTimestamp" || sortBy == "updateCompleteTimestamp") {
                prepareOrderByForDateWithNullsFirstInAscOrder(sortBy, sortOrder, root, criteriaQuery, criteriaBuilder)
            } else {
                prepareOrderBy(sortBy, sortOrder, root, criteriaQuery, criteriaBuilder)
            }
        } else {
            if (assetTableColumns.contains(sortBy)) {
                prepareOrderByClauseForJoinTable<ServiceTagUpdates, Asset>(
                    criteriaQuery = criteriaQuery,
                    root = root,
                    criteriaBuilder = criteriaBuilder,
                    sortByCol = sortBy,
                    sortOrder = sortOrder,
                    primaryAttribute = "asset"
                )
            } else if (customerTableColumns.contains(sortBy)) {
                prepareOrderByClauseForChainedJoinTable< ServiceTagUpdates, Asset, Customer>(
                    criteriaQuery = criteriaQuery,
                    root = root,
                    criteriaBuilder = criteriaBuilder,
                    sortByCol = sortBy,
                    sortOrder = sortOrder,
                    primaryAttribute = "asset",
                    secondaryAttribute = "customer"
                )
            }
        }
    }

    private fun <A,B,C> prepareOrderByClauseForChainedJoinTable(
        criteriaQuery: CriteriaQuery<*>,
        root: Root<*>,
        criteriaBuilder: CriteriaBuilder,
        sortByCol: String?,
        sortOrder: String?,
        primaryAttribute: String,
        secondaryAttribute: String
    ) {
        if (sortOrder == SortOrder.ASCENDING.value) {
            criteriaQuery.orderBy(criteriaBuilder.asc(root.join<A,B>(primaryAttribute).join<B, C>(secondaryAttribute).get<Any>(sortByCol)))
        } else
            criteriaQuery.orderBy(criteriaBuilder.desc(root.join<A,B>(primaryAttribute).join<B, C>(secondaryAttribute).get<Any>(sortByCol)))
    }

    private fun <A,B,C> prepareLikeCriteriaForChainedRelations(
        primaryAttribute: String,
        secondaryAttribute: String,
        paramMap: Map<String, Any?>,
        root: Root<*>,
        predicates: MutableList<Predicate>,
        criteriaBuilder: CriteriaBuilder
    ) {
        paramMap.forEach { (paramKey, paramVal) ->
            if (paramVal is String && paramVal.isNotBlank()) {
                predicates.add(
                    criteriaBuilder.and(
                        criteriaBuilder.like(
                            criteriaBuilder.lower(root.join<A,B>(primaryAttribute).join<B, C>(secondaryAttribute).get(paramKey)),
                            "%${paramVal.lowercase()}%"
                        )
                    )
                )
            }
        }
    }

    private fun prepareBetweenCriteria(
        paramMap: Map<String, Any?>,
        root: Root<*>,
        criteriaBuilder: CriteriaBuilder
    ): Predicate? {
        paramMap.forEach { (param, rangeVal) ->
            if (rangeVal is Pair<*, *>) {
                val from = rangeVal.first
                val to = rangeVal.second
                if(from is Comparable<*> && to is Comparable<*> && from::class == to::class )
                    return criteriaBuilder.and(
                        criteriaBuilder.between(
                            root.get(param),
                            from as Comparable<Any>,
                            to as Comparable<Any>
                        )
                    )

            } else {
                throw IllegalArgumentException("Incompatible or non-comparable range values for field: $param")
            }
        }
        return null
    }

    fun buildSiteNameUpdatesSpecification(paramMap: Map<String, String>): Specification<SiteNameUpdates?> {
        return Specification { root, criteriaQuery, criteriaBuilder ->
            val predicates = mutableListOf<Predicate>()
            addSortingForSiteNameUpdates(paramMap, criteriaQuery, criteriaBuilder, root)

            if(paramMap["status"] != null) {
                prepareEqualCriteria(
                    paramMap = mapOf(
                        "status" to enumValueOfOrNull<SiteNameUpdates.SiteNameUpdateStatus>(paramMap["status"])
                    ),
                    root = root,
                    predicates = predicates,
                    criteriaBuilder = criteriaBuilder
                )
            }
            if(paramMap["recentlyUpdated"] != null) {
                val recentlyUpdated = paramMap["recentlyUpdated"]?.toBooleanVal()
                if(recentlyUpdated == true) {
                    val betweenPredicate1 = prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateRequestTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    )
                    val betweenPredicate2 = prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateCompleteTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    )
                    if(betweenPredicate1 != null && betweenPredicate2 != null) {
                        predicates.add(criteriaBuilder.or(betweenPredicate1, betweenPredicate2))
                    }
                } else {
                    val notBetweenPredicate1 = criteriaBuilder.not(prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateRequestTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    ))
                    val notBetweenPredicate2 = criteriaBuilder.not(prepareBetweenCriteria(
                        paramMap = mapOf<String, Pair<*, *>>(
                            "updateCompleteTimestamp" to (LocalDateTime.now().minusDays(14) to LocalDateTime.now())
                        ),
                        root = root,
                        criteriaBuilder = criteriaBuilder
                    ))
                    if(notBetweenPredicate1 != null && notBetweenPredicate2 != null) {
                        predicates.add(criteriaBuilder.and(notBetweenPredicate1, notBetweenPredicate2))
                    }
                }
            }

            val dateParams = arrayOf("updateRequestTimestamp", "updateCompleteTimestamp")

            val dateParamMap = paramMap.entries.associate {
                if (it.value.isNotBlank()) {
                    it.key to when (it.key) {
                        in dateParams -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareDateComparisonLikeCriteria(
                paramMap = dateParamMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            val stringParams = arrayOf("oldSiteName", "newSiteName", "updateRequestedBy")
            val normalizedMap = paramMap.entries.associate {
                if (it.value.isNotBlank()) {
                    it.key to when (it.key) {
                        in stringParams -> it.value
                        else -> null
                    }
                } else "" to null
            }

            prepareLikeCriteria(
                paramMap = normalizedMap,
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaForSiteTable<Asset, Site>(
                primaryAttribute = "site",
                paramMap = mapOf<String, Any?>(
                    "address" to paramMap["address"],
                    "city" to paramMap["city"],
                    "state" to paramMap["state"],
                    "ncrSiteId" to paramMap["siteId"]
                ),
                addressColumns = listOf("addressLine1", "addressLine2", "city", "state"),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )

            prepareLikeCriteriaForChainedRelations<SiteNameUpdates, Asset, Customer>(
                primaryAttribute = "asset",
                secondaryAttribute = "customer",
                paramMap = mapOf<String, Any?>(
                    "customerNbr" to paramMap["customerNbr"],
                    "customerName" to paramMap["customerName"]
                ),
                root = root,
                predicates = predicates,
                criteriaBuilder = criteriaBuilder
            )
            criteriaBuilder.and(*predicates.toTypedArray())
        }
    }

    private fun addSortingForSiteNameUpdates(
        paramMap: Map<String, String>,
        criteriaQuery: CriteriaQuery<*>,
        criteriaBuilder: CriteriaBuilder,
        root: Root<SiteNameUpdates?>
    )  {
        val siteNameUpdatesTableColumns = arrayOf("oldSiteName", "newSiteName", "updateRequestedBy", "updateRequestTimestamp", "updateCompleteTimestamp", "status")
        val customerTableColumns = arrayOf("customerNbr", "customerName")
        val siteTableColumns = arrayOf("address", "siteId")

        var sortBy = paramMap["sortBy"]
        val sortOrder = paramMap["sortOrder"]
        if (siteNameUpdatesTableColumns.contains(sortBy)) {
            if (sortBy == "updateRequestTimestamp" || sortBy == "updateCompleteTimestamp") {
                prepareOrderByForDateWithNullsFirstInAscOrder(sortBy, sortOrder, root, criteriaQuery, criteriaBuilder)
            } else {
                prepareOrderBy(sortBy, sortOrder, root, criteriaQuery, criteriaBuilder)
            }
        } else {
            if (siteTableColumns.contains(sortBy)) {
                if(sortBy == "address")
                    sortBy = "addressLine1"
                if(sortBy == "siteId")
                    sortBy = "ncrSiteId"
                prepareOrderByClauseForJoinTable<SiteNameUpdates, Site>(
                    criteriaQuery = criteriaQuery,
                    root = root,
                    criteriaBuilder = criteriaBuilder,
                    sortByCol = sortBy,
                    sortOrder = sortOrder,
                    primaryAttribute = "site"
                )
            } else if (customerTableColumns.contains(sortBy)) {
                prepareOrderByClauseForChainedJoinTable<SiteNameUpdates, Asset, Customer>(
                    criteriaQuery = criteriaQuery,
                    root = root,
                    criteriaBuilder = criteriaBuilder,
                    sortByCol = sortBy,
                    sortOrder = sortOrder,
                    primaryAttribute = "asset",
                    secondaryAttribute = "customer"
                )
            }
        }
    }
}
