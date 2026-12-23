package com.example.abhoy

import android.app.Application
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.example.abhoy.data.HistoryDatabase
import com.example.abhoy.data.PhotoStore
import com.example.abhoy.data.ProfileStore
import com.example.abhoy.data.SettingsStore
import com.example.abhoy.data.StationStore
import com.example.abhoy.data.Vault
import com.example.abhoy.data.keystoreKey
import com.example.abhoy.emergency.AlertController
import com.example.abhoy.emergency.Locator
import com.example.abhoy.emergency.SmsSender
import com.example.abhoy.emergency.TrackingController
import com.example.abhoy.fakecall.FakeCallController
import java.io.File

/** Holds the app's stores. Everything stays on this phone. */
class AbhoyApplication : Application() {
    private val vault by lazy { Vault(File(filesDir, "vault"), ::keystoreKey) }

    val profileStore by lazy { ProfileStore(vault) }
    val photoStore by lazy { PhotoStore(this, vault) }
    val settingsStore by lazy { SettingsStore(this) }
    val historyDao by lazy {
        Room.databaseBuilder(this, HistoryDatabase::class.java, "history.db").build().historyDao()
    }

    val stationStore by lazy { StationStore(this) }
    val locator by lazy { Locator(this) }
    val smsSender by lazy { SmsSender(this) }
    val alerts by lazy { AlertController(this) }

    val tracking by lazy { TrackingController(this) }
    val fakeCall by lazy { FakeCallController(this) }

    /** Text in the language chosen in the app. Below Android 13 only activities get that by themselves. */
    fun text(@StringRes id: Int, vararg arguments: Any): String =
        ContextCompat.getContextForLanguage(this).getString(id, *arguments)

    override fun onCreate() {
        super.onCreate()
        settingsStore.applyDarkMode()
    }
}
