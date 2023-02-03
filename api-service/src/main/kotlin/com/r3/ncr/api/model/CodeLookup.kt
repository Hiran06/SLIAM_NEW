
package com.r3.ncr.api.model

import java.time.LocalDate
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.Id
import javax.persistence.Table

@Entity
@Table(name = "code_lookup")
data class CodeLookup(

    @Id
    @Column(name = "id")
    val id: String?,

    @Column(name = "category", nullable = false)
    val category: String,

    @Column(name = "key", nullable = false)
    val key: String,

    @Column(name = "value", nullable = false)
    val value: String,

    @Column(name = "seq", nullable = false)
    val seq: Int = 0,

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

)
