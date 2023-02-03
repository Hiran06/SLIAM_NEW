package com.r3.manawan.api.model

import java.math.BigDecimal
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.ManyToOne
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "basistoken_reports")
data class MonthlyReport(
    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String?,

    @Column(name = "originator_id")
    val originatorId: String,

    @Column(name = "contract_number", nullable = false)
    val contractNumber: Int,

    @Column(name = "parent_company_id", nullable = false)
    val parentCompanyId: String,

    @Column(name = "parent_company", nullable = false)
    val parentCompany: String,

    @Column(name = "aj_without_taxes", nullable = false)
    val ajWithoutTaxes: String,

    @Column(name = "early_termination", nullable = false)
    val earlyTermination: Boolean,

    @Column(name = "delay_in_payment_days", nullable = false)
    val delayInPaymentDays: Int,

    @Column(name = "isDefault", nullable = false)
    val default: Boolean,

    @Column(name = "payed_previous", nullable = false)
    val payedPrevious: BigDecimal,

    @Column(name = "payable_rate", nullable = false)
    val payableRate: BigDecimal,

    @ManyToOne
    @JoinColumn(name = "file_id", referencedColumnName = "id")
    val fileStorage: FileStorage? = null
)
