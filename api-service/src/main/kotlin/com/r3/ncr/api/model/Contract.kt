package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "contracts")
data class Contract(

    @Id
    @Column(name = "id")
    val id: String?,

    @Column(name = "contract_nbr")
    val contractNbr: String,

    @Column(name = "category")
    @Enumerated(EnumType.STRING)
    val category: ContractCategory = ContractCategory.service,

    @Column(name = "ncr_id")
    val ncrId: String?,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: ContractStatus?,

    @Column(name = "start_date")
    val startDate: LocalDate,

    @Column(name = "end_date")
    val endDate: LocalDate,

    @Column(name = "created_by")
    val createdBy: String?,

    @Column(name = "updated_by")
    val updatedBy: String?,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = false)
    val customer: Customer?,

    @OneToMany(mappedBy = "asset")
    val assets: Set<ContractAsset>?,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "CONTRACT_ID")
    val services: Set<Service>?

) {
    constructor(id: String?, contractNbr: String, customer: Customer?) : this(
        id,
        contractNbr,
        ContractCategory.service,
        "",
        null,
        LocalDate.now(),
        LocalDate.now(),
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false,
        customer,
        null,
        null
    )

    constructor(contractNbr: String, customer: Customer) : this("", contractNbr, customer)
    constructor(id: String?) : this(id, "", null)
}