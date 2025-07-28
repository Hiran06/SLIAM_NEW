package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "service_coverages",  uniqueConstraints = [
    UniqueConstraint(name = "uc_servicecoverage_coverage", columnNames = ["coverage"])
])
data class ServiceCoverage(

    @Id
    @Column(name = "id", nullable = false)
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    @GeneratedValue(generator = "system-uuid")
    val id: String? = null,

    @Column(name = "coverage")
    val coverage: String,

    @Column(name = "description")
    val description: String? = null,

    @Column(name = "ce_meet")
    val ceMeet: String? = null,

    @Column(name = "service_severity")
    val serviceSeverity: String? = null,

    @Column(name = "service_reaction_time")
    val serviceReactionTime: String? = null,

    @Column(name = "service_nbd_flag")
    val serviceNbdFlag: String? = null,

    @Column(name = "service_nbd_response_critical")
    val serviceNbdResponseCritical: String? = null,

    @Column(name = "service_nbd_response_urgent")
    val serviceNbdResponseUrgent: String? = null,

    @Column(name = "service_nbd_response_non_urgent")
    val serviceNbdResponseNonUrgent: String? = null,

    @Column(name = "service_nbd_response_appointment")
    val serviceNbdResponseAppointment: String? = null,

    @Column(name = "service_nbd_response_exception_a")
    val serviceNbdResponseExceptionA: String? = null,

    @Column(name = "service_nbd_response_exception_b")
    val serviceNbdResponseExceptionB: String? = null,

    @Column(name = "service_nbd_resolve_critical")
    val serviceNbdResolveCritical: String? = null,

    @Column(name = "service_nbd_resolve_urgent")
    val serviceNbdResolveUrgent: String? = null,

    @Column(name = "service_nbd_resolve_non_urgent")
    val serviceNbdResolveNonUrgent: String? = null,

    @Column(name = "service_nbd_resolve_appointment")
    val serviceNbdResolveAppointment: String? = null,

    @Column(name = "service_nbd_resolve_exception_a")
    val serviceNbdResolveExceptionA: String? = null,

    @Column(name = "service_nbd_resolve_exception_b")
    val serviceNbdResolveExceptionB: String? = null,

    @Column(name = "holiday_coverage")
    val holidayCoverage: String? = null,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_coverage_id", referencedColumnName = "id")
    val serviceCoverageWeekDays: MutableSet<ServiceCoverageWeekDay> = mutableSetOf(),

    @Column(name = "created_by")
    val createdBy: String = "0",

    @Column(name = "updated_by")
    val updatedBy: String = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime? = null,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime? = LocalDateTime.now(),

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

)