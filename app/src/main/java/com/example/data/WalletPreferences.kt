package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CurrencyType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.indusDataStore: DataStore<Preferences> by preferencesDataStore(name = "indus_vault_prefs")

data class VaultPreferences(
    val biometricLockEnabled: Boolean = false,
    val confirmSendsWithBiometric: Boolean = true,
    val hideBalances: Boolean = false,
    val preferredCurrency: CurrencyType = CurrencyType.INR,
)

class WalletPreferencesRepository(private val context: Context) {

    private fun bioLockKey(uid: String) = booleanPreferencesKey("bio_lock_$uid")
    private fun bioSendKey(uid: String) = booleanPreferencesKey("bio_send_$uid")
    private fun hideBalKey(uid: String) = booleanPreferencesKey("hide_bal_$uid")
    private fun prefCurrKey(uid: String) = stringPreferencesKey("pref_curr_$uid")

    fun observe(uid: String): Flow<VaultPreferences> = context.indusDataStore.data.map { prefs ->
        VaultPreferences(
            biometricLockEnabled = prefs[bioLockKey(uid)] ?: false,
            confirmSendsWithBiometric = prefs[bioSendKey(uid)] ?: true,
            hideBalances = prefs[hideBalKey(uid)] ?: false,
            preferredCurrency = CurrencyType.fromCode(prefs[prefCurrKey(uid)] ?: CurrencyType.INR.code),
        )
    }

    suspend fun setBiometricLockEnabled(uid: String, enabled: Boolean) {
        context.indusDataStore.edit { it[bioLockKey(uid)] = enabled }
    }

    suspend fun setConfirmSendsWithBiometric(uid: String, enabled: Boolean) {
        context.indusDataStore.edit { it[bioSendKey(uid)] = enabled }
    }

    suspend fun setHideBalances(uid: String, hidden: Boolean) {
        context.indusDataStore.edit { it[hideBalKey(uid)] = hidden }
    }

    suspend fun setPreferredCurrency(uid: String, currency: CurrencyType) {
        context.indusDataStore.edit { it[prefCurrKey(uid)] = currency.code }
    }
}
