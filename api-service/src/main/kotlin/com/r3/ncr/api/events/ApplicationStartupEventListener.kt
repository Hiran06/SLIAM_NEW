package com.r3.ncr.api.events

import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.checkSum
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import org.apache.commons.io.FilenameUtils
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.ApplicationListener
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.context.event.EventListener
import org.springframework.core.env.*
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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.*
import java.util.stream.StreamSupport


@Component
class ApplicationStartupEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val importExportService: ImportExportService,
    private val resourceLoader: ResourceLoader,
    private val publisher: EventPublisher
) : ApplicationListener<ContextRefreshedEvent> {

    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @Async
    override fun onApplicationEvent(event: ContextRefreshedEvent) {

        val env = event.applicationContext.environment
        logger.info("====== Environment and configuration ======")
        logger.info(">>>> Active profiles: {}", Arrays.toString(env.activeProfiles))
        val sources = (env as AbstractEnvironment).propertySources
        StreamSupport.stream<PropertySource<*>>(sources.spliterator(), false)
            .filter { ps: PropertySource<*>? -> ps is EnumerablePropertySource<*> }
            .map<Array<String>> { ps: PropertySource<*> -> (ps as EnumerablePropertySource<*>).propertyNames }
            .flatMap<Any>(Arrays::stream)
            .distinct()
            .forEach { prop: Any? ->
                logger.info(
                    "{}: {}",
                    prop,
                    env.getProperty(prop.toString())
                )
            }
        logger.info("===========================================")

        processStartUpFileImport(
            classPathDirPattern = "class-service-map/*.csv",
            fileType = FileType.AssetClassServiceMap
        )
        processStartUpFileImport(classPathDirPattern = "coverage/*.csv", fileType = FileType.ServiceCoverage)
        processHaltedJobDueToAppRestart()
    }

    private fun processStartUpFileImport(classPathDirPattern: String, fileType: FileType) {
        val fileStorageLocation = Paths.get(
            "$downloadDir/${fileType.name}/"
                    + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        )
            .toAbsolutePath().normalize()
        Files.createDirectories(fileStorageLocation)

        val resources = loadResources("classpath*:$classPathDirPattern")
        resources?.map { classPathResources ->
            val checkSum = classPathResources.inputStream.checkSum()
            val fileUploadLogList =
                fileUploadLogRepository.findBySrcCheckSumAndFileType(checkSum, fileType)
            if (fileUploadLogList.isNullOrEmpty()) {
                processSingleFileAtOnce(fileType, fileStorageLocation, classPathResources)
            } else {
                logger.info("$fileType File already uploaded: Skipping file " + classPathResources.filename)
            }
        }
    }

    private fun processSingleFileAtOnce(fileType: FileType, baseStorageLocation: Path, sourcePath: Resource) {
        logger.info("$fileType File Import Started " + sourcePath.filename)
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
                srcCheckSum = persistImportFile.inputStream().checkSum(),
                fileType = fileType,
                summaryFile = summaryFileName,
                uploadedBy = SYSTEM_USER,
                progressStatus = FileUploadStatus.FilePersisted
            )
        )

        val executionResponse: ImportExecutionResponse =
            try {
                importExportService.performImport(
                    SYSTEM_USER,
                    fileType,
                    persistImportFile,
                    summaryFile,
                    saveFile.id!!
                )
            } catch (e: Exception) {
                logger.error("Error importing ")
                ImportExecutionResponse(
                    FileUploadStatus.Failed,
                    0,
                    0,
                    LocalDateTime.now(),
                    0,
                    "Failed to upload. Error - " + e.formatMessage()
                )
            }

        logger.info("$fileType File Import Execution Response: $executionResponse")
        fileUploadLogService.updateProgressStatus(
            saveFile.id!!,
            executionResponse.status,
            executionResponse.successCount,
            executionResponse.failedCount,
            executionResponse.executionTime,
            summaryFile.inputStream().checkSum()
        )
        fileUploadLogRepository.saveAndFlush(
            saveFile.copy(
                progressStatus = executionResponse.status,
                successCount = executionResponse.successCount,
                failedCount = executionResponse.failedCount,
                executionTime = executionResponse.executionTime,
                summaryCheckSum = summaryFile.inputStream().checkSum(),
                remark = executionResponse.description
            )
        )
    }

    @Throws(IOException::class)
    private fun loadResources(pattern: String): Array<Resource>? {
        return ResourcePatternUtils.getResourcePatternResolver(resourceLoader).getResources(pattern)
    }

    private fun processHaltedJobDueToAppRestart() {
        logger.info("Processing halted import files(if any) due to last Application restart")
        val inQueuedFileLogs = fileUploadLogRepository.findByProgressStatus(FileUploadStatus.InProcessQueue)
        if (inQueuedFileLogs.isNotEmpty()) {
            fileUploadLogRepository.updateProgressStatusByLogIds(
                inQueuedFileLogs.map { it.id!! },
                FileUploadStatus.FilePersisted
            )
            publisher.publishProcessPersistedImportEvent()
        }

        val inProgressFileLogs = fileUploadLogRepository.findByProgressStatus(FileUploadStatus.InProgress)
        if (inProgressFileLogs.isNotEmpty()) {
            fileUploadLogRepository.updateProgressStatusByLogIds(
                inProgressFileLogs.map { it.id!! },
                FileUploadStatus.Aborted
            )
        }
    }

}
