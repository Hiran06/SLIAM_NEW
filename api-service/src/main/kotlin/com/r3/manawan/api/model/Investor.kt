package com.r3.manawan.api.model

import com.r3.manawan.api.model.enum.ApprovalStatus
import java.time.LocalDate
import javax.persistence.CascadeType
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.OneToOne
import javax.persistence.Table

@Entity
@Table(name = "investors")
data class Investor(
    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "name")
    val investorName: String,

    @Column(name = "investor_type")
    val investorType: String,

    @Column(name = "country")
    val country: String,

    @Column(name = "LEI")
    val investorLEI: String,

    @Column(name = "calculated_risk_level")
    val calculatedRiskLevel: String,

    @Column(name = "address")
    val investorAddress: String,

    @Column(name = "contact_name")
    val primaryContactName: String,

    @Column(name = "primary_phone")
    val investorPrimaryPhone: String,

    @Column(name = "primary_email")
    val investorPrimaryEmail: String,

    @Column(name = "state")
    val state: String?,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "created_date")
    val createdDate: LocalDate,

    @Column(name = "approval_status")
    @Enumerated(EnumType.STRING)
    val approvalStatus: ApprovalStatus = ApprovalStatus.NotApproved,

    @OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "investor_approval_id", referencedColumnName = "id")
    val approval: Approval? = null
) {
    constructor(id: String, investorName: String): this(id, investorName, "", "", "", "", "", "", "", "", "","", LocalDate.now())
}
