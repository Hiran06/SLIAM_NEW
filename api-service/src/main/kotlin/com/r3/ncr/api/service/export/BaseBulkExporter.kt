package com.r3.ncr.api.service.export

import org.hibernate.ScrollMode
import org.hibernate.ScrollableResults
import java.io.BufferedWriter
import java.io.File
import jakarta.persistence.Query

abstract class BaseBulkExporter {

    abstract fun processExportFile(baseFileLocation: String, fileIdentifier: String): File

    fun prepareSummaryHeader(outWriter: BufferedWriter, headers: List<String>) {
        headers.forEach { header ->
            outWriter.write(header)
        }
        outWriter.write(System.lineSeparator())
    }

    fun scrollableResults(q: Query, fetchSize: Int = 50, isCacheable: Boolean = false, isReadOnly: Boolean = true): ScrollableResults {
        val hquery: org.hibernate.query.Query<*> = q.unwrap(org.hibernate.query.Query::class.java)
        hquery.fetchSize = fetchSize
        hquery.isCacheable = isCacheable
        hquery.isReadOnly = isReadOnly
        return hquery.scroll(ScrollMode.FORWARD_ONLY)
    }

}