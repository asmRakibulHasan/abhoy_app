package com.example.abhoy.data

import kotlinx.serialization.Serializable

@Serializable
data class Contact(val name: String = "", val phone: String = "") {
    /** An untouched contact is fine. Once a name or number is given, the number must work. */
    val hasPhoneError get() = (name.isNotBlank() || phone.isNotBlank()) && normalizePhone(phone) == null
}

@Serializable
data class Address(
    val division: String = "",
    val district: String = "",
    val upazila: String = "",
    val union: String = "",
    val village: String = "",
)

@Serializable
data class Profile(
    val fullName: String = "",
    val contacts: List<Contact> = List(3) { Contact() },
    val presentAddress: Address = Address(),
    val permanentAddress: Address = Address(),
    val bloodType: String = "",
    val medicalHistory: String = "",
    val allergies: String = "",
)

val bloodTypes = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

private val mobileNumber = Regex("""(?:\+?880|0)(1[3-9]\d{8})""")

/**
 * Returns a Bangladesh mobile number as +8801XXXXXXXXX, or null if it is not one.
 * Landlines are rejected because they cannot receive SMS. Bangla digits are accepted.
 */
fun normalizePhone(input: String): String? {
    val digits = input
        .filterNot { it.isWhitespace() || it in "-()" }
        .map { if (it in '০'..'৯') '0' + (it - '০') else it }
        .joinToString("")
    return mobileNumber.matchEntire(digits)?.let { "+880" + it.groupValues[1] }
}
