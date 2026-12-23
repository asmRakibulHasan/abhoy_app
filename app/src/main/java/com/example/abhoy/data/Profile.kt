package com.example.abhoy.data

data class Contact(val name: String = "", val phone: String = "")

data class Address(
    val division: String = "",
    val district: String = "",
    val upazila: String = "",
    val union: String = "",
    val village: String = "",
)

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

/** Placeholder until the profile is stored on the device. Contacts stay empty: no invented numbers. */
val sampleProfile = Profile(
    fullName = "Fatima Khan",
    presentAddress = Address("Dhaka", "Dhaka", "Gulshan Thana", "Ward 19", "Gulshan 1"),
    permanentAddress = Address(upazila = "Gulshan Upazila", union = "Ward 18"),
    bloodType = "O+",
    medicalHistory = "Hypertension, Asthma",
    allergies = "Penicillin",
)
