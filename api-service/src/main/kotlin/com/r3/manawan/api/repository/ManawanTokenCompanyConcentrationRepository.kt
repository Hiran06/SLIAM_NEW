package com.r3.manawan.api.repository

import com.r3.manawan.api.model.ManawanTokenCompanyConcentration
import com.r3.manawan.api.repository.projections.CompanyConcentrationPj
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface ManawanTokenCompanyConcentrationRepository : JpaRepository<ManawanTokenCompanyConcentration, String> {

    @Query(
        """
        select
          customer_name_1 as company, total_count as totalCount, rank as rank
        from
          (select
             *,
             rank() over (order by total_count desc) as rank
          from 
            (
                 select count(customer_name_1) total_count, customer_name_1
                 from basistokens 
                 where manawan_token_id = :manawanTokenId 
                 and status = 'Completed'
                 group by customer_name_1
             ) bt
          ) subquery
        where rank <= 5
    """,
        nativeQuery = true
    )
    fun findCompanyConcentrationByManawanToken(manawanTokenId: String): List<CompanyConcentrationPj>?
}
