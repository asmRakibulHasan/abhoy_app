package com.example.abhoy.ui.home

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.data.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AbhoyApplication
    val alerts = app.alerts

    /** The saved profile. Null until it has been read. */
    var profile by mutableStateOf<Profile?>(null)
        private set

    fun refresh() {
        viewModelScope.launch {
            profile = try {
                app.profileStore.load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Home then asks for contacts, and Profile shows that the data is damaged.
                Log.w("HomeViewModel", "Could not read the profile", e)
                null
            } ?: Profile()
        }
    }
}
