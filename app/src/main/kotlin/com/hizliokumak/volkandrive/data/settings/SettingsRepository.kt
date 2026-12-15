package com.hizliokumak.volkandrive.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hizliokumak.volkandrive.core.speed.SpeedUnit
import com.hizliokumak.volkandrive.core.style.AppThemeId
import com.hizliokumak.volkandrive.core.style.MapSource
import com.hizliokumak.volkandrive.core.style.SpeedometerDesign
import com.hizliokumak.volkandrive.core.style.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ev/İş adresleri yalnızca cihazda saklanır. */
data class SavedPlaces(val home: String = "", val work: String = "")

/** Kullanıcının girdiği gösterge km'si ve girildiği an; tahmini km buradan hesaplanır. */
data class OdometerBase(val km: Double, val atMs: Long)

private val Context.settingsStore by preferencesDataStore(name = "settings")

/**
 * Gizlilik bildiriminin sürümü. Metin anlamlı biçimde değişirse artırılır ve kullanıcıya yeniden gösterilir.
 * 2: hız göstergesi (konum, uygulama açıkken). 3: yolculuk kaydı (ön plan servisi, ekran kapalıyken konum). 4: sesli asistan, müzik, navigasyon adresleri. 5: OBD2, yakıt/bakım, rapor, Android Auto özeti. 6: uygulama içi harita/rota (kullanıcı isteğiyle ağ: OSRM/Nominatim/Google).
 */
object PrivacyNotice {
    const val VERSION = 6
}

class SettingsRepository(private val context: Context) {

    /** Kullanıcının okuduğunu bildirdiği bildirim sürümü; 0 = hiç okumadı. */
    val privacyAckVersion: Flow<Int> =
        context.settingsStore.data.map { prefs: Preferences -> prefs[KEY_PRIVACY_ACK] ?: 0 }

    val userPrefs: Flow<UserPrefs> = context.settingsStore.data.map { p: Preferences ->
        UserPrefs(
            design = SpeedometerDesign.entries.firstOrNull { it.name == p[KEY_DESIGN] } ?: SpeedometerDesign.DIAL,
            theme = AppThemeId.entries.firstOrNull { it.name == p[KEY_THEME] } ?: AppThemeId.SUNSET,
            unit = SpeedUnit.entries.firstOrNull { it.name == p[KEY_UNIT] } ?: SpeedUnit.KMH,
            mapSource = MapSource.entries.firstOrNull { it.name == p[KEY_MAP] } ?: MapSource.OSM,
        )
    }

    val savedPlaces: Flow<SavedPlaces> = context.settingsStore.data.map { p: Preferences ->
        SavedPlaces(home = p[KEY_HOME] ?: "", work = p[KEY_WORK] ?: "")
    }

    val odometerBase: Flow<OdometerBase?> = context.settingsStore.data.map { p: Preferences ->
        val km = p[KEY_ODO_KM]?.toDoubleOrNull()
        val at = p[KEY_ODO_AT]
        if (km != null && at != null) OdometerBase(km, at) else null
    }

    suspend fun setOdometerBase(km: Double, atMs: Long) {
        context.settingsStore.edit {
            it[KEY_ODO_KM] = km.toString()
            it[KEY_ODO_AT] = atMs
        }
    }

    suspend fun setHome(address: String) {
        context.settingsStore.edit { it[KEY_HOME] = address.trim() }
    }

    suspend fun setWork(address: String) {
        context.settingsStore.edit { it[KEY_WORK] = address.trim() }
    }

    suspend fun acknowledgePrivacy(version: Int) {
        context.settingsStore.edit { it[KEY_PRIVACY_ACK] = version }
    }

    suspend fun setDesign(design: SpeedometerDesign) {
        context.settingsStore.edit { it[KEY_DESIGN] = design.name }
    }

    suspend fun setTheme(theme: AppThemeId) {
        context.settingsStore.edit { it[KEY_THEME] = theme.name }
    }

    suspend fun setUnit(unit: SpeedUnit) {
        context.settingsStore.edit { it[KEY_UNIT] = unit.name }
    }

    suspend fun setMapSource(source: MapSource) {
        context.settingsStore.edit { it[KEY_MAP] = source.name }
    }

    suspend fun clearAll() {
        context.settingsStore.edit { it.clear() }
    }

    private companion object {
        val KEY_PRIVACY_ACK = intPreferencesKey("privacy_ack_version")
        val KEY_DESIGN = stringPreferencesKey("speedometer_design")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_UNIT = stringPreferencesKey("speed_unit")
        val KEY_MAP = stringPreferencesKey("map_source")
        val KEY_ODO_KM = stringPreferencesKey("odometer_base_km")
        val KEY_ODO_AT = longPreferencesKey("odometer_base_at")
        val KEY_HOME = stringPreferencesKey("home_address")
        val KEY_WORK = stringPreferencesKey("work_address")
    }
}
