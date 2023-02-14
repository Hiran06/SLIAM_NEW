package com.r3.ncr.api.model

import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "contracts")
data class Contract(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "contract_nbr")
    val contractNbr: String,

    @Column(name = "category")
    val category: String,

    @Column(name = "customer_id")
    val customer: String,

    @Column(name = "ncr_id")
    val ncrId: String,

    @Column(name = "status")
    val status: String,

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
    val isdeleted: Boolean = false

) {
    constructor(contractNbr: String, customer: String): this("", contractNbr, "",customer, "", "", LocalDate.now(), LocalDate.now(), "0", "0",
        LocalDateTime.now(), LocalDateTime.now(), true, false)
}