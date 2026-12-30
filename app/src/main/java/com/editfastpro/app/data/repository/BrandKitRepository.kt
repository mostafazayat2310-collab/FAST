package com.editfastpro.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.editfastpro.app.data.model.BrandKit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.brandDataStore by preferencesDataStore(name = "editfast_brand_kit")

class BrandKitRepository(private val context: Context) {

    private object Keys {
        val HANDLE = stringPreferencesKey("brand_handle")
        val PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val SECONDARY_COLOR = stringPreferencesKey("secondary_color")
        val LOGO_URI = stringPreferencesKey("logo_uri")
        val CUSTOM_FONT_URI = stringPreferencesKey("custom_font_uri")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val DEFAULT_DIALECT = stringPreferencesKey("default_dialect")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val STT_PROVIDER = stringPreferencesKey("stt_provider")
        val STT_API_KEY = stringPreferencesKey("stt_api_key")
    }

    val brandKitFlow: Flow<BrandKit> = context.brandDataStore.data.map { prefs ->
        BrandKit(
            brandHandle = prefs[Keys.HANDLE] ?: "@YourHandle",
            primaryColorHex = prefs[Keys.PRIMARY_COLOR] ?: "#00E5FF",
            secondaryColorHex = prefs[Keys.SECONDARY_COLOR] ?: "#7C4DFF",
            logoUri = prefs[Keys.LOGO_URI],
            customFontUri = prefs[Keys.CUSTOM_FONT_URI],
            customFontName = prefs[Keys.CUSTOM_FONT_NAME] ?: "Cairo Bold",
            defaultDialect = prefs[Keys.DEFAULT_DIALECT] ?: "ar-EG",
            aiProvider = prefs[Keys.AI_PROVIDER] ?: "gemini",
            aiApiKey = prefs[Keys.AI_API_KEY] ?: "",
            sttProvider = prefs[Keys.STT_PROVIDER] ?: "gemini",
            sttApiKey = prefs[Keys.STT_API_KEY] ?: ""
        )
    }

    suspend fun saveBrandKit(kit: BrandKit) {
        context.brandDataStore.edit { prefs ->
            prefs[Keys.HANDLE] = kit.brandHandle
            prefs[Keys.PRIMARY_COLOR] = kit.primaryColorHex
            prefs[Keys.SECONDARY_COLOR] = kit.secondaryColorHex
            kit.logoUri?.let { prefs[Keys.LOGO_URI] = it } ?: prefs.remove(Keys.LOGO_URI)
            kit.customFontUri?.let { prefs[Keys.CUSTOM_FONT_URI] = it } ?: prefs.remove(Keys.CUSTOM_FONT_URI)
            prefs[Keys.CUSTOM_FONT_NAME] = kit.customFontName
            prefs[Keys.DEFAULT_DIALECT] = kit.defaultDialect
            prefs[Keys.AI_PROVIDER] = kit.aiProvider
            prefs[Keys.AI_API_KEY] = kit.aiApiKey
            prefs[Keys.STT_PROVIDER] = kit.sttProvider
            prefs[Keys.STT_API_KEY] = kit.sttApiKey
        }
    }
}
