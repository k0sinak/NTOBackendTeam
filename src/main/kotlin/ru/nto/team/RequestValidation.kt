package ru.nto.team

import org.springframework.http.HttpStatus
import java.time.LocalDateTime
import java.time.chrono.IsoEra
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoField

data class CreateFields(
    val fullName: String,
    val phone: String,
    val organization: String?,
    val purpose: String,
    val validFrom: LocalDateTime,
    val validTo: LocalDateTime,
)

data class DecisionFields(val status: RequestStatus, val comment: String?)

object RequestValidation {
    private const val REQUIRED = "обязательное поле"

    private val CODE = Regex("[A-Za-z0-9]{4}")
    private val PHONE = Regex("\\+7[0-9]{10}")
    private val DATE_TIME: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendValue(ChronoField.YEAR_OF_ERA, 4)
        .appendPattern("-MM-dd'T'HH:mm:ss")
        .parseDefaulting(ChronoField.ERA, IsoEra.CE.value.toLong())
        .toFormatter()
        .withResolverStyle(ResolverStyle.STRICT)

    fun isValidCode(code: String): Boolean = CODE.matches(code)

    fun parseStatusFilter(raw: String): RequestStatus =
        RequestStatus.entries.firstOrNull { it.name == raw }
            ?: throw ApiException(HttpStatus.BAD_REQUEST, "Invalid status")

    fun validateCreate(body: CreateRequestBody, now: LocalDateTime): CreateFields {
        val errors = LinkedHashMap<String, String>()

        val fullName = body.fullName?.trim().orEmpty()
        checkLength(errors, "fullName", fullName, 5, 150)

        val phone = body.phone?.trim().orEmpty()
        when {
            phone.isEmpty() -> errors["phone"] = REQUIRED
            !PHONE.matches(phone) -> errors["phone"] = "формат +7 и ровно десять цифр без пробелов"
        }

        val organization = body.organization?.trim()?.takeIf { it.isNotEmpty() }
        if (organization != null && organization.cpLength() > 150) {
            errors["organization"] = "не более 150 символов"
        }

        val purpose = body.purpose?.trim().orEmpty()
        checkLength(errors, "purpose", purpose, 5, 200)

        val validFrom = parseDateTime(errors, "validFrom", body.validFrom)
        if (validFrom != null && validFrom.isBefore(now)) {
            errors["validFrom"] = "не может быть раньше текущего времени"
        }

        val validTo = parseDateTime(errors, "validTo", body.validTo)
        if (validFrom != null && validTo != null) {
            when {
                validTo.toLocalDate() != validFrom.toLocalDate() ->
                    errors["validTo"] = "должно приходиться на тот же день, что и validFrom"
                !validTo.isAfter(validFrom) ->
                    errors["validTo"] = "должно быть позже validFrom"
            }
        }

        if (errors.isNotEmpty()) throw ValidationException(errors)
        return CreateFields(
            fullName = fullName,
            phone = phone,
            organization = organization,
            purpose = purpose,
            validFrom = requireNotNull(validFrom),
            validTo = requireNotNull(validTo),
        )
    }

    fun validateDecision(body: DecisionBody): DecisionFields {
        val errors = LinkedHashMap<String, String>()

        val status = when (body.status?.trim()) {
            "APPROVED" -> RequestStatus.APPROVED
            "REJECTED" -> RequestStatus.REJECTED
            else -> {
                errors["status"] = "допустимы только APPROVED и REJECTED"
                null
            }
        }

        var comment: String? = null
        if (status == RequestStatus.REJECTED) {
            val text = body.comment?.trim().orEmpty()
            when {
                text.isEmpty() -> errors["comment"] = REQUIRED
                text.cpLength() > 500 -> errors["comment"] = "от 1 до 500 символов"
                else -> comment = text
            }
        }

        if (errors.isNotEmpty()) throw ValidationException(errors)
        return DecisionFields(status = requireNotNull(status), comment = comment)
    }

    private fun checkLength(
        errors: MutableMap<String, String>,
        field: String,
        value: String,
        min: Int,
        max: Int,
    ) {
        when {
            value.isEmpty() -> errors[field] = REQUIRED
            value.cpLength() !in min..max -> errors[field] = "от $min до $max символов"
        }
    }

    private fun parseDateTime(
        errors: MutableMap<String, String>,
        field: String,
        raw: String?,
    ): LocalDateTime? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) {
            errors[field] = REQUIRED
            return null
        }
        return try {
            LocalDateTime.parse(value, DATE_TIME)
        } catch (e: DateTimeParseException) {
            errors[field] = "неверный формат, ожидается yyyy-MM-dd'T'HH:mm:ss"
            null
        }
    }

    private fun String.cpLength(): Int = this.codePointCount(0, this.length)
}
