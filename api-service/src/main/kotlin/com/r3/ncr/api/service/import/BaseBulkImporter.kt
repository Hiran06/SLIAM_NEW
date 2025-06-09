package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.util.concurrent.locks.Condition
import java.util.concurrent.locks.ReentrantLock

abstract class BaseBulkImporter {

    protected val lock = ReentrantLock()
    protected var isProcessing = false
    protected var isResetRequested = false
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    abstract fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean = false
    ): ImportExecutionResponse?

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

    fun validateImportFileLocation(uploadDir: String, importFile: File){
        val baseDir = File(uploadDir).canonicalFile
        val requestedFile = File(uploadDir, importFile.name).canonicalFile
        if (!requestedFile.path.startsWith(baseDir.path)) {
            throw SecurityException("Invalid file path access attempt: ${importFile.path}")
        }
    }


    fun terminateImport() {
        if(!isProcessing) return
        try{
            isResetRequested = true
            logger.info("Waiting for import to finish termination")
            lock.lock()
            logger.info("Data Import terminated")
            isResetRequested = false
        }finally {
            lock.unlock()
        }
    }

    fun startProcessing(){
        lock.lock()
        isProcessing = true
    }

    fun stopProcessing(){
        isProcessing = false
        lock.unlock()
    }

}