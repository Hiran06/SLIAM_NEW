package com.r3.ncr.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "asset_scan_data")
data class AssetScanData(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name="sr_nbr")
    val srNbr: String? = null,

    @Column(name = "task_nbr")
    val taskNbr: String? = null,

    @Column(name = "end_date")
    val endDate: LocalDate? = null,

    @Column(name = "serial_nbr")
    val serialNbr: String? = null,

    @Column(name = "pid")
    val pid: String? = null,

    @Column(name = "latitude")
    val latitude: Float? = null,

    @Column(name = "longitude")
    val longitude: Float? = null,

    @Column(name = "accuracy")
    val accuracy: Float? = null,

    @Column(name = "mcn")
    val mcn: String? = null,

    @Column(name = "coverage_cd")
    val coverageCd: String? = null,

    @Column(name = "created_by")
    val createdBy: String = "",

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
){
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as AssetScanData

        if (srNbr != other.srNbr) return false
        if (taskNbr != other.taskNbr) return false

        return true
    }

    override fun hashCode(): Int {
        var result = srNbr?.hashCode() ?: 0
        result = 31 * result + (taskNbr?.hashCode() ?: 0)
        return result
    }
}