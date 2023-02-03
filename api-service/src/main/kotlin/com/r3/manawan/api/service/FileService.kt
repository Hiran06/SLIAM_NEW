package com.r3.manawan.api.service

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.model.enum.FileType
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.FileRepository
import java.net.MalformedURLException
import java.nio.file.Path
import java.nio.file.Paths.get
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource

interface FileService {
    fun saveFile(file: FileStorage): FileStorage
    fun getById(id: String): FileStorage
    fun listFile(): List<FileStorage>
    fun listFile(fileType: FileType): List<FileStorage>
    fun loadFileAsResource(fileId: String):Resource?
    fun approveBasisTokens(
        fileId: String,
        approval: Approval,
        approvalStatus: ApprovalStatus = ApprovalStatus.Approved
    )
    fun updateProgressStatus(fileId: String, progressStatus: Status)
}

class ManawanFileServiceImpl(private val fileRepository: FileRepository) : FileService {

    override fun saveFile(file: FileStorage): FileStorage = fileRepository.save(file)

    override fun getById(id: String): FileStorage = fileRepository.findById(id).get()

    override fun listFile(): List<FileStorage> = fileRepository.findAll()

    override fun listFile(fileType: FileType): List<FileStorage> = fileRepository.findAllByFileType(fileType)

    override fun loadFileAsResource(fileId: String): Resource? =
        try {
            val filePath: Path = get(getById(fileId).fileLocation)
            val resource: Resource = UrlResource(filePath.toUri())
            if (!resource.exists())
                throw IllegalArgumentException("File not found $fileId")
            resource
        } catch (ex: MalformedURLException) {
            throw IllegalArgumentException("File not found $fileId", ex)
        }
    override fun approveBasisTokens(fileId: String, approval: Approval, approvalStatus: ApprovalStatus) =
        fileRepository.approveBasisTokens(fileId, approval, approvalStatus)

    override fun updateProgressStatus(fileId: String, progressStatus: Status) {
        fileRepository.updateProgressStatus(fileId, progressStatus)
    }

}

