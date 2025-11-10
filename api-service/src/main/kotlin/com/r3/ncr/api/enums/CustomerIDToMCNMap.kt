package com.r3.ncr.api.enums

enum class CustomerIDToMCNMap (val emailId: String, val mcn: String){
    CADENCE_USER("cadence-user@r3ncrorg.onmicrosoft.com","33235"),
    VALLEYNATIONALBANK_USER("valleynationalbank-user@r3ncrorg.onmicrosoft.com", "28137"),
    GECU_USER("gecu-user@r3ncrorg.onmicrosoft.com", "6466970"),
    DOLLARBANK_USER("dollarbank-user@r3ncrorg.onmicrosoft.com", "58494"),
    ESL_USER("esl-user@r3ncrorg.onmicrosoft.com", "42886"),
    EASTWESTBANK_USER("eastwestbank-user@r3ncrorg.onmicrosoft.com", "4576637"),
    PLAINSCAPITAL_USER("plainscapital-user@r3ncrorg.onmicrosoft.com", "165673"),
    SANTANDER_USER("santander-user@r3ncrorg.onmicrosoft.com", "38353"),
    DELTA_USER("delta-user@r3ncrorg.onmicrosoft.com", "168866"),
    BECU_USER("becu-user@r3ncrorg.onmicrosoft.com", "7059"),
    ARVEST_USER("arvest-user@r3ncrorg.onmicrosoft.com", "14413"),
    EMPEOPLE_USER("empeople-user@r3ncrorg.onmicrosoft.com", "155985"),
    SOUTHCAROLINA_USER("southcarolina-user@r3ncrorg.onmicrosoft.com", "1935985"),
    DEMO_USER("demo_user1@r3ncrorg.onmicrosoft.com", "9999"),
    SRIJATI("srijati.chakrabarty@r3.com", "14413"),
    NCR_USER11("ncr-user11@r3ncrorg.onmicrosoft.com", "6466970,14413,165673")
    //MYSELF("ashutosh.meher@r3.com", "14413,1935985,168866")
}