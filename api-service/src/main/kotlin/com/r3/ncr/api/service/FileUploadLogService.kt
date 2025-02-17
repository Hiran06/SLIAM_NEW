package com.r3.ncr.api.service

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.net.MalformedURLException
import java.nio.file.Path
import java.nio.file.Paths.get

interface FileUploadLogService {
    fun saveFile(file: FileUploadLog): FileUploadLog
    fun getById(id: String): FileUploadLog
    fun listFile(paramMap: Map<String, String>, pageable: Pageable): Page<FileUploadLog>
    fun loadFileAsResource(fileId: String):Resource?
    fun updateProgressStatus(fileId: String, progressStatus: FileUploadStatus, successCount: Int, failedCount: Int, executionTime: Long, summaryChecksum: String)
    fun getLatestUploadsForEachFileType(): List<FileUploadLog>

}

@Service
class FileUploadLogServiceImpl(private val fileUploadLogRepository: FileUploadLogRepository) : FileUploadLogService {

    override fun saveFile(file: FileUploadLog): FileUploadLog = fileUploadLogRepository.save(file)

    override fun getById(id: String): FileUploadLog = fileUploadLogRepository.findById(id).get()

    override fun listFile(paramMap: Map<String, String>, pageable: Pageable): Page<FileUploadLog>{
        return fileUploadLogRepository.findAll(CriteriaSpecBuilderUtil.buildFileUploadLogSpecification(paramMap), pageable)
    }

    override fun getLatestUploadsForEachFileType(): List<FileUploadLog> {
        val fileTypes = listOf(
            FileType.customer_site,
            FileType.asset_ib_extract,
            FileType.asset_geotag_scan,
            FileType.service_contract,
            FileType.AssetClassServiceMap,
            FileType.ServiceCoverage,
            FileType.ServiceType,
            FileType.PIDMaster
        )
        return fileUploadLogRepository.findLatestUploadsForEachFileType(fileTypes)
    }

    override fun loadFileAsResource(fileId: String): Resource =
        try {
            val filePath: Path = get(getById(fileId).fileLocation)
            val resource: Resource = UrlResource(filePath.toUri())
            if (!resource.exists())
                throw IllegalArgumentException("File not found $fileId")
            resource
        } catch (ex: MalformedURLException) {
            throw IllegalArgumentException("File not found $fileId", ex)
        }

    override fun updateProgressStatus(fileId: String, progressStatus: FileUploadStatus, successCount: Int, failedCount: Int, executionTime: Long, summaryChecksum: String) {
        fileUploadLogRepository.updateProgressStatus(fileId, progressStatus, successCount, failedCount, executionTime, summaryChecksum)
    }

}

