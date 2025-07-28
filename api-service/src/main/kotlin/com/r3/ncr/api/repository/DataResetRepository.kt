package com.r3.ncr.api.repository

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext


interface DateResetRepository {
    fun truncateTables(truncateTableNames: String)
    fun fetchTruncateTableNames(): String
}

@Repository
open class DateResetRepositoryImpl : DateResetRepository {
    companion object {
        val logger: Logger = LoggerFactory.getLogger(DateResetRepositoryImpl::class.java)
    }

    @PersistenceContext
    lateinit var entityManager: EntityManager

   /* @Transactional
    override fun truncateTables(truncateTableNames: String) {
        val sql = "TRUNCATE TABLE $truncateTableNames CASCADE"
        entityManager.createNativeQuery(sql).executeUpdate()
    }*/

    @Transactional
    override fun truncateTables(tableNames: String) {
        //Requested tables to truncate
        val requestedTables = tableNames
            .split(",")
            .map { it.trim().lowercase() }

        val truncateTableNames = fetchTruncateTableNames()
        //Whitelisted tables for truncation
        val allowedTables: Set<String> = truncateTableNames
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        for (table in requestedTables) {
            if (table !in allowedTables) {
                throw IllegalArgumentException("Unauthorized table name: $table")
            }

            val sql = "TRUNCATE TABLE $table CASCADE"
            entityManager.createNativeQuery(sql).executeUpdate()
        }
    }

    @Transactional
    override fun fetchTruncateTableNames(): String {
        val sql =
            "SELECT STRING_AGG(tablename,',') FROM pg_tables WHERE  schemaname = 'public' AND tablename not in ('databasechangelog')"
        return entityManager.createNativeQuery(sql).singleResult as String
    }

}