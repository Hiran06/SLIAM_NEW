package com.r3.ncr.api.model

import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "users")
data class User(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "name")
    val name: String,

    @Column(name = "email")
    val email: String,

    @Column(name = "customer_id")
    val customerId: Int?,

    @Column(name = "usertype")
    val userType: String,

    @Column(name = "phone")
    val phone: String,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

    /*@OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "investor_approval_id", referencedColumnName = "id")
    val approval: Approval? = null*/
) {
    constructor(id: String?, name: String, email: String): this(id, name, email, 0, "", "", "", "", LocalDateTime.now(), LocalDateTime.now(), true, false)
}