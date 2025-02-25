package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File

abstract class BaseBulkImporter {

    abstract fun processImportFile(modifiedBy: String, importFile: File, summaryFile: File, fileId: String,isFullUpload: Boolean =false): ImportExecutionResponse

    fun prepareSummaryHeader(inReader: BufferedReader, outWriter: BufferedWriter, skipLine: Int){
        var i = 0
        while (i < skipLine){
            outWriter.write(inReader.readLine())
            if(i == 0){
                outWriter.write(",ExecutionStatus,ExecutionSummary")
            }
            outWriter.write(System.lineSeparator())
            i++
        }
    }

}