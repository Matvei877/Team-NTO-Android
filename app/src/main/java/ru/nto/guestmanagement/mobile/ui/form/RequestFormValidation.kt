package ru.nto.guestmanagement.mobile.ui.form

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.toApi

internal data class RequestFormInput(
    val fullName: String = "",
    val phone: String = "",
    val organization: String = "",
    val purpose: String = "",
    val date: String = "",
    val timeFrom: String = "",
    val timeTo: String = "",
)

internal data class FormValidation(
    val errors: Map<String, String>,
    val body: CreateRequestBody?,
)

internal fun validateRequestForm(input: RequestFormInput, now: LocalDateTime): FormValidation {
    val errors = mutableMapOf<String, String>()
    val fullName = input.fullName.trim()
    val phone = input.phone.trim()
    val organization = input.organization.trim()
    val purpose = input.purpose.trim()

    if (fullName.length !in 5..150) {
        errors["fullName"] = "ФИО должно содержать от 5 до 150 символов"
    }
    if (!Regex("\\+7[0-9]{10}").matches(phone)) {
        errors["phone"] = "Укажите телефон в формате +7XXXXXXXXXX"
    }
    if (organization.length > 150) {
        errors["organization"] = "Организация — не более 150 символов"
    }
    if (purpose.length !in 5..200) {
        errors["purpose"] = "Цель должна содержать от 5 до 200 символов"
    }

    val date = parseFormDate(input.date.trim())
    val timeFrom = parseFormTime(input.timeFrom.trim())
    val timeTo = parseFormTime(input.timeTo.trim())

    if (date == null) {
        errors["date"] = "Введите существующую дату в формате ДД.ММ.ГГГГ"
    }
    if (timeFrom == null) {
        errors["validFrom"] = "Введите время начала в формате ЧЧ:ММ"
    }
    if (timeTo == null) {
        errors["validTo"] = "Введите время окончания в формате ЧЧ:ММ"
    }

    val from = if (date != null && timeFrom != null) date.atTime(timeFrom) else null
    val to = if (date != null && timeTo != null) date.atTime(timeTo) else null

    if (from != null && from.isBefore(now)) {
        errors["validFrom"] = "Начало не может быть раньше текущего времени"
    }
    if (from != null && to != null && !to.isAfter(from)) {
        errors["validTo"] = "Окончание должно быть позже начала"
    }

    if (errors.isNotEmpty() || from == null || to == null) {
        return FormValidation(errors, null)
    }

    val body = CreateRequestBody(
        fullName = fullName,
        phone = phone,
        organization = organization.ifEmpty { null },
        purpose = purpose,
        validFrom = from.toApi(),
        validTo = to.toApi(),
    )
    return FormValidation(errors, body)
}

private fun parseFormDate(value: String): LocalDate? {
    if (!Regex("[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}").matches(value)) {
        return null
    }
    val formatter = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)
    return try {
        LocalDate.parse(value, formatter)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun parseFormTime(value: String): LocalTime? {
    if (!Regex("[0-9]{2}:[0-9]{2}").matches(value)) {
        return null
    }
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)
    return try {
        LocalTime.parse(value, formatter)
    } catch (_: DateTimeParseException) {
        null
    }
}
