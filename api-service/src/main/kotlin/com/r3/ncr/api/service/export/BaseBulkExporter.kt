package com.r3.ncr.api.service.export

import org.hibernate.ScrollMode
import org.hibernate.ScrollableResults
import java.io.BufferedWriter
import java.io.File
import java.time.LocalDateTime
import org.hibernate.query.Query as HibernateQuery

abstract class BaseBulkExporter {

    abstract fun processExportFile(baseFileLocation: String, fileIdentifier: String, startTs: Long): File

    fun prepareSummaryHeader(outWriter: BufferedWriter, headers: List<String>) {
        headers.forEach { header ->
            outWriter.write(header)
        }
        outWriter.write(System.lineSeparator())
    }

    @Suppress("UNCHECKED_CAST")
    fun scrollableResults(
        q: jakarta.persistence.Query,
        fetchSize: Int = 50,
        isCacheable: Boolean = false,
        isReadOnly: Boolean = true
    ): ScrollableResults<Any?> {
        // Unwrap the JPA query to Hibernate query
        val hquery = q.unwrap(HibernateQuery::class.java) as HibernateQuery<Any?>

        // Use setter methods in Hibernate 6
        hquery.setFetchSize(fetchSize)
        hquery.setCacheable(isCacheable)
        hquery.setReadOnly(isReadOnly)

        // Return ScrollableResults (generic) with FORWARD_ONLY mode
        return hquery.scroll(ScrollMode.FORWARD_ONLY)
    }

}