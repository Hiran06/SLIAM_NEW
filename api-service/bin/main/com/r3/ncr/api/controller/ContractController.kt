package com.r3.ncr.api.controller

import com.google.common.io.ByteStreams
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.model.ContractDoc
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.InputStreamResource
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.util.StringUtils
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.io.FileInputStream
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.Principal
import java.util.*


@RestController
@RequestMapping("/contracts")
class ContractController(private var contractService: ContractService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createContract(principal: Principal?, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        return try {
            val contractId = contractService.createContract(contractDto.toModel(principal.getName()))
            ResponseEntity(contractService.getContractById(contractId).toContractDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/{contractId}/services")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createContractService(
        principal: Principal?,
        @PathVariable contractId: String,
        @RequestBody contractServiceDto: ContractServiceDto
    ): ResponseEntity<Any?> {
        return try {
            val contractServiceId = contractService.createContractService(contractId, contractServiceDto.toModel(principal.getName()))
            ResponseEntity(
                contractService.getContractServiceById(contractServiceId).toContractServiceDto(),
                HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/{contractId}/docs")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun uploadContractDoc(
        principal: Principal?,
        @PathVariable contractId: String,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any?> {
        return try {
            //TODO:: Verify the all applicable file formats of Contract document

            val fileStorageLocation = Paths.get("$downloadDir/contract-doc/$contractId").toAbsolutePath().normalize()

            val fileName = StringUtils.cleanPath(file.originalFilename!!)
            val fileChecksum = MessageDigest.getInstance("MD5").digest(ByteStreams.toByteArray(file.inputStream))
            val docUUID = UUID.randomUUID().toString()

            Files.createDirectories(fileStorageLocation)

            // Check if the file's name contains invalid characters
            if (fileName.contains("..")) {
                return ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.FILE_UPLOAD_BAD_FILE_NAME,
                        "Filename contains invalid path sequence $fileName"
                    ),
                    HttpStatus.BAD_REQUEST
                )
            }

            // Copy file to the target location (Replacing existing file with the same name)
            val targetLocation = fileStorageLocation.resolve(file.name)

            val contract = contractService.getContractById(contractId)
            contractService.createContractDoc(
                ContractDoc(
                    docUUID,
                    fileName,
                    targetLocation.toString(),
                    fileChecksum.toString(),
                    contract,
                    principal?.name!!
                )
            )

            Files.copy(file.inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING)
            return ResponseEntity("Upload Successful", HttpStatus.OK)

        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }


    @GetMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun listActiveContract(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.listActiveContract(pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/findByCustomer")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun findByCustomer(
        @RequestParam customer: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list belonging to Customer")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.getContractByCustomer(customer, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{contractId}/docs")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getContractDocs(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("fetching contract documents for ContractId: $contractId")
        return try {
            val contractDocList = contractService.listContractDocs(contractId)
            ResponseEntity(contractDocList.map { it.toContractDocDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{contractId}/docs/{documentId}/download")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun downloadContractDoc(
        @PathVariable contractId: String,
        @PathVariable documentId: String) : ResponseEntity<Any?> {
        logger.info("fetching contract documents for ContractId: $contractId docId: $documentId")
        return try {
            val contractDoc = contractService.getContractDocById(documentId)
            contractDoc.run {
                val fileStorageLocation = Paths.get(contractDoc.docLocation).toAbsolutePath().normalize()
                val targetLocation = fileStorageLocation.resolve(contractDoc.docFile)
                val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

                ResponseEntity.ok()
                    .contentLength(targetLocation.toFile().length())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource)
            }
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PutMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateContract(
        principal: Principal?,
        @PathVariable contractId: String,
        @RequestBody contractDto: ContractDto
    ): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractId")
        return try {
            val contract = contractService.updateContract(contractId, contractDto.toModel(principal.getName()))
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/{contractId}/accept")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun accept(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("Accept Contract by id $contractId")
        return try {
            //TODO:: Impl Accept Contract

            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/reject")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun reject(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("Reject Contract by id $contractId")
        return try {
            //TODO :: Impl reject contract

            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{contractId}/services")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun listActiveContractService(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting active contract service list")
        return try {
            val contractServiceList = contractService.listContractService(contractId)
            ResponseEntity(contractServiceList.map { it.toContractServiceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getContractServiceById(@PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("getting Service by id $serviceId")
        return try {
            val contractService = contractService.getContractServiceById(serviceId)
            ResponseEntity(contractService.toContractServiceDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{contractId}/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateContract(
        principal: Principal?,
        @PathVariable serviceId: String,
        @RequestBody contractserviceDto: ContractServiceDto
    ): ResponseEntity<Any?> {
        logger.info("Updating contract by id $serviceId")
        return try {
            val contractService =
                contractService.updateContractService(serviceId, contractserviceDto.toModel(principal.getName()))
            ResponseEntity(contractService.toContractServiceDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/{contractId}/services/{serviceId}/accept")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun accept(@PathVariable contractId: String, @PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("Accept Service: $serviceId")
        return try {



            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{contractId}/services/{serviceId}/reject")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun reject(@PathVariable contractId: String, @PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("Reject Service by id $serviceId")
        return try {



            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @DeleteMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractById(principal: Principal?, @PathVariable contractId: String): ResponseEntity<Any> {
        logger.info("Deleting contract by id $contractId")
        return try {
            contractService.deleteContract(contractId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{contractId}/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractServiceById(principal: Principal?, @PathVariable serviceId: String): ResponseEntity<Any> {
        logger.info("Deleting service by id $serviceId")
        return try {
            contractService.deleteContractService(serviceId)
            ResponseEntity("Contract Service deleted by id $serviceId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{contractId}/docs/{documentId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractDocs(
        principal: Principal?,
        @PathVariable contractId: String,
        @PathVariable documentId: String
    ): ResponseEntity<Any> {
        logger.info("Deleting contractDoc by id $documentId")
        return try {
            contractService.deleteContractDoc(documentId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
