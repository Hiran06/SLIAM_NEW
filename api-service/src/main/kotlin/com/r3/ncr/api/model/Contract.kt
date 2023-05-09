package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.lang.reflect.Modifier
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

    @Column(name = "contract_modifier")
    val contractModifier: String?,

    @Column(name = "category")
    @Enumerated(EnumType.STRING)
    val category: ContractCategory = ContractCategory.service,

    @Column(name = "ncr_id")
    val ncrId: String?,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: ContractStatus? = ContractStatus.PendingApproval,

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

    @ManyToMany(fetch = FetchType.LAZY, cascade = [CascadeType.DETACH])
    @JoinTable(name = "contract_assets",
        joinColumns = [JoinColumn(name = "contract_id", referencedColumnName = "id")],
        inverseJoinColumns = [JoinColumn(name = "asset_id", referencedColumnName = "id")]
    )
    val assets: MutableSet<Asset> = mutableSetOf(),

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "CONTRACT_ID")
    val entitlements: MutableSet<Entitlement> = mutableSetOf(),

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "ledger_id")
    val ledgerId: String? = null,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null

) {
    constructor(id: String?, contractNbr: String, customer: Customer?) : this(
        id,
        contractNbr,
        "",
        ContractCategory.service,
        "",
        ContractStatus.PendingApproval,
        LocalDate.now(),
        LocalDate.now(),
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false,
        customer
    )

    constructor(contractNbr: String, customer: Customer) : this("", contractNbr, customer)
    constructor(id: String?) : this(id, "", null)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Contract

        if (contractNbr != other.contractNbr) return false

        return true
    }

    override fun hashCode(): Int {
        return contractNbr.hashCode()
    }

}