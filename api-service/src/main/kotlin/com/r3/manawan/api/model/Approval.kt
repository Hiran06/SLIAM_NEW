package com.r3.manawan.api.model

import java.time.LocalDate
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "approvals")
class Approval(
    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    var id: String?,

    @Column(name = "approved_by")
    var approvedBy: String,

    @Column(name = "approved_date", nullable = false)
    val approvedDate: LocalDate
)