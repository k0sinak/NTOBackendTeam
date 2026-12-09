package ru.nto.team

import org.springframework.stereotype.Service
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Service
class RequestService(
    private val staffService: StaffService,
    private val requests: PassRequestRepository,
    private val clock: Clock,
) {
    @Transactional(readOnly = true)
    fun list(code: String, status: String?): List<RequestListDto> {
        val staff = staffService.authenticate(code)
        val found = if (status == null) {
            requests.findAllByHostOrderByValidFromAscIdAsc(staff)
        } else {
            val filter = RequestValidation.parseStatusFilter(status)
            requests.findAllByHostAndStatusOrderByValidFromAscIdAsc(staff, filter)
        }
        return found.map { it.toListDto() }
    }

    @Transactional(readOnly = true)
    fun details(code: String, id: Long): RequestDetailsDto {
        val staff = staffService.authenticate(code)
        return ownRequest(staff, id).toDetails()
    }

    @Transactional
    fun create(code: String, body: CreateRequestBody): RequestDetailsDto {
        val staff = staffService.authenticate(code)
        val nowExact = nowInMoscow()
        val fields = RequestValidation.validateCreate(body, nowExact)

        val duplicate = requests.findAllByHostAndPhoneAndStatusIn(staff, fields.phone, ACTIVE_FOR_DUPLICATES)
            .any { overlaps(fields.validFrom, fields.validTo, it.validFrom, it.validTo) }
        if (duplicate) throw ApiException(HttpStatus.CONFLICT, "Duplicate request")

        val timestamp = nowExact.truncatedTo(ChronoUnit.SECONDS)
        val saved = requests.save(
            PassRequest(
                host = staff,
                fullName = fields.fullName,
                phone = fields.phone,
                organization = fields.organization,
                purpose = fields.purpose,
                validFrom = fields.validFrom,
                validTo = fields.validTo,
                status = RequestStatus.PENDING,
                comment = null,
                createdAt = timestamp,
                updatedAt = timestamp,
            ),
        )
        return saved.toDetails()
    }

    @Transactional
    fun cancel(code: String, id: Long): RequestDetailsDto {
        val staff = staffService.authenticate(code)
        val request = ownRequest(staff, id)
        if (request.status != RequestStatus.PENDING) {
            throw ApiException(HttpStatus.CONFLICT, "Invalid status transition")
        }
        request.status = RequestStatus.CANCELLED
        request.updatedAt = nowInMoscow().truncatedTo(ChronoUnit.SECONDS)
        return request.toDetails()
    }

    @Transactional
    fun decide(id: Long, body: DecisionBody): RequestDetailsDto {
        val request = requests.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "Request not found") }
        val decision = RequestValidation.validateDecision(body)
        if (request.status != RequestStatus.PENDING) {
            throw ApiException(HttpStatus.CONFLICT, "Invalid status transition")
        }
        request.status = decision.status
        request.comment = decision.comment
        request.updatedAt = nowInMoscow().truncatedTo(ChronoUnit.SECONDS)
        return request.toDetails()
    }

    private fun ownRequest(staff: Staff, id: Long): PassRequest =
        requests.findByIdAndHost(id, staff) ?: throw ApiException(HttpStatus.NOT_FOUND, "Request not found")

    private fun nowInMoscow(): LocalDateTime = LocalDateTime.ofInstant(clock.instant(), MOSCOW)

    private fun overlaps(
        newFrom: LocalDateTime,
        newTo: LocalDateTime,
        existingFrom: LocalDateTime,
        existingTo: LocalDateTime,
    ): Boolean = newFrom.isBefore(existingTo) && existingFrom.isBefore(newTo)

    companion object {
        private val MOSCOW = ZoneId.of("Europe/Moscow")
        private val ACTIVE_FOR_DUPLICATES = listOf(RequestStatus.PENDING, RequestStatus.APPROVED)
    }
}
