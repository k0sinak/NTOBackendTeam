package ru.nto.team

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

@Service
class StaffService(private val staffs: StaffRepository) {

    fun authenticate(code: String): Staff {
        if (!RequestValidation.isValidCode(code)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Invalid code format")
        }
        return staffs.findByCode(code)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized")
    }

    fun profile(code: String): ProfileDto = ProfileDto(name = authenticate(code).fullName)
}