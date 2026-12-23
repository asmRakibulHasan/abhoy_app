package com.example.abhoy.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.abhoy.data.Contact
import com.example.abhoy.data.Profile
import com.example.abhoy.data.sampleProfile

class ProfileViewModel : ViewModel() {
    var profile by mutableStateOf(sampleProfile)
        private set

    fun update(change: Profile.() -> Profile) {
        profile = profile.change()
    }

    fun updateContact(index: Int, contact: Contact) = update {
        copy(contacts = contacts.mapIndexed { i, old -> if (i == index) contact else old })
    }
}
