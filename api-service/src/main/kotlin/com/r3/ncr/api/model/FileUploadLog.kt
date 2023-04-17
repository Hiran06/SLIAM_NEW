package com.r3.ncr.api.model

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime

@Entity
@Table(name = "file_upload_logs")
data class FileUploadLog(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "file_location")
    val fileLocation: String,

    @Column(name = "src_file")
    val srcFile: String,

    @Column(name = "summary_file")
    val summaryFile: String,

    @Column(name = "src_checksum")
    val srcCheckSum: String,

    @Column(name = "summary_checksum")
    val summaryCheckSum: String,

    @Column(name = "success_count")
    val successCount: Int,

    @Column(name = "failed_count")
    val failedCount: Int,

    @Column(name = "execution_time")
    val executionTime: Long,

    @Column(name = "file_type")
    @Enumerated(EnumType.STRING)
    val fileType: FileType,

    @Column(name = "uploaded_by")
    var uploadedBy: String,

    @Column(name = "uploaded_at")
    val uploadedAt: LocalDateTime,

    @Column(name = "progress_status")
    @Enumerated(EnumType.STRING)
    val progressStatus: FileUploadStatus?

) {
    constructor( uuid: String?, fileLocation: String, srcFile: String, srcChecksum: String, fileType: FileType, summaryFile: String, summaryChecksum: String, uploadedBy: String, status: FileUploadStatus) : this(
        uuid, fileLocation, srcFile,summaryFile,srcChecksum,summaryChecksum,0,0,0L, fileType, uploadedBy, LocalDateTime.now(), FileUploadStatus.NonStarted)
}
