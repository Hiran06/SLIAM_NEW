package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.repository.FileUploadLogRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.core.env.AbstractEnvironment
import org.springframework.core.env.EnumerablePropertySource
import org.springframework.core.env.PropertySource
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.util.*
import java.util.stream.StreamSupport
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.service.AssetAuditService


@Component
class ApplicationStartupEventListener(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val publisher: EventPublisher,
    private val assetAuditService: AssetAuditService
) : ApplicationListener<ContextRefreshedEvent> {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Async
    override fun onApplicationEvent(event: ContextRefreshedEvent) {
        val env = event.applicationContext.environment
        val sensitiveKeywords = listOf("password", "secret", "token", "apikey", "api_key")
        logger.info("====== Environment and configuration ======")
        logger.info(">>>> Active profiles: {}", Arrays.toString(env.activeProfiles))
        val sources = (env as AbstractEnvironment).propertySources
        StreamSupport.stream<PropertySource<*>>(sources.spliterator(), false)
            .filter { ps: PropertySource<*>? -> ps is EnumerablePropertySource<*> }
            .map<Array<String>> { ps: PropertySource<*> -> (ps as EnumerablePropertySource<*>).propertyNames }
            .flatMap(Arrays::stream)
            .distinct()
            .forEach { prop ->
                val propValue = if(sensitiveKeywords.any {it in prop.lowercase()}) "********" else env.getProperty(prop)
                logger.info(
                    "{}: {}",
                    prop,
                    propValue
                )
            }
        logger.info("===========================================")

        processHaltedJobDueToAppRestart()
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

            // Check if any auto_rule_job was in progress
            val autoRuleJobs = inProgressFileLogs.filter { it.fileType == FileType.auto_rule_job }

            fileUploadLogRepository.updateProgressStatusByLogIds(
                inProgressFileLogs.map { it.id!! },
                FileUploadStatus.Aborted
            )

            // Retrigger audit assets flow for auto_rule_job
            if (autoRuleJobs.isNotEmpty()) {
                logger.info("Found ${autoRuleJobs.size} auto_rule_job(s) that were in progress. Retriggering audit assets flow...")
                try {
                    assetAuditService.auditAssets()
                    logger.info("Successfully retriggered audit assets flow")
                } catch (e: Exception) {
                    logger.error("Failed to retrigger audit assets flow: ${e.message}", e)
                }
            }
        }
    }

}
