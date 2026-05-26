package com.r3.ncr.api.model

import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import java.time.LocalDate
import java.time.LocalDateTime
import jakarta.persistence.*
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "contracts")
data class Contract(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "contract_nbr")
    val contractNbr: String? = null,

    @Column(name = "contract_modifier")
    val contractModifier: String? = null,

    @Column(name = "category")
    @Enumerated(EnumType.STRING)
    val category: ContractCategory? = null,

    @Column(name = "ncr_id")
    val ncrId: String? = null,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: ContractStatus,

    @Column(name = "start_date")
    val startDate: LocalDate,

    @Column(name = "end_date")
    val endDate: LocalDate,

    @Column(name = "currency")
    val currency: String? = null,

    @Column(name = "created_by")
    val createdBy: String = "0",

    @Column(name = "updated_by")
    val updatedBy: String = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = false)
    val customer: Customer? = null,

//    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
//    @JoinColumn(name = "contract_id")
//    val assets: MutableSet<ContractAssets> = mutableSetOf(),
//
//    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
//    @JoinColumn(name = "contract_id")
//    val entitlements: MutableSet<Entitlement> = mutableSetOf(),

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "ledger_id")
    val ledgerId: String? = null,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null,

    @Column(name = "auto_updated")
    val autoUpdated: Boolean = false,

    @Column(name = "recent")
    val recent: Boolean = false

) {

    override fun hashCode(): Int {
        var result = contractNbr?.hashCode() ?: 0
        result = 31 * result + (contractModifier?.hashCode() ?: 0)
        return result
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as Contract

        if (id != other.id) return false
        if (contractNbr != other.contractNbr) return false
        if (contractModifier != other.contractModifier) return false
        if (status != other.status) return false
        if (startDate != other.startDate) return false
        if (endDate != other.endDate) return false
        if (customer != other.customer) return false
        if (ledgerId != other.ledgerId) return false

        return true
    }

    override fun toString(): String {
        return "Contract(contractNbr=$contractNbr, contractModifier=$contractModifier)"
    }

}