package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.CoverageWeekDay
import org.hibernate.annotations.GenericGenerator
import jakarta.persistence.*

@Entity
@Table(name = "service_coverage_weekdays")
data class ServiceCoverageWeekDay(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "week_day")
    @Enumerated(EnumType.STRING)
    val weekDay: CoverageWeekDay? = null,

    @Column(name = "coverage_start")
    val coverageStart: String? = null,

    @Column(name = "coverage_end")
    val coverageEnd: String? = null,

    @Column(name = "coverage_break_start")
    val coverageBreakStart: String? = null,

    @Column(name = "coverage_break_end")
    val coverageBreakEnd: String? = null,

    @Column(name = "reaction_time")
    val reactionTime: String? = null,

    @Column(name = "reaction_time_critical")
    val reactionTimeCritical: String? = null,

    @Column(name = "reaction_time_urgent")
    val reactionTimeUrgent: String? = null,

    @Column(name = "reaction_time_not_urgent")
    val reactionTimeNotUrgent: String? = null,

    @Column(name = "reaction_time_appointment")
    val reactionTimeAppointment: String? = null,

    @Column(name = "reaction_time_exception_a")
    val reactionTimeExceptionA: String? = null,

    @Column(name = "reaction_time_exception_b")
    val reactionTimeExceptionB: String? = null,

    @Column(name = "resolution_time")
    val resolutionTime: String? = null,

    @Column(name = "resolution_time_critical")
    val resolutionTimeCritical: String? = null,

    @Column(name = "resolution_time_urgent")
    val resolutionTimeUrgent: String? = null,

    @Column(name = "resolution_time_not_urgent")
    val resolutionTimeNotUrgent: String? = null,

    @Column(name = "resolution_time_appointment")
    val resolutionTimeAppointment: String? = null,

    @Column(name = "resolution_time_exception_a")
    val resolutionTimeExceptionA: String? = null,

    @Column(name = "resolution_time_exception_b")
    val resolutionTimeExceptionB: String? = null
)