package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.BasisTokenDto
import com.r3.manawan.api.client.dto.BasisTokenUploads
import com.r3.manawan.api.client.dto.toBasisTokenDto
import com.r3.manawan.api.dto.CalculationDto
import com.r3.manawan.api.dto.toBasisTokenUploads
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.FileType
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.service.BasisTokenQueryCriteria
import com.r3.manawan.api.service.BasisTokenService
import com.r3.manawan.api.service.FileService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/basisTokenUploads")
class BasisTokenUploadsController(
    private var basisTokenService: BasisTokenService,
    private val fileService: FileService
) {

    @GetMapping
    fun listBasisTokenUploads(@RequestParam fileType: FileType): ResponseEntity<List<BasisTokenUploads>> {
        val result = fileService.listFile(fileType).map { file ->
            val allBasisTokens = basisTokenService.findBasisTokens(BasisTokenQueryCriteria(fileId = file.id))
            allBasisTokens.calculate()
                .toBasisTokenUploads(id = file.id!!, createdDate = file.createdDate, updatedDate = file.updatedDate)
        }
        return ResponseEntity(result, HttpStatus.OK)
    }

    @GetMapping("/{id}")
    fun getBasisTokenUpload(@PathVariable id: String): ResponseEntity<BasisTokenUploads> {
        val file = fileService.getById(id)
        val allBasisTokens = basisTokenService.findBasisTokens(BasisTokenQueryCriteria(fileId = id))
        val result = allBasisTokens.calculate()
            .toBasisTokenUploads(id = file.id!!, createdDate = file.createdDate, updatedDate = file.updatedDate)
        return ResponseEntity(result, HttpStatus.OK)
    }

    @GetMapping("/{id}/basisTokens")
    fun getBasisTokenByBasisTokenUpload(@PathVariable id: String): ResponseEntity<List<BasisTokenDto>> =
        ResponseEntity(basisTokenService.findBasisTokens(BasisTokenQueryCriteria(fileId = id)).toBasisTokenDto(), HttpStatus.OK)

    private fun List<BasisToken>.calculate(): CalculationDto {
        val mapOfStatus = groupBy { it.status }
        val allCompleted = mapOfStatus[Status.Completed]?.size ?: 0
        val allAborted = mapOfStatus[Status.Aborted]?.size ?: 0
        val someInProgress = mapOfStatus[Status.InProgress]?.size ?: 0

        val status =
            if (allCompleted == size)
                Status.Completed
            else if (allAborted == size)
                Status.Aborted
            else if (someInProgress != 0)
                Status.InProgress
            else
                Status.NonStarted
        val percentage = if (allCompleted != 0) ((allCompleted.toDouble() / size) * 100).toInt() else 0
        return CalculationDto(status = status, percentage = percentage, created = allCompleted, refused = allAborted)
    }
}