package com.r3.manawan.api.repository

import com.r3.manawan.api.model.ManawanTokenIndustryConcentration
import com.r3.manawan.api.repository.projections.IndustryConcentrationPj
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface ManawanTokenIndustryConcentrationRepository : JpaRepository<ManawanTokenIndustryConcentration, String> {

    @Query(
        """
        select
          customer_industry_code as customerIndustryCode, total_count as totalCount, rank as rank
        from
          (select
             *,
             rank() over (order by total_count desc) as rank
          from 
            (
                 select count(customer_industry_code) total_count, customer_industry_code
                 from basistokens 
                 where manawan_token_id = :manawanTokenId 
                 and status = 'Completed'
                 group by customer_industry_code
             ) bt
          ) subquery
        where rank <= 5
    """,
        nativeQuery = true
    )
    fun findIndustryConcentrationByManawanToken(manawanTokenId: String): List<IndustryConcentrationPj>?
}
