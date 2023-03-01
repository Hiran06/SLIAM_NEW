package com.r3.ncr.api.model

import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "contract_docs")
data class ContractDoc(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "doc_name")
    val docName: String,

    @Column(name = "doc_location")
    val docLocation: String,

    @Column(name = "contract_id")
    val contract: String,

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
    constructor(id: String?, docName: String, contractId: String) : this(
        id,
        docName,
        "",
        contractId,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )
}