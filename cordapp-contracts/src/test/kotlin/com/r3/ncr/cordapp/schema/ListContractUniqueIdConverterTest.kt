package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.asset.ContractUniqueId
import org.junit.Test
import kotlin.test.assertEquals

class ListContractUniqueIdConverterTest {

    @Test
    fun `assert that contractUniqueId are correctly converted`() {
        assertEquals(
            "10025421-R01",
            ListContractUniqueIdConverter().convertToDatabaseColumn(
                listOf(
                    ContractUniqueId(
                        contractNbr = "10025421",
                        contractModifier = "R01"
                    )
                )
            )
        )

        assertEquals(
            "10025421-R01,10035421-R02",
            ListContractUniqueIdConverter().convertToDatabaseColumn(
                listOf(
                    ContractUniqueId(
                        contractNbr = "10025421",
                        contractModifier = "R01"
                    ), ContractUniqueId(contractNbr = "10035421", contractModifier = "R02")
                )
            )
        )

        val expectedUniqueIdList = listOf(
            ContractUniqueId(contractNbr = "10025421", contractModifier = "R01"),
            ContractUniqueId(contractNbr = "10035421", contractModifier = "R02")
        )
        val convertedList = ListContractUniqueIdConverter().convertToEntityAttribute("10025421-R01,10035421-R02")
        assertEquals(expectedUniqueIdList.size, convertedList!!.size)
    }

}