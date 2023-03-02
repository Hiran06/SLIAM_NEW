package com.r3.ncr.api.model

import com.r3.ncr.api.enums.FileType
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
    val id: String?,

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

    @Column(name = "new_count")
    val newCount: Int,

    @Column(name = "update_count")
    val updateCount: Int,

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
    val uploadedAt: LocalDateTime

) {
    constructor( uuid: String, fileLocation: String, srcFile: String, srcChecksum: String, fileType: FileType, uploadedBy: String) : this(uuid, fileLocation, srcFile,"",srcChecksum,"",0,0,0,0L, fileType, uploadedBy, LocalDateTime.now())
}
