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
import com.r3.ncr.api.repository.ServiceCoverageRepository
import com.r3.ncr.api.service.import.ServiceCoverageBulkImporter.ServiceCoverageHeader.*
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime

@Component
class ServiceCoverageBulkImporter(
    private val serviceCoverageRepository: ServiceCoverageRepository
) : BaseBulkImporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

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
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(ServiceCoverageHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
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
                                    val serviceCoverage =
                                        serviceCoverageRepository.findByCoverage(coverageName) ?: ServiceCoverage(
                                            coverage = coverageName,
                                            createdBy = modifiedBy,
                                            createdAt = LocalDateTime.now()
                                        )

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
                                    executionStatus = true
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
                                (if (executionStatus) "Success" else "Fail"),
                                executionSummary
                            )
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