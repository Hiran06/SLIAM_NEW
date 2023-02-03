package com.r3.manawan.api.model

import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.Id
import javax.persistence.Table

@Entity
@Table(name = "tasks")
data class Task(
    @Id
    @Column(name = "id")
    val id: String?,

    @Column(name = "cron_expression", nullable = false)
    val cronExpression: String,

    @Column(name = "flow_classname", nullable = false)
    val flowClassname: String,

    @Column(name = "attributes", nullable = false)
    val attributes: String
)
