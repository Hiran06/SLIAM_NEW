package com.r3.ncr.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "file_storage_location")
data class FileStorageLocation(
    @Id
    @Column(name = "file_id")
    val fileId: String,

    @Column(name = "filename", nullable = false)
    val filename: String,

    @Column(name = "file_category", nullable = false)
    val fileCategory: String = "INTERNAL",

    @Column(name = "file_location", nullable = false)
    val fileLocation: String,

    @Column(name = "inserted_by", nullable = false)
    val insertedBy: String,

    @Column(name = "inserted_at", nullable = false)
    val insertedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "status", nullable = false)
    val status: String = "ACTIVE",

    @Column(name = "sub_category", nullable = false)
    val subCategory: String = "user-manual",

)
