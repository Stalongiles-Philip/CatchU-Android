package com.catchu.app.feature.auth

/**
 * A country the mobile number screen offers. [nationalLength] is how many digits follow the dial code,
 * and [firstDigits] the digits a mobile number may start with (empty: any). The lengths are facts of
 * each country's numbering plan, not values to tune, so they are written out.
 */
@Suppress("MagicNumber")
enum class CountryCode(val dialCode: String, val nationalLength: IntRange, val firstDigits: String = "") {
    India("+91", 10..10, firstDigits = "6789"),
    UnitedArabEmirates("+971", 9..9, firstDigits = "5"),
    UnitedStates("+1", 10..10),
    UnitedKingdom("+44", 10..10, firstDigits = "7"),
    Singapore("+65", 8..8, firstDigits = "89"),
    Australia("+61", 9..9, firstDigits = "4");

    /** True if [national] (digits only, without the dial code) can be a mobile number here. */
    fun isValid(national: String): Boolean = national.length in nationalLength &&
        national.all(Char::isDigit) &&
        (firstDigits.isEmpty() || national.first() in firstDigits)

    /** The number as the server wants it, for example +919876543210. */
    fun toE164(national: String): String = dialCode + national

    companion object {
        val Default = India

        /** The longest national number any country here allows: the field stops there. */
        val MAX_NATIONAL_LENGTH = entries.maxOf { it.nationalLength.last }
    }
}

/**
 * Formats an E.164 number for reading, for example +91 98765 43210. Numbers from countries not in
 * [CountryCode] keep their digits together after the plus sign.
 */
fun formatPhoneNumber(e164: String): String {
    val country = CountryCode.entries
        .sortedByDescending { it.dialCode.length }
        .firstOrNull { e164.startsWith(it.dialCode) && e164.length - it.dialCode.length in it.nationalLength }
        ?: return e164
    val national = e164.removePrefix(country.dialCode)
    val grouped = if (country == CountryCode.India) "${national.take(5)} ${national.drop(5)}" else national
    return "${country.dialCode} $grouped"
}
