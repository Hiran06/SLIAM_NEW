package com.r3.ncr.api.model

import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "service_tag_updates")
data class ServiceTagUpdates(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "asset_id")
    val assetId: String?,

    @Column(name = "old_service_tag")
    val oldServiceTag: String,

    @Column(name = "new_service_tag")
    val newServiceTag: String,

    @Column(name = "update_request_time_stamp")
    val updateRequestTimestamp: LocalDateTime,

    @Column(name = "update_complete_time_stamp")
    var updateCompleteTimestamp: LocalDateTime? = null,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    var status: ServiceTagUpdateStatus,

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

        other as ServiceTagUpdates

        if (assetId != other.assetId) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (assetId.hashCode())
        result = 31 * result + (oldServiceTag.hashCode())
        result = 31 * result + (newServiceTag.hashCode())
        return result
    }

    override fun toString(): String {
        return "ServiceTagUpdates(id=$id, assetId='$assetId', oldServiceTag='$oldServiceTag', newServiceTag='$newServiceTag', updateRequestTimestamp=$updateRequestTimestamp, updateCompleteTimestamp=$updateCompleteTimestamp, status=$status, updateRequestedBy='$updateRequestedBy', updateCompletedBy=$updateCompletedBy)"
    }

    @CordaSerializable
    enum class ServiceTagUpdateStatus {
        PendingSync,
        RecentlyUpdated,
        Overwritten,
        Completed
    }

}