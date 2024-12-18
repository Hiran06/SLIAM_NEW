package com.r3.ncr.api.repository

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import javax.persistence.EntityManager
import javax.persistence.PersistenceContext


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

    @Transactional
    override fun truncateTables(truncateTableNames: String) {
        val sql = "TRUNCATE TABLE $truncateTableNames CASCADE"
        entityManager.createNativeQuery(sql).executeUpdate()
    }

    @Transactional
    override fun fetchTruncateTableNames(): String {
        val sql =
            "SELECT STRING_AGG(tablename,',') FROM pg_tables WHERE  schemaname = 'public' AND tablename not in ('databasechangelog')"
        return entityManager.createNativeQuery(sql).singleResult as String
    }

}