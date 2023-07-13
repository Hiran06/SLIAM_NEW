package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "contract_docs")
data class ContractDoc(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "doc_file")
    val docFile: String,

    @Column(name = "doc_location")
    val docLocation: String,

    @Column(name = "checksum")
    val checksum: String,

    @ManyToOne
    @JoinColumn(name = "contract_id", referencedColumnName = "id", nullable = true)
    val contract: Contract?,

    @Column(name = "created_by")
    val createdBy: String?,

    @Column(name = "updated_by")
    val updatedBy: String?,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime? = LocalDateTime.now(),

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

) {
    constructor(id: String?, docFile: String, docLocation: String, checkSum: String, contract: Contract, modifiedBy: String) : this(
        id,
        docFile,
        docLocation,
        checkSum,
        contract,
        modifiedBy,
        modifiedBy,
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )

}