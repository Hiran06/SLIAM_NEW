package com.r3.ncr.api.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.r3.manawan.api.model.enum.FileType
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
import java.time.LocalDateTime

@Entity
@Table(name = "file_upload_logs")
data class FileUploadLog(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String?,

    @Column(name = "checksum")
    val checkSum: String,

    @Column(name = "created_date")
    val createdDate: LocalDateTime,

    @Column(name = "updated_date")
    val updatedDate: LocalDateTime,

    @Column(name = "file_name")
    val fileName: String,

    @Column(name = "file_location")
    val fileLocation: String,

    @Column(name = "file_type")
    @Enumerated(EnumType.STRING)
    val fileType: FileType,

    @Column(name = "uploaded_by")
    var uploadedBy: String

) {
    constructor() : this(null, "", LocalDateTime.now(), LocalDateTime.now(), "","", FileType.default, "0")
}
