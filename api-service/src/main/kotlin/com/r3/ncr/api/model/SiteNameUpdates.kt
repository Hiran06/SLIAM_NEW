package com.r3.ncr.api.model

import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "site_name_updates")
data class SiteNameUpdates(

    @Id
    @Column(name = "id")
    val id: String,

    @ManyToOne
    @JoinColumn(name = "asset_id", referencedColumnName = "id", nullable = true)
    val asset: Asset?,

    @ManyToOne
    @JoinColumn(name = "site_id", referencedColumnName = "id", nullable = true)
    val site: Site?,

    @Column(name = "old_site_name")
    var oldSiteName: String,

    @Column(name = "new_site_name")
    val newSiteName: String,

    @Column(name = "update_request_time_stamp")
    val updateRequestTimestamp: LocalDateTime,

    @Column(name = "update_complete_time_stamp")
    var updateCompleteTimestamp: LocalDateTime? = null,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    var status: SiteNameUpdateStatus,

    @Column(name = "update_requested_by")
    val updateRequestedBy: String,

    @Column(name = "update_completed_by")
    var updateCompletedBy: String? = null,

    @Column(name = "note")
    val note: String? = null,

    @Column(name = "overwritten_by")
    var overwrittenBy: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as SiteNameUpdates

        if (site?.id != other.site?.id) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (asset?.id.hashCode())
        result = 31 * result + (site?.id.hashCode())
        result = 31 * result + (oldSiteName.hashCode())
        result = 31 * result + (newSiteName.hashCode())
        return result
    }

    override fun toString(): String {
        return "ServiceTagUpdates(id=$id, asset='$asset', site='$site', oldServiceTag='$oldSiteName', newServiceTag='$newSiteName', updateRequestTimestamp=$updateRequestTimestamp, updateCompleteTimestamp=$updateCompleteTimestamp, status=$status, updateRequestedBy='$updateRequestedBy', updateCompletedBy=$updateCompletedBy)"
    }

    @CordaSerializable
    enum class SiteNameUpdateStatus {
        PendingSync,
        Overwritten,
        Completed,
        SiteDeleted
    }

}