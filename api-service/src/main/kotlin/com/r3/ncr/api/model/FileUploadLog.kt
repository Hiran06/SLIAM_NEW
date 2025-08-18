package com.r3.ncr.api.model

import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.repository.converter.ImpexActionAttributeConverter
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "file_upload_logs")
data class FileUploadLog(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "file_location")
    val fileLocation: String? = null,

    @Column(name = "src_file")
    val srcFile: String? = null,

    @Column(name = "summary_file")
    val summaryFile: String? = null,

    @Column(name = "src_checksum")
    val srcCheckSum: String? = null,

    @Column(name = "summary_checksum")
    val summaryCheckSum: String? = null,

    @Column(name = "success_count")
    val successCount: Int = 0,

    @Column(name = "failed_count")
    val failedCount: Int = 0,

    @Column(name = "execution_time")
    val executionTime: Long = 0,

    @Column(name = "file_type")
    @Enumerated(EnumType.STRING)
    val fileType: FileType? = null,

    @Column(name = "uploaded_by")
    var uploadedBy: String = "0",

    @Column(name = "uploaded_at")
    val uploadedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "progress_status")
    @Enumerated(EnumType.STRING)
    val progressStatus: FileUploadStatus? = null,

    @Column(name = "action")
    @Convert(converter = ImpexActionAttributeConverter::class)
    val action: FileImpexAction = FileImpexAction.UPLOAD,

    @Column(name = "remark")
    val remark: String? = null,

    @Column(name = "is_full_upload")
    val isFullUpload: Boolean = false

)