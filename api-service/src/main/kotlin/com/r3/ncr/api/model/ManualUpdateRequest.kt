package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ManualUpdateAction
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "manual_update_requests")
data class ManualUpdateRequest(
    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @ManyToOne
    @JoinColumn(name = "asset_id", referencedColumnName = "id")
    val asset: Asset? = null,

    @Column(name = "requester_note")
    val requesterNote: String? = null,

    @Column(name = "action_type")
    @Enumerated(EnumType.STRING)
    val actionType: ManualUpdateAction? = null,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: ManualUpdateStatus = ManualUpdateStatus.Submitted,

    @Column(name = "new_site_nbr")
    val newSiteNbr: String? = null,

    @Column(name = "close_date")
    val closeDate: LocalDate? = null,

    @Column(name = "close_notes")
    val closeNotes: String? = null,

    @Column(name = "requester")
    val requester: String? = null,

    @Column(name = "request_date")
    val requestDate: LocalDate? = null,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime? = LocalDateTime.now(),
)