package com.r3.ncr.api.service

import com.r3.manawan.api.model.enum.FileType
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import java.net.MalformedURLException
import java.nio.file.Path
import java.nio.file.Paths.get
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource
import org.springframework.stereotype.Service

interface FileUploadLogService {
    fun saveFile(file: FileUploadLog): FileUploadLog
    fun getById(id: String): FileUploadLog
    fun listFile(): List<FileUploadLog>
    fun listFile(fileType: FileType): List<FileUploadLog>
    fun loadFileAsResource(fileId: String):Resource?

}

@Service
class FileUploadLogServiceImpl(private val fileuploadLogRepository: FileUploadLogRepository) : FileUploadLogService {

    override fun saveFile(file: FileUploadLog): FileUploadLog = fileuploadLogRepository.save(file)

    override fun getById(id: String): FileUploadLog = fileuploadLogRepository.findById(id).get()

    override fun listFile(): List<FileUploadLog> = fileuploadLogRepository.findAll()

    override fun listFile(fileType: FileType): List<FileUploadLog> = fileuploadLogRepository.findAllByFileType(fileType)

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

}

