package com.r3.manawan.api.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.model.enum.FileType
import com.r3.manawan.api.model.enum.Status
import java.time.LocalDate
import javax.persistence.CascadeType
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.FetchType
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.OneToMany
import javax.persistence.OneToOne
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "files")
data class FileStorage(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String?,

    @Column(name = "checksum")
    val checSum: String,

    @Column(name = "created_date")
    val createdDate: LocalDate,

    @Column(name = "updated_date")
    val updatedDate: LocalDate,

    @Column(name = "file_name")
    val fileName: String,

    @Column(name = "file_location")
    val fileLocation: String,

    @Column(name = "file_type")
    @Enumerated(EnumType.STRING)
    val fileType: FileType,

    @Column(name = "progress_status")
    @Enumerated(EnumType.STRING)
    val progressStatus: Status?,

    @Column(name = "uploaded_by")
    var uploadedBy: String,

    @Column(name = "approval_status")
    @Enumerated(EnumType.STRING)
    var approvalStatus: ApprovalStatus = ApprovalStatus.NotApproved,

    @OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "originator_approval_id", referencedColumnName = "id")
    var approval: Approval? = null,


    @JsonIgnore
    @OneToMany(
        targetEntity = BasisToken::class,
        mappedBy = "fileStorage",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )

    var basisTokens: MutableSet<BasisToken> = mutableSetOf(),

    @JsonIgnore
    @OneToMany(
        targetEntity = MonthlyReport::class,
        mappedBy = "fileStorage",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )

    var weeklyReports: MutableSet<MonthlyReport> = mutableSetOf()
) {
    constructor() : this(null, "", LocalDate.now(), LocalDate.now(), "","", FileType.WeeklyCreationReport, null,"", ApprovalStatus.NotApproved, null,  mutableSetOf())
}
