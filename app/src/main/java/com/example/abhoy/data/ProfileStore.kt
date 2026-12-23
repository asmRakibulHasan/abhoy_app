package com.example.abhoy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private const val PROFILE_FILE = "profile"

class ProfileStore(private val vault: Vault) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Returns null if no profile was saved. Throws if the saved one cannot be read. */
    suspend fun load(): Profile? = withContext(Dispatchers.IO) {
        vault.read(PROFILE_FILE)?.let { json.decodeFromString<Profile>(it.decodeToString()) }
    }

    suspend fun save(profile: Profile) = withContext(Dispatchers.IO) {
        vault.write(PROFILE_FILE, json.encodeToString(profile).encodeToByteArray())
    }
}
