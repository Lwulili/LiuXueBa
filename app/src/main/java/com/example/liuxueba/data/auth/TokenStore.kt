package com.example.liuxueba.data.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

interface TokenStore {
    fun read(): String?
    fun write(token: String)
    fun clear()
}

class EncryptedTokenStore(context: Context) : TokenStore {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        PREFERENCES_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    override fun read(): String? = preferences.getString(TOKEN_KEY, null)

    override fun write(token: String) {
        check(preferences.edit().putString(TOKEN_KEY, token).commit())
    }

    override fun clear() {
        check(preferences.edit().remove(TOKEN_KEY).commit())
    }

    private companion object {
        const val PREFERENCES_NAME = "auth_session"
        const val TOKEN_KEY = "access_token"
    }
}
