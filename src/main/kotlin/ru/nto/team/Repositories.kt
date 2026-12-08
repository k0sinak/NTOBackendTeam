package ru.nto.team

import org.springframework.data.jpa.repository.JpaRepository

interface StaffRepository : JpaRepository<Staff, Long> {
    fun findByCode(code: String): Staff?
}

interface PassRequestRepository : JpaRepository<PassRequest, Long> {
    fun findAllByHostOrderByValidFromAscIdAsc(host: Staff): List<PassRequest>

    fun findAllByHostAndStatusOrderByValidFromAscIdAsc(host: Staff, status: RequestStatus): List<PassRequest>

    fun findByIdAndHost(id: Long, host: Staff): PassRequest?

    fun findAllByHostAndPhoneAndStatusIn(
        host: Staff,
        phone: String,
        statuses: Collection<RequestStatus>,
    ): List<PassRequest>
}