package com.example.abhoy.ui.profile

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.data.Contact
import com.example.abhoy.data.Photo
import com.example.abhoy.data.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AbhoyApplication

    /** Null until loading finishes, so nobody edits a form that is about to be replaced. */
    var profile by mutableStateOf<Profile?>(null)
        private set
    var showPhoneErrors by mutableStateOf(false)
        private set
    var profilePhoto by mutableStateOf<Bitmap?>(null)
        private set
    var savedDocuments by mutableStateOf(emptySet<Photo>())
        private set
    var openDocument by mutableStateOf<Bitmap?>(null)
        private set

    /** A message to show once, then clear with [messageShown]. */
    @get:StringRes
    var message by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch {
            attempt(R.string.load_failed) { profile = app.profileStore.load() }
            if (profile == null) profile = Profile()
            refreshDocuments()
            attempt(R.string.load_failed) { profilePhoto = app.photoStore.load(Photo.Profile) }
        }
    }

    fun update(change: Profile.() -> Profile) {
        profile = profile?.change()
    }

    fun updateContact(index: Int, contact: Contact) = update {
        copy(contacts = contacts.mapIndexed { i, old -> if (i == index) contact else old })
    }

    fun save() {
        val current = profile ?: return
        showPhoneErrors = current.contacts.any { it.hasPhoneError }
        if (showPhoneErrors) {
            message = R.string.fix_phone_numbers
            return
        }
        viewModelScope.launch {
            attempt(R.string.save_failed) {
                app.profileStore.save(current)
                message = R.string.profile_saved
            }
        }
    }

    fun savePhoto(photo: Photo, source: Uri) {
        viewModelScope.launch {
            attempt(R.string.photo_failed) {
                app.photoStore.save(photo, source)
                if (photo == Photo.Profile) profilePhoto = app.photoStore.load(photo)
                refreshDocuments()
            }
        }
    }

    fun removePhoto(photo: Photo) {
        viewModelScope.launch {
            attempt(R.string.save_failed) { app.photoStore.delete(photo) }
            refreshDocuments()
        }
    }

    fun viewDocument(photo: Photo) {
        viewModelScope.launch {
            attempt(R.string.photo_failed) { openDocument = app.photoStore.load(photo) }
        }
    }

    fun closeDocument() {
        openDocument = null
    }

    fun setDarkMode(on: Boolean) {
        viewModelScope.launch {
            attempt(R.string.save_failed) { app.settingsStore.setDarkMode(on) }
            app.settingsStore.applyDarkMode()
        }
    }

    fun messageShown() {
        message = null
    }

    private fun refreshDocuments() {
        savedDocuments = listOf(Photo.Nid, Photo.License).filter(app.photoStore::exists).toSet()
    }

    /** Storage, decryption and decoding fail in many ways. All of them end in a message, not a crash. */
    private suspend fun attempt(@StringRes failure: Int, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileViewModel", "Storage failed", e)
            message = failure
        }
    }
}
