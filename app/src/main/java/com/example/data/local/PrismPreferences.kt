package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.prismDataStore by preferencesDataStore(name = "prism_keys_prefs")

@Serializable
data class SavedWordGoodie(
    val id: String,
    val label: String,
    val textToInsert: String,
    val pinnedToFront: Boolean = true
)

object DefaultFrontGoodies {
    val defaultPinnedModes: List<String> = listOf("TYPE", "EMOJI", "DRAW", "PRISM", "MATH", "TALK")

    val defaultSavedWordGoodies: List<SavedWordGoodie> = listOf(
        SavedWordGoodie("wg-verify", "Verify ◈", "Verify step-by-step and cite sources: ", pinnedToFront = true),
        SavedWordGoodie("wg-glyph", "✧Prism✦", "✧ Prism Keys ✦ ", pinnedToFront = true),
        SavedWordGoodie("wg-signoff", "Best ☽", "Best regards, ", pinnedToFront = false)
    )
}

data class PrismSettings(
    val accentPresetId: String = "celestial",
    val darkTheme: Boolean = true,
    val keyHeightScale: Float = 1.0f,
    val keyboardHeightDp: Float = 260f,
    val hapticEnabled: Boolean = true,
    val hapticStrength: Float = 0.7f,
    val incognitoMode: Boolean = false,
    val learningEnabled: Boolean = true,
    val autoPunctuation: Boolean = true,
    val autoCapitalization: Boolean = true,
    val oneHandedMode: String = "none", // none, left, right
    val floatingMode: Boolean = false,
    val showNumberRow: Boolean = true,
    val proactiveWatcherEnabled: Boolean = true,
    val autoSharpen: Boolean = true,
    val networkResearchEnabled: Boolean = false,
    val voiceExternalUploadAllowed: Boolean = false,
    val enrolledSpeakerName: String = "",
    val enrolledSpeakerPitchHz: Float = 0f,
    val neuralWeightsJson: String = "",
    val autolingRulesJson: String = "",
    val pinnedFrontModesJson: String = "",
    val savedGoodiesJson: String = ""
)

class PrismPreferences(private val context: Context) {
    private object Keys {
        val ACCENT = stringPreferencesKey("accent_preset")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val KEY_HEIGHT_SCALE = floatPreferencesKey("key_height_scale")
        val KB_HEIGHT_DP = floatPreferencesKey("kb_height_dp")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_STRENGTH = floatPreferencesKey("haptic_strength")
        val INCOGNITO = booleanPreferencesKey("incognito_mode")
        val LEARNING = booleanPreferencesKey("learning_enabled")
        val AUTO_PUNCT = booleanPreferencesKey("auto_punctuation")
        val AUTO_CAP = booleanPreferencesKey("auto_cap")
        val ONE_HANDED = stringPreferencesKey("one_handed_mode")
        val FLOATING = booleanPreferencesKey("floating_mode")
        val NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SHARPEN = booleanPreferencesKey("auto_sharpen")
        val WATCHER = booleanPreferencesKey("proactive_watcher")
        val NETWORK_RESEARCH = booleanPreferencesKey("network_research")
        val VOICE_EXTERNAL = booleanPreferencesKey("voice_external")
        val SPEAKER_NAME = stringPreferencesKey("speaker_name")
        val SPEAKER_PITCH = floatPreferencesKey("speaker_pitch")
        val NEURAL_WEIGHTS = stringPreferencesKey("neural_weights_json")
        val AUTOLING_RULES = stringPreferencesKey("autoling_rules_json")
        val PINNED_FRONT_MODES = stringPreferencesKey("pinned_front_modes_json")
        val SAVED_GOODIES = stringPreferencesKey("saved_goodies_json")
    }

    val settingsFlow: Flow<PrismSettings> = context.prismDataStore.data.map { prefs ->
        PrismSettings(
            accentPresetId = prefs[Keys.ACCENT] ?: "celestial",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            keyHeightScale = prefs[Keys.KEY_HEIGHT_SCALE] ?: 1.0f,
            keyboardHeightDp = prefs[Keys.KB_HEIGHT_DP] ?: 260f,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            hapticStrength = prefs[Keys.HAPTIC_STRENGTH] ?: 0.7f,
            incognitoMode = prefs[Keys.INCOGNITO] ?: false,
            learningEnabled = prefs[Keys.LEARNING] ?: true,
            autoPunctuation = prefs[Keys.AUTO_PUNCT] ?: true,
            autoCapitalization = prefs[Keys.AUTO_CAP] ?: true,
            oneHandedMode = prefs[Keys.ONE_HANDED] ?: "none",
            floatingMode = prefs[Keys.FLOATING] ?: false,
            showNumberRow = prefs[Keys.NUMBER_ROW] ?: true,
            proactiveWatcherEnabled = prefs[Keys.WATCHER] ?: true,
            autoSharpen = prefs[Keys.SHARPEN] ?: true,
            networkResearchEnabled = prefs[Keys.NETWORK_RESEARCH] ?: false,
            voiceExternalUploadAllowed = prefs[Keys.VOICE_EXTERNAL] ?: false,
            enrolledSpeakerName = prefs[Keys.SPEAKER_NAME] ?: "",
            enrolledSpeakerPitchHz = prefs[Keys.SPEAKER_PITCH] ?: 0f,
            neuralWeightsJson = prefs[Keys.NEURAL_WEIGHTS] ?: "",
            autolingRulesJson = prefs[Keys.AUTOLING_RULES] ?: "",
            pinnedFrontModesJson = prefs[Keys.PINNED_FRONT_MODES] ?: "",
            savedGoodiesJson = prefs[Keys.SAVED_GOODIES] ?: ""
        )
    }

    suspend fun update(transform: (PrismSettings) -> PrismSettings) {
        context.prismDataStore.edit { prefs ->
            val current = PrismSettings(
                accentPresetId = prefs[Keys.ACCENT] ?: "celestial",
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                keyHeightScale = prefs[Keys.KEY_HEIGHT_SCALE] ?: 1.0f,
                keyboardHeightDp = prefs[Keys.KB_HEIGHT_DP] ?: 260f,
                hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                hapticStrength = prefs[Keys.HAPTIC_STRENGTH] ?: 0.7f,
                incognitoMode = prefs[Keys.INCOGNITO] ?: false,
                learningEnabled = prefs[Keys.LEARNING] ?: true,
                autoPunctuation = prefs[Keys.AUTO_PUNCT] ?: true,
                autoCapitalization = prefs[Keys.AUTO_CAP] ?: true,
                oneHandedMode = prefs[Keys.ONE_HANDED] ?: "none",
                floatingMode = prefs[Keys.FLOATING] ?: false,
                showNumberRow = prefs[Keys.NUMBER_ROW] ?: true,
                proactiveWatcherEnabled = prefs[Keys.WATCHER] ?: true,
                autoSharpen = prefs[Keys.SHARPEN] ?: true,
                networkResearchEnabled = prefs[Keys.NETWORK_RESEARCH] ?: false,
                voiceExternalUploadAllowed = prefs[Keys.VOICE_EXTERNAL] ?: false,
                enrolledSpeakerName = prefs[Keys.SPEAKER_NAME] ?: "",
                enrolledSpeakerPitchHz = prefs[Keys.SPEAKER_PITCH] ?: 0f,
                neuralWeightsJson = prefs[Keys.NEURAL_WEIGHTS] ?: "",
                autolingRulesJson = prefs[Keys.AUTOLING_RULES] ?: "",
                pinnedFrontModesJson = prefs[Keys.PINNED_FRONT_MODES] ?: "",
                savedGoodiesJson = prefs[Keys.SAVED_GOODIES] ?: ""
            )
            val next = transform(current)
            prefs[Keys.ACCENT] = next.accentPresetId
            prefs[Keys.DARK_THEME] = next.darkTheme
            prefs[Keys.KEY_HEIGHT_SCALE] = next.keyHeightScale
            prefs[Keys.KB_HEIGHT_DP] = next.keyboardHeightDp
            prefs[Keys.HAPTIC_ENABLED] = next.hapticEnabled
            prefs[Keys.HAPTIC_STRENGTH] = next.hapticStrength
            prefs[Keys.INCOGNITO] = next.incognitoMode
            prefs[Keys.LEARNING] = next.learningEnabled
            prefs[Keys.AUTO_PUNCT] = next.autoPunctuation
            prefs[Keys.AUTO_CAP] = next.autoCapitalization
            prefs[Keys.ONE_HANDED] = next.oneHandedMode
            prefs[Keys.FLOATING] = next.floatingMode
            prefs[Keys.NUMBER_ROW] = next.showNumberRow
            prefs[Keys.WATCHER] = next.proactiveWatcherEnabled
            prefs[Keys.SHARPEN] = next.autoSharpen
            prefs[Keys.NETWORK_RESEARCH] = next.networkResearchEnabled
            prefs[Keys.VOICE_EXTERNAL] = next.voiceExternalUploadAllowed
            prefs[Keys.SPEAKER_NAME] = next.enrolledSpeakerName
            prefs[Keys.SPEAKER_PITCH] = next.enrolledSpeakerPitchHz
            prefs[Keys.NEURAL_WEIGHTS] = next.neuralWeightsJson
            prefs[Keys.AUTOLING_RULES] = next.autolingRulesJson
            prefs[Keys.PINNED_FRONT_MODES] = next.pinnedFrontModesJson
            prefs[Keys.SAVED_GOODIES] = next.savedGoodiesJson
        }
    }
}
