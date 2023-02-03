package com.r3.ncr.api.model

import java.time.LocalDate
import javax.persistence.*

@Entity
@Table(name = "services")
data class Contractservice(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String,

    @Column(name = "name")
    val name: String,

    @Column(name = "contact_person_name")
    val contactPersonName: String,

    @Column(name = "primary_email")
    val primaryEmail: String,

    @Column(name = "primary_phone")
    val primaryPhone: String,

    @Column(name = "hq_addressline1")
    val hqAddressline1: String,

    @Column(name = "hq_addressline2")
    val hqAddressline2: String,

    @Column(name = "hq_state")
    val hqState: String,

    @Column(name = "hq_city")
    val hqCity: String,

    @Column(name = "hq_postalcode")
    val hqPostalcode: String,

    @Column(name = "hq_country")
    val hqCountry: String,

    @Column(name = "created_by")
    val createdBy: Int,

    @Column(name = "updated_by")
    val updatedBy: Int,

    @Column(name = "created_at")
    val createdAt: LocalDate,

    @Column(name = "updated_at")
    val updatedAt: LocalDate,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

    /*
    @Column(name = "approval_status")
    @Column(name = "approval_status")
    @Enumerated(EnumType.STRING)
    val approvalStatus: ApprovalStatus = ApprovalStatus.NotApproved
    */

    /*@OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "investor_approval_id", referencedColumnName = "id")
    val approval: Approval? = null*/
) {
    //constructor(id: Int, customerNbr: String, name: String): this(id, customerNbr,  name,"", "", "", "", "", "", "","", LocalDate.now(),LocalDate.now())
}