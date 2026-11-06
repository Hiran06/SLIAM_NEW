package com.r3.ncr.api.repository

import com.r3.ncr.api.model.FileStorageLocation
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface FileStorageLocationRepository : JpaRepository<FileStorageLocation, String> {
    fun findByFileIdAndStatus(fileId: String, status: String): Optional<FileStorageLocation>
}

