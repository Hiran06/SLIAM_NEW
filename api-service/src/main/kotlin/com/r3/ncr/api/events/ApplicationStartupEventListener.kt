package com.r3.ncr.api.events

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.io.FilenameUtils
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.ApplicationListener
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.core.io.Resource
import org.springframework.core.io.ResourceLoader
import org.springframework.core.io.support.ResourcePatternUtils
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.LocalDate
import java.time.format.DateTimeFormatter


@Component
class ApplicationStartupEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val importExportService: ImportExportService,
    private val resourceLoader: ResourceLoader
) : ApplicationListener<ContextRefreshedEvent> {

    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @Async
    override fun onApplicationEvent(event: ContextRefreshedEvent) {
        processServiceClassMappingImport()
    }

    private fun processServiceClassMappingImport() {
        val fileStorageLocation = Paths.get(
            "$downloadDir/${FileType.AssetClassServiceMap.name}/"
                    + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        )
            .toAbsolutePath().normalize()
        Files.createDirectories(fileStorageLocation)

        val resources = loadResources("classpath*:class-service-map/*.csv")
        resources?.map { serviceClassResources ->
            val checkSum = ImpexUtil.getCheckSum(serviceClassResources.inputStream)
            val fileUploadLogList =
                fileUploadLogRepository.findBySrcCheckSumAndFileType(checkSum, FileType.AssetClassServiceMap)
            if (fileUploadLogList.isNullOrEmpty()) {
                uploadServiceClassFile(fileStorageLocation, serviceClassResources)
            } else {
                logger.info("ServiceClassMapping File already uploaded: Skipping file " + serviceClassResources.filename)
            }
        }
    }

    private fun uploadServiceClassFile(baseStorageLocation: Path, sourcePath: Resource) {
        logger.info("ServiceClassMapping File Import Started " + sourcePath.filename)
        val sourceFileName =
            FilenameUtils.getBaseName(sourcePath.filename) + "-" + System.currentTimeMillis() + "." + FilenameUtils.getExtension(
                sourcePath.filename
            )

        // Copy file to the target location (Replacing existing file with the same name)
        val targetSourcePath = baseStorageLocation.resolve(sourceFileName)
        val persistImportFile = targetSourcePath.toFile()
        Files.copy(sourcePath.inputStream, targetSourcePath)

        val summaryFileName =
            FilenameUtils.getBaseName(persistImportFile.name) + "_Summary" + "." + FilenameUtils.getExtension(
                persistImportFile.name
            )

        val targetSummaryPath = baseStorageLocation.resolve(summaryFileName)
        val summaryFile = targetSummaryPath.toFile()
        summaryFile.createNewFile()

        val saveFile = fileUploadLogService.saveFile(
            FileUploadLog(
                fileLocation = baseStorageLocation.toString(),
                srcFile = sourceFileName,
                srcCheckSum = ImpexUtil.getCheckSum(persistImportFile.inputStream()),
                fileType = FileType.AssetClassServiceMap,
                summaryFile = summaryFileName,
                uploadedBy = "system",
                progressStatus = FileUploadStatus.FilePersisted
            )
        )

        val executionResponse: ImportExecutionResponse = importExportService.performImport(
            "system",
            FileType.AssetClassServiceMap,
            persistImportFile,
            summaryFile,
            saveFile.id!!
        )
        logger.info("ServiceClassMapping File Import Execution Response: $executionResponse")
        fileUploadLogService.updateProgressStatus(
            saveFile.id,
            FileUploadStatus.Completed,
            executionResponse.successCount,
            executionResponse.failedCount,
            executionResponse.executionTime,
            ImpexUtil.getCheckSum(summaryFile.inputStream())
        )
    }

    @Throws(IOException::class)
    private fun loadResources(pattern: String): Array<Resource>? {
        return ResourcePatternUtils.getResourcePatternResolver(resourceLoader).getResources(pattern)
    }

}
