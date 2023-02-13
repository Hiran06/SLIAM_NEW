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
@Table(name = "originators")
data class Originator(
    @Id
    @Column(name = "id")
    var id: String? = null,

    @Column(name = "name", nullable = false)
    var originatorName: String,

    @Column(name = "legal_entity", nullable = false)
    var legalEntity: String,

    @Column(name = "country", nullable = false)
    var country: String,

    @Column(name = "trade_register_number", nullable = false)
    var tradeRegisterNumber: String,

    @Column(name = "licence_type", nullable = false)
    var licenceType: String,

    @Column(name = "regulator", nullable = false)
    var regulator: String,

    @Column(name = "address", nullable = false)
    var address: String,

    @Column(name = "legal_representative", nullable = false)
    var legalRepresentative: String,

    @Column(name = "business_activity_type", nullable = false)
    var businessActivityType: String,

    @Column(name = "incorporation_date", nullable = false)
    var incorporationDate: String,

    @Column(name = "primary_phone", nullable = false)
    var primaryPhone: String,

    @Column(name = "primary_email", nullable = false)
    var primaryEmail: String,

    @Column(name = "state")
    var state: String? = null,

    @Column(name = "created_by")
    var createdBy: String,

    @Column(name = "created_date")
    var createdDate: LocalDate,

    @Column(name = "approval_status")
    @Enumerated(EnumType.STRING)
    var approvalStatus: ApprovalStatus = ApprovalStatus.NotApproved,

    @OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "originator_approval_id", referencedColumnName = "id")
    var approval: Approval? = null
)
