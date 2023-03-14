package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import org.apache.commons.io.FilenameUtils
import java.io.BufferedReader
import java.io.File
import java.io.Reader

abstract class BaseBulkImporter {

    abstract fun processImportFile(modifiedBy: String, importFile: File): ImportExecutionResponse

    fun createSummaryFile(uploadFile: File): File {
        val summaryFileName = FilenameUtils.getBaseName(uploadFile.name)+"_Summary"+"."+FilenameUtils.getExtension(uploadFile.name)
        val summaryFilePath = FilenameUtils.concat(uploadFile.parent, summaryFileName)

        val summaryFile = File(summaryFilePath)
        summaryFile.createNewFile()
        return summaryFile
    }

    fun skipLines(reader: BufferedReader, skipLine: Int){
        var i = 0
        while (i < skipLine){
            reader.readLine()
            i++
        }
    }


}