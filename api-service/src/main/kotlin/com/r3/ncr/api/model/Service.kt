package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceCategory
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import java.util.Random
import javax.persistence.*

@Entity
@Table(name = "services")
data class Service(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String?,

    @Column(name = "service_category")
    val serviceCategory: ServiceCategory?,

    @Column(name = "service_desc")
    val serviceDesc: String?,

    @Column(name = "contract_id")
    val contractId: String?,

    @Column(name = "asset_id")
    val assetId: String?,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

) {
    constructor(id: String?, serviceCategory: ServiceCategory?, contractId: String?, assetId: String?) : this(
        id,
        serviceCategory.toString(),
        serviceCategory,
        serviceCategory?.name,
        contractId,
        assetId,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )

    constructor(id: String) : this(id, null, null, null)

    constructor(serviceCategory: ServiceCategory?) : this("", serviceCategory, null, null)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Service

        if (id != other.id) return false
        if (serviceCategory != other.serviceCategory) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id?.hashCode() ?: 0
        result = 31 * result + (serviceCategory?.hashCode() ?: 0)
        return result
    }


}