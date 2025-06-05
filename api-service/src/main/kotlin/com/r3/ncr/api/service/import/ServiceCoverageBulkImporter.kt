package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.enumValueOfOrNull
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceCoverageWeekDay
import com.r3.ncr.api.model.enum.CoverageWeekDay
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.ServiceCoverageRepository
import com.r3.ncr.api.service.import.ServiceCoverageBulkImporter.ServiceCoverageHeader.*
import com.r3.ncr.api.service.support.DataResetService
import net.corda.core.messaging.StateMachineUpdate
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime

@Component
class ServiceCoverageBulkImporter(
    private val serviceCoverageRepository: ServiceCoverageRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : BaseBulkImporter() {
    private val coverageFileEmptyLine = ",,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,"
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    private enum class ServiceCoverageHeader {
        CoverageName, CoverageDescription, CeMeet,
        CoverageStartSunday, CoverageBreakStartSunday, CoverageBreakEndSunday, CoverageEndSunday, ReactionTimeSunday, ResolutionTimeSunday, ReactionTime1CriticalSunday, ResolutionTime1CriticalSunday, ReactionTime2UrgentSunday, ResolutionTime2UrgentSunday, ReactionTime3NotUrgentSunday, ResolutionTime3NotUrgentSunday, ReactionTime4AppointmentSunday, ResolutionTime4AppointmentSunday, ReactionTimeExceptionASunday, ResolutionTimeExceptionASunday, ReactionTimeExceptionBSunday, ResolutionTimeExceptionBSunday,
        CoverageStartMonday, CoverageBreakStartMonday, CoverageBreakEndMonday, CoverageEndMonday, ReactionTimeMonday, ResolutionTimeMonday, ReactionTime1CriticalMonday, ResolutionTime1CriticalMonday, ReactionTime2UrgentMonday, ResolutionTime2UrgentMonday, ReactionTime3NotUrgentMonday, ResolutionTime3NotUrgentMonday, ReactionTime4AppointmentMonday, ResolutionTime4AppointmentMonday, ReactionTimeExceptionAMonday, ResolutionTimeExceptionAMonday, ReactionTimeExceptionBMonday, ResolutionTimeExceptionBMonday,
        CoverageStartTuesday, CoverageBreakStartTuesday, CoverageBreakEndTuesday, CoverageEndTuesday, ReactionTimeTuesday, ResolutionTimeTuesday, ReactionTime1CriticalTuesday, ResolutionTime1CriticalTuesday, ReactionTime2UrgentTuesday, ResolutionTime2UrgentTuesday, ReactionTime3NotUrgentTuesday, ResolutionTime3NotUrgentTuesday, ReactionTime4AppointmentTuesday, ResolutionTime4AppointmentTuesday, ReactionTimeExceptionATuesday, ResolutionTimeExceptionATuesday, ReactionTimeExceptionBTuesday, ResolutionTimeExceptionBTuesday,
        CoverageStartWednesday, CoverageBreakStartWednesday, CoverageBreakEndWednesday, CoverageEndWednesday, ReactionTimeWednesday, ResolutionTimeWednesday, ReactionTime1CriticalWednesday, ResolutionTime1CriticalWednesday, ReactionTime2UrgentWednesday, ResolutionTime2UrgentWednesday, ReactionTime3NotUrgentWednesday, ResolutionTime3NotUrgentWednesday, ReactionTime4AppointmentWednesday, ResolutionTime4AppointmentWednesday, ReactionTimeExceptionAWednesday, ResolutionTimeExceptionAWednesday, ReactionTimeExceptionBWednesday, ResolutionTimeExceptionBWednesday,
        CoverageStartThursday, CoverageBreakStartThursday, CoverageBreakEndThursday, CoverageEndThursday, ReactionTimeThursday, ResolutionTimeThursday, ReactionTime1CriticalThursday, ResolutionTime1CriticalThursday, ReactionTime2UrgentThursday, ResolutionTime2UrgentThursday, ReactionTime3NotUrgentThursday, ResolutionTime3NotUrgentThursday, ReactionTime4AppointmentThursday, ResolutionTime4AppointmentThursday, ReactionTimeExceptionAThursday, ResolutionTimeExceptionAThursday, ReactionTimeExceptionBThursday, ResolutionTimeExceptionBThursday,
        CoverageStartFriday, CoverageBreakStartFriday, CoverageBreakEndFriday, CoverageEndFriday, ReactionTimeFriday, ResolutionTimeFriday, ReactionTime1CriticalFriday, ResolutionTime1CriticalFriday, ReactionTime2UrgentFriday, ResolutionTime2UrgentFriday, ReactionTime3NotUrgentFriday, ResolutionTime3NotUrgentFriday, ReactionTime4AppointmentFriday, ResolutionTime4AppointmentFriday, ReactionTimeExceptionAFriday, ResolutionTimeExceptionAFriday, ReactionTimeExceptionBFriday, ResolutionTimeExceptionBFriday,
        CoverageStartSaturday, CoverageBreakStartSaturday, CoverageBreakEndSaturday, CoverageEndSaturday, ReactionTimeSaturday, ResolutionTimeSaturday, ReactionTime1CriticalSaturday, ResolutionTime1CriticalSaturday, ReactionTime2UrgentSaturday, ResolutionTime2UrgentSaturday, ReactionTime3NotUrgentSaturday, ResolutionTime3NotUrgentSaturday, ReactionTime4AppointmentSaturday, ResolutionTime4AppointmentSaturday, ReactionTimeExceptionASaturday, ResolutionTimeExceptionASaturday, ReactionTimeExceptionBSaturday, ResolutionTimeExceptionBSaturday,
        ServiceSeverity, ServiceReactionTime, ServiceNBDFlag,
        ServiceNbdResponseFlag1Critical, ServiceNbdResponseFlag2Urgent, ServiceNbdResponseFlag3NonUrgent, ServiceNbdResponseFlag4Appointment, ServiceNbdResponseFlagExceptionA, ServiceNbdResponseFlagExceptionB,
        ServiceNbdResolveFlag1Critical, ServiceNbdResolveFlag2Urgent, ServiceNbdResolveFlag3NonUrgent, ServiceNbdResolveFlag4Appointment, ServiceNbdResolveFlagExceptionA, ServiceNbdResolveFlagExceptionB,
        HolidayCoverage
    }

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String,isFullUpload: Boolean
    ): ImportExecutionResponse? {
        var successCount = 0
        var failedCount = 0
        var recordCount = 0
        val startTimeStamp = LocalDateTime.now()

        val safeBaseDir = File(downloadDir).canonicalFile
        val requestedFile = File(downloadDir, importFile.name).canonicalFile
        if (!requestedFile.path.startsWith(safeBaseDir.path)) {
            throw SecurityException("Invalid file path access attempt: ${importFile.path}")
        }

        // Validate if coverage codes in database customer map are present
        if(!isValidCoveragesFromCustomerMap(importFile, summaryFile)) {
            logger.error("Missing coverage codes in input file")
            return ImportExecutionResponse(
                FileUploadStatus.Failed,
                successCount,
                failedCount,
                startTimeStamp,
                Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                FileUploadStatus.Failed.name
            )
        }

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                    CSVParser(
                        inBufferedReader, CSVFormat.Builder.create().setHeader(ServiceCoverageHeader::class.java).build()
                    ).use { csvParser ->
                        CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            if(isResetRequested) return null

                            var executionStatus = 0
                            var executionSummary = "N/A"
                            var isUpdate = false
                            try {
                                val coverageName = csvRecord.get(CoverageName)
                                val coverageDescription = csvRecord.get(CoverageDescription)
                                val ceMeet = csvRecord.get(CeMeet)

                                val weekDayCoverageMap = mapOf(
                                    CoverageWeekDay.Sunday to prepareWeekDayCoverage(CoverageWeekDay.Sunday, csvRecord),
                                    CoverageWeekDay.Monday to prepareWeekDayCoverage(CoverageWeekDay.Monday, csvRecord),
                                    CoverageWeekDay.Tuesday to prepareWeekDayCoverage(
                                        CoverageWeekDay.Tuesday,
                                        csvRecord
                                    ),
                                    CoverageWeekDay.Wednesday to prepareWeekDayCoverage(
                                        CoverageWeekDay.Wednesday,
                                        csvRecord
                                    ),
                                    CoverageWeekDay.Thursday to prepareWeekDayCoverage(
                                        CoverageWeekDay.Thursday,
                                        csvRecord
                                    ),
                                    CoverageWeekDay.Friday to prepareWeekDayCoverage(CoverageWeekDay.Friday, csvRecord),
                                    CoverageWeekDay.Saturday to prepareWeekDayCoverage(
                                        CoverageWeekDay.Saturday,
                                        csvRecord
                                    )
                                )

                                val serviceSeverity = csvRecord.get(ServiceSeverity)
                                val serviceReactionTime = csvRecord.get(ServiceReactionTime)
                                val serviceNbdFlag = csvRecord.get(ServiceNBDFlag)

                                val serviceNbdResponseFlag1Critical = csvRecord.get(ServiceNbdResponseFlag1Critical)
                                val serviceNbdResponseFlag2Urgent = csvRecord.get(ServiceNbdResponseFlag2Urgent)
                                val serviceNbdResponseFlag3NonUrgent = csvRecord.get(ServiceNbdResponseFlag3NonUrgent)
                                val serviceNbdResponseFlag4Appointment =
                                    csvRecord.get(ServiceNbdResponseFlag4Appointment)
                                val serviceNbdResponseFlagExceptionA = csvRecord.get(ServiceNbdResponseFlagExceptionA)
                                val serviceNbdResponseFlagExceptionB = csvRecord.get(ServiceNbdResponseFlagExceptionB)

                                val serviceNbdResolveFlag1Critical = csvRecord.get(ServiceNbdResolveFlag1Critical)
                                val serviceNbdResolveFlag2Urgent = csvRecord.get(ServiceNbdResolveFlag2Urgent)
                                val serviceNbdResolveFlag3NonUrgent = csvRecord.get(ServiceNbdResolveFlag3NonUrgent)
                                val serviceNbdResolveFlag4Appointment = csvRecord.get(ServiceNbdResolveFlag4Appointment)
                                val serviceNbdResolveFlagExceptionA = csvRecord.get(ServiceNbdResolveFlagExceptionA)
                                val serviceNbdResolveFlagExceptionB = csvRecord.get(ServiceNbdResolveFlagExceptionB)
                                val holidayCoverage = csvRecord.get(HolidayCoverage)

                                if (validateRecord(csvRecord)) {
                                    var serviceCoverage = serviceCoverageRepository.findByCoverage(coverageName)

                                    if(serviceCoverage == null) {
                                        logger.debug("Coverage record in file does not exist in DB and will be added - ${csvRecord.get(CoverageName)}")
                                        serviceCoverage = ServiceCoverage(
                                                coverage = coverageName,
                                                createdBy = modifiedBy,
                                                createdAt = LocalDateTime.now()
                                            )
                                        executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                        isUpdate = true
                                    } else {
                                        logger.debug("Comparing coverage record - $coverageName")
                                        executionSummary = compareCoverageRecord(csvRecord, serviceCoverage)
                                        executionSummary+= compareWeekDayCoverageRecords(weekDayCoverageMap, serviceCoverage)
                                        if(executionSummary.isBlank()) {
                                            logger.debug("Coverage record in file is identical to database, hence skipped")
                                            executionSummary = "Record Unchanged, Timestamp:${LocalDateTime.now()}"
                                            executionStatus = 2
                                        } else {
                                            logger.debug("Coverage record in file is different to database, hence will be updated")
                                            isUpdate = true
                                            executionSummary = "Record Updated, Timestamp:${LocalDateTime.now()}; " + executionSummary
                                        }
                                    }
                                    if(isUpdate) {
                                        serviceCoverageRepository.save(
                                            serviceCoverage.copy(
                                                coverage = coverageName,
                                                description = coverageDescription,
                                                ceMeet = ceMeet,
                                                serviceSeverity = serviceSeverity,
                                                serviceReactionTime = serviceReactionTime,
                                                serviceNbdFlag = serviceNbdFlag,
                                                serviceNbdResponseCritical = serviceNbdResponseFlag1Critical,
                                                serviceNbdResponseUrgent = serviceNbdResponseFlag2Urgent,
                                                serviceNbdResponseNonUrgent = serviceNbdResponseFlag3NonUrgent,
                                                serviceNbdResponseAppointment = serviceNbdResponseFlag4Appointment,
                                                serviceNbdResponseExceptionA = serviceNbdResponseFlagExceptionA,
                                                serviceNbdResponseExceptionB = serviceNbdResponseFlagExceptionB,
                                                serviceNbdResolveCritical = serviceNbdResolveFlag1Critical,
                                                serviceNbdResolveUrgent = serviceNbdResolveFlag2Urgent,
                                                serviceNbdResolveNonUrgent = serviceNbdResolveFlag3NonUrgent,
                                                serviceNbdResolveAppointment = serviceNbdResolveFlag4Appointment,
                                                serviceNbdResolveExceptionA = serviceNbdResolveFlagExceptionA,
                                                serviceNbdResolveExceptionB = serviceNbdResolveFlagExceptionB,
                                                holidayCoverage = holidayCoverage,
                                                serviceCoverageWeekDays = weekDayCoverageMap.values.toMutableSet(),
                                                updatedBy = modifiedBy,
                                                updatedAt = LocalDateTime.now()
                                            )
                                        )
                                        executionStatus = 1
                                    }
                                    successCount++
                                } else {
                                    failedCount++
                                }

                            } catch (e: Exception) {
                                failedCount++
                                executionSummary =
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }

                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                (when(executionStatus){
                                    0 -> "Fail"
                                    1 -> "Success"
                                    2 -> "Skipped"
                                    else -> ""
                                }),
                                executionSummary
                            )
                            // Used to identify the header record and run one-time validations
                            recordCount++
                        }
                    }
                }
            }

        }

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun validateRecord(csvRecord: CSVRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                csvRecord.get(CoverageName).validate(
                    fieldName = "CoverageName", mandatory = true, maxLen = 50
                ), csvRecord.get(CoverageDescription).validate(
                    fieldName = "CoverageDescription", mandatory = true, maxLen = 200
                )
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }
        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }

        return true
    }

    private fun isValidCoveragesFromCustomerMap(importFile: File, summaryFile: File): Boolean {
        val csvCoverages = mutableSetOf<String>()
        var i = 0
        var headerLine = ""
        importFile.bufferedReader().use { inBufferedReader ->
            if (i == 0) {
                headerLine = inBufferedReader.readLine() + ",ExecutionStatus,ExecutionSummary"
            }
            CSVParser(
                inBufferedReader, CSVFormat.Builder.create().setHeader(ServiceCoverageHeader::class.java).build()
            ).use { csvParser ->
                for (csvRecord in csvParser) {
                    csvCoverages.add(csvRecord.get(CoverageName))
                    i++
                }
            }
        }
        // Load the distinct CoverageCodes from AssetClassServiceMap table in a list
        val assetClassServiceMapCoverages:List<String> = assetClassServiceMapRepository.findUniqueCoverageCodes()
        logger.debug("Distinct coverages from customer map: $assetClassServiceMapCoverages; Coverages from file: $csvCoverages")

        if(assetClassServiceMapCoverages.isEmpty()) {
            logger.info("Customer Map in database is empty. First time upload")
            return true
        }

        val diffCoverages = assetClassServiceMapCoverages.subtract(csvCoverages)
        logger.debug("Difference between DB and File = $diffCoverages")
        if(diffCoverages.isEmpty()) {
            logger.info("CSV File contains all the coverage codes used in Customer Map from database")
        } else {
            logger.info("CSV File does not contain all the coverage codes used in Customer Map from database")
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                outBufferedWriter.write(headerLine + System.lineSeparator())
                outBufferedWriter.write("$coverageFileEmptyLine,Fail,\"Missing coverage codes: [${diffCoverages.joinToString("; ")}]; Timestamp: ${LocalDateTime.now()}\"")
            }
            return false
        }
        return true
    }

    private fun compareCoverageRecord(csvRecord: CSVRecord, dbCoverage: ServiceCoverage): String {
        var changes = ""
        logger.debug("Comparing coverage record attributes...")
        if(csvRecord.get(CoverageDescription) != dbCoverage.description) {
            changes+="CoverageDescription: ${dbCoverage.description} --> ${csvRecord.get(CoverageDescription)}; "
        }
        if(csvRecord.get(CeMeet) != dbCoverage.ceMeet) {
            changes+="CeMeet: ${dbCoverage.ceMeet} --> ${csvRecord.get(CoverageDescription)}; "
        }
        if(csvRecord.get(ServiceSeverity) != dbCoverage.serviceSeverity) {
            changes+="ServiceSeverity: ${dbCoverage.serviceSeverity} --> ${csvRecord.get(ServiceSeverity)}; "
        }
        if(csvRecord.get(ServiceReactionTime) != dbCoverage.serviceReactionTime) {
            changes+="ServiceReactionTime: ${dbCoverage.serviceReactionTime} --> ${csvRecord.get(ServiceReactionTime)}; "
        }
        if(csvRecord.get(ServiceNBDFlag) != dbCoverage.serviceNbdFlag) {
            changes+="ServiceNBDFlag: ${dbCoverage.serviceNbdFlag} --> ${csvRecord.get(ServiceNBDFlag)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlag1Critical) != dbCoverage.serviceNbdResponseCritical) {
            changes+="ServiceNbdResponseFlag1Critical: ${dbCoverage.serviceNbdResponseCritical} --> ${csvRecord.get(ServiceNbdResponseFlag1Critical)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlag2Urgent) != dbCoverage.serviceNbdResponseUrgent) {
            changes+="ServiceNbdResponseFlag2Urgent: ${dbCoverage.serviceNbdResponseUrgent} --> ${csvRecord.get(ServiceNbdResponseFlag2Urgent)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlag3NonUrgent) != dbCoverage.serviceNbdResponseNonUrgent) {
            changes+="ServiceNbdResponseFlag3NonUrgent: ${dbCoverage.serviceNbdResponseNonUrgent} --> ${csvRecord.get(ServiceNbdResponseFlag3NonUrgent)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlag4Appointment) != dbCoverage.serviceNbdResponseAppointment) {
            changes+="ServiceNbdResponseFlag4Appointment: ${dbCoverage.serviceNbdResponseAppointment} --> ${csvRecord.get(ServiceNbdResponseFlag4Appointment)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlagExceptionA) != dbCoverage.serviceNbdResponseExceptionA) {
            changes+="ServiceNbdResponseFlagExceptionA: ${dbCoverage.serviceNbdResponseExceptionA} --> ${csvRecord.get(ServiceNbdResponseFlagExceptionA)}; "
        }
        if(csvRecord.get(ServiceNbdResponseFlagExceptionB) != dbCoverage.serviceNbdResponseExceptionB) {
            changes+="ServiceNbdResponseFlagExceptionB: ${dbCoverage.serviceNbdResponseExceptionB} --> ${csvRecord.get(ServiceNbdResponseFlagExceptionB)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlag1Critical) != dbCoverage.serviceNbdResolveCritical) {
            changes+="ServiceNbdResolveFlag1Critical: ${dbCoverage.serviceNbdResolveCritical} --> ${csvRecord.get(ServiceNbdResolveFlag1Critical)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlag2Urgent) != dbCoverage.serviceNbdResolveUrgent) {
            changes+="ServiceNbdResolveFlag2Urgent: ${dbCoverage.serviceNbdResolveUrgent} --> ${csvRecord.get(ServiceNbdResolveFlag2Urgent)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlag3NonUrgent) != dbCoverage.serviceNbdResolveNonUrgent) {
            changes+="ServiceNbdResolveFlag3NonUrgent: ${dbCoverage.serviceNbdResolveNonUrgent} --> ${csvRecord.get(ServiceNbdResolveFlag3NonUrgent)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlag4Appointment) != dbCoverage.serviceNbdResolveAppointment) {
            changes+="ServiceNbdResolveFlag4Appointment: ${dbCoverage.serviceNbdResolveAppointment} --> ${csvRecord.get(ServiceNbdResolveFlag4Appointment)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlagExceptionA) != dbCoverage.serviceNbdResolveExceptionA) {
            changes+="ServiceNbdResolveFlagExceptionA: ${dbCoverage.serviceNbdResolveExceptionA} --> ${csvRecord.get(ServiceNbdResolveFlagExceptionA)}; "
        }
        if(csvRecord.get(ServiceNbdResolveFlagExceptionB) != dbCoverage.serviceNbdResolveExceptionB) {
            changes+="ServiceNbdResolveFlagExceptionB: ${dbCoverage.serviceNbdResolveExceptionB} --> ${csvRecord.get(ServiceNbdResolveFlagExceptionB)}; "
        }
        if(csvRecord.get(HolidayCoverage) != dbCoverage.holidayCoverage) {
            changes+="HolidayCoverage: ${dbCoverage.holidayCoverage} --> ${csvRecord.get(HolidayCoverage)}; "
        }

        if(changes.isNotBlank()) {
            changes = "FIELDS CHANGED: (ServiceCoverage): $changes"
        }

        return changes
    }

    private fun compareWeekDayCoverageRecords(weekDayCoverageMap: Map<CoverageWeekDay, ServiceCoverageWeekDay>,
                                             dbCoverage: ServiceCoverage): String  {
        var changes = ""
        logger.debug("Comparing coverage weekday record attributes...")
        // Compare coverage weekday attributes with database
        val dbCoverageWeekDays = dbCoverage.serviceCoverageWeekDays

        for(dbCoverageWeekDay in dbCoverageWeekDays) {
            val weekDayName = dbCoverageWeekDay.weekDay
            val csvServiceCoverageWeekDay = weekDayCoverageMap[weekDayName]
            if(csvServiceCoverageWeekDay?.coverageStart != dbCoverageWeekDay.coverageStart) {
                changes+="$weekDayName CoverageStart: ${dbCoverageWeekDay.coverageStart} --> ${csvServiceCoverageWeekDay?.coverageStart}; "
            }
            if(csvServiceCoverageWeekDay?.coverageBreakStart != dbCoverageWeekDay.coverageBreakStart) {
                changes+="$weekDayName CoverageBreakStart: ${dbCoverageWeekDay.coverageBreakStart} --> ${csvServiceCoverageWeekDay?.coverageBreakStart}; "
            }
            if(csvServiceCoverageWeekDay?.coverageBreakEnd != dbCoverageWeekDay.coverageBreakEnd) {
                changes+="$weekDayName coverageBreakEnd: ${dbCoverageWeekDay.coverageBreakEnd} ${csvServiceCoverageWeekDay?.coverageBreakEnd}; "
            }
            if(csvServiceCoverageWeekDay?.coverageEnd != dbCoverageWeekDay.coverageEnd) {
                changes+="$weekDayName CoverageEnd: ${dbCoverageWeekDay.coverageEnd} --> ${csvServiceCoverageWeekDay?.coverageEnd}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTime != dbCoverageWeekDay.reactionTime) {
                changes+="$weekDayName ReactionTime: ${dbCoverageWeekDay.reactionTime} --> ${csvServiceCoverageWeekDay?.reactionTime}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTime != dbCoverageWeekDay.resolutionTime) {
                changes+="$weekDayName ResolutionTime: ${dbCoverageWeekDay.resolutionTime} --> ${csvServiceCoverageWeekDay?.resolutionTime}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeCritical != dbCoverageWeekDay.reactionTimeCritical) {
                changes+="$weekDayName ReactionTime1Critical: ${dbCoverageWeekDay.reactionTimeCritical} --> ${csvServiceCoverageWeekDay?.reactionTimeCritical}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeCritical != dbCoverageWeekDay.resolutionTimeCritical) {
                changes+="$weekDayName ResolutionTime1Critical: ${dbCoverageWeekDay.resolutionTimeCritical} --> ${csvServiceCoverageWeekDay?.resolutionTimeCritical}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeUrgent != dbCoverageWeekDay.reactionTimeUrgent) {
                changes+="$weekDayName ReactionTime2Urgent: ${dbCoverageWeekDay.reactionTimeUrgent} --> ${csvServiceCoverageWeekDay?.reactionTimeUrgent}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeUrgent != dbCoverageWeekDay.resolutionTimeUrgent) {
                changes+="$weekDayName ResolutionTime2Urgent: ${dbCoverageWeekDay.resolutionTimeUrgent} --> ${csvServiceCoverageWeekDay?.resolutionTimeUrgent}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeNotUrgent != dbCoverageWeekDay.reactionTimeNotUrgent) {
                changes+="$weekDayName ReactionTime3NotUrgent: ${dbCoverageWeekDay.reactionTimeNotUrgent} --> ${csvServiceCoverageWeekDay?.reactionTimeNotUrgent}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeNotUrgent != dbCoverageWeekDay.resolutionTimeNotUrgent) {
                changes+="$weekDayName ResolutionTime3NotUrgent: ${dbCoverageWeekDay.resolutionTimeNotUrgent} --> ${csvServiceCoverageWeekDay?.resolutionTimeNotUrgent}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeAppointment != dbCoverageWeekDay.reactionTimeAppointment) {
                changes+="$weekDayName ReactionTime4Appointment: ${dbCoverageWeekDay.reactionTimeAppointment} --> ${csvServiceCoverageWeekDay?.reactionTimeAppointment}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeAppointment != dbCoverageWeekDay.resolutionTimeAppointment) {
                changes+="$weekDayName ResolutionTime4Appointment: ${dbCoverageWeekDay.resolutionTimeAppointment} --> ${csvServiceCoverageWeekDay?.resolutionTimeAppointment}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeExceptionA != dbCoverageWeekDay.reactionTimeExceptionA) {
                changes+="$weekDayName ReactionTimeExceptionA: ${dbCoverageWeekDay.reactionTimeExceptionA} --> ${csvServiceCoverageWeekDay?.reactionTimeExceptionA}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeExceptionA != dbCoverageWeekDay.resolutionTimeExceptionA) {
                changes+="$weekDayName ResolutionTimeExceptionA: ${dbCoverageWeekDay.resolutionTimeExceptionA} --> ${csvServiceCoverageWeekDay?.resolutionTimeExceptionA}; "
            }
            if(csvServiceCoverageWeekDay?.reactionTimeExceptionB != dbCoverageWeekDay.reactionTimeExceptionB) {
                changes+="$weekDayName ReactionTimeExceptionB: ${dbCoverageWeekDay.reactionTimeExceptionB} --> ${csvServiceCoverageWeekDay?.reactionTimeExceptionB}; "
            }
            if(csvServiceCoverageWeekDay?.resolutionTimeExceptionB != dbCoverageWeekDay.resolutionTimeExceptionB) {
                changes+="$weekDayName ResolutionTimeExceptionB: ${dbCoverageWeekDay.resolutionTimeExceptionB} --> ${csvServiceCoverageWeekDay?.resolutionTimeExceptionB}; "
            }
        }
        if(changes.isNotBlank()) {
            changes = "FIELDS CHANGED: (WeekdayCoverage): $changes"
        }
        return changes
    }
    private fun getWeekDayCoverageMap(csvRecord: CSVRecord): Map<CoverageWeekDay, ServiceCoverageWeekDay> {
        return mapOf(
            CoverageWeekDay.Sunday to prepareWeekDayCoverage(CoverageWeekDay.Sunday, csvRecord),
            CoverageWeekDay.Monday to prepareWeekDayCoverage(CoverageWeekDay.Monday, csvRecord),
            CoverageWeekDay.Tuesday to prepareWeekDayCoverage(
                CoverageWeekDay.Tuesday,
                csvRecord
            ),
            CoverageWeekDay.Wednesday to prepareWeekDayCoverage(
                CoverageWeekDay.Wednesday,
                csvRecord
            ),
            CoverageWeekDay.Thursday to prepareWeekDayCoverage(
                CoverageWeekDay.Thursday,
                csvRecord
            ),
            CoverageWeekDay.Friday to prepareWeekDayCoverage(CoverageWeekDay.Friday, csvRecord),
            CoverageWeekDay.Saturday to prepareWeekDayCoverage(
                CoverageWeekDay.Saturday,
                csvRecord
            )
        )
    }


    private fun prepareWeekDayCoverage(weekDay: CoverageWeekDay, csvRecord: CSVRecord): ServiceCoverageWeekDay {
        val weekDayName = weekDay.name
        val coverageStart = csvRecord.get(enumValueOfOrNull<ServiceCoverageHeader>("CoverageStart$weekDayName"))
        val coverageBreakStart = csvRecord.get("CoverageBreakStart$weekDayName")
        val coverageBreakEnd = csvRecord.get("CoverageBreakEnd$weekDayName")
        val coverageEnd = csvRecord.get("CoverageEnd$weekDayName")
        val reactionTime = csvRecord.get("ReactionTime$weekDayName")
        val resolutionTime = csvRecord.get("ResolutionTime$weekDayName")
        val reactionTime1Critical = csvRecord.get("ReactionTime1Critical$weekDayName")
        val resolutionTime1Critical = csvRecord.get("ResolutionTime1Critical$weekDayName")
        val reactionTime2Urgent = csvRecord.get("ReactionTime2Urgent$weekDayName")
        val resolutionTime2Urgent = csvRecord.get("ResolutionTime2Urgent$weekDayName")
        val reactionTime3NotUrgent = csvRecord.get("ReactionTime3NotUrgent$weekDayName")
        val resolutionTime3NotUrgent = csvRecord.get("ResolutionTime3NotUrgent$weekDayName")
        val reactionTime4Appointment = csvRecord.get("ReactionTime4Appointment$weekDayName")
        val resolutionTime4Appointment = csvRecord.get("ResolutionTime4Appointment$weekDayName")
        val reactionTimeExceptionA = csvRecord.get("ReactionTimeExceptionA$weekDayName")
        val resolutionTimeExceptionA = csvRecord.get("ResolutionTimeExceptionA$weekDayName")
        val reactionTimeExceptionB = csvRecord.get("ReactionTimeExceptionB$weekDayName")
        val resolutionTimeExceptionB = csvRecord.get("ResolutionTimeExceptionB$weekDayName")

        return ServiceCoverageWeekDay(
            weekDay = weekDay,
            coverageStart = coverageStart,
            coverageBreakStart = coverageBreakStart,
            coverageBreakEnd = coverageBreakEnd,
            coverageEnd = coverageEnd,
            reactionTime = reactionTime,
            resolutionTime = resolutionTime,
            reactionTimeCritical = reactionTime1Critical,
            resolutionTimeCritical = resolutionTime1Critical,
            reactionTimeUrgent = reactionTime2Urgent,
            resolutionTimeUrgent = resolutionTime2Urgent,
            reactionTimeNotUrgent = reactionTime3NotUrgent,
            resolutionTimeNotUrgent = resolutionTime3NotUrgent,
            reactionTimeAppointment = reactionTime4Appointment,
            resolutionTimeAppointment = resolutionTime4Appointment,
            reactionTimeExceptionA = reactionTimeExceptionA,
            resolutionTimeExceptionA = resolutionTimeExceptionA,
            reactionTimeExceptionB = reactionTimeExceptionB,
            resolutionTimeExceptionB = resolutionTimeExceptionB
        )
    }

}