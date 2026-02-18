package com.r3.ncr.api.enums

enum class FileType {
    customer_site,
    asset_ib_extract,
    asset_geotag_scan,
    service_contract,
    ServiceType,
    PIDMaster,
    AssetClassServiceMap,
    ServiceCoverage,
    complete_extract,
    new_scan_site_report,
    auto_rule_job,
    customer_asset_list_export,
    customer_list,
    non_mac_complete_extract
}

enum class ExportFileType{
    MAC_FILES,
    NON_MAC_FILES,
}