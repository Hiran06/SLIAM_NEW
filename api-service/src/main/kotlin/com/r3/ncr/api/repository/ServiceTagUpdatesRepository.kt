package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ServiceTagUpdates
import jakarta.persistence.Tuple
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
interface ServiceTagUpdatesRepository : JpaRepository<ServiceTagUpdates, String?>, JpaSpecificationExecutor<ServiceTagUpdates> {

    fun findByAssetIdAndStatus(assetId: String, status: ServiceTagUpdates.ServiceTagUpdateStatus): ServiceTagUpdates?

    @Query(value = """SELECT a.product_id, a.serial_nbr, a.item_instance, a.prev_customer_nbr, a.customer_id, a.prev_site_nbr, a.site_id, a.software_key_id, st.new_service_tag from service_tag_updates st JOIN assets a on a.ID = st.ASSET_ID 
        where st.status = :status""", nativeQuery = true)
    fun findRecordsInPendingSync(status: String): List<Tuple>

    fun findByAssetIdInAndStatus(assetIds: List<String>, status: ServiceTagUpdates.ServiceTagUpdateStatus) : List<ServiceTagUpdates>

    fun findByNewServiceTagLikeIgnoreCaseAndStatus(serviceTag: String?, status: ServiceTagUpdates.ServiceTagUpdateStatus): List<ServiceTagUpdates?>

    fun findByNewServiceTagLikeIgnoreCaseAndStatusAndUpdateRequestedBy(serviceTag: String?, status: ServiceTagUpdates.ServiceTagUpdateStatus, customerName: String?): List<ServiceTagUpdates?>

    @Query(value = """SELECT status, COUNT(*) FROM service_tag_updates GROUP BY status""", nativeQuery = true)
    fun findCountForAllStatusForServiceTagUpdates(): List<Array<Any>>

    fun findByNewServiceTagIgnoreCaseAndStatus(serviceTag: String?, status: ServiceTagUpdates.ServiceTagUpdateStatus): List<ServiceTagUpdates?>

    @Query(value = """SELECT stu.* from service_tag_updates stu JOIN Assets a on a.ID = stu.asset_id JOIN Customers c on c.ID = a.CUSTOMER_ID
                where lower(stu.new_service_tag) = lower(:serviceTag) AND c.CUSTOMER_NBR = :customerNbr and stu.status = :status""",
        nativeQuery = true)
    fun findExistingUpdateRequestsForCustomer(serviceTag: String?, customerNbr: String?, status: String): List<ServiceTagUpdates>

    @Query(value = """SELECT COUNT(*) FROM service_tag_updates where update_request_time_stamp >= :cutOff or update_complete_time_stamp >= :cutOff""", nativeQuery = true)
    fun findRecentlyUpdatedCoount(cutOff: Instant): Long

    fun findByNewServiceTagIgnoreCaseAndStatusAndUpdateRequestedBy(
        serviceTag: String?,
        status: ServiceTagUpdates.ServiceTagUpdateStatus,
        updateRequestedBy: String?
    ): List<ServiceTagUpdates?>
}