package com.fadcam.camera

import android.content.Context
import android.content.SharedPreferences

class CameraSettingsRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("camera_settings", Context.MODE_PRIVATE)

    companion object {
        // Action types
        private const val PREF_ACTION_VOLUME_DOWN = "action_volume_down"
        private const val PREF_ACTION_VOLUME_UP = "action_volume_up"
        private const val PREF_ACTION_BOTH_VOLUMES = "action_both_volumes"
        
        // Custom strings
        private const val PREF_CUSTOM_STRING_VOLUME_DOWN = "custom_string_volume_down"
        private const val PREF_CUSTOM_STRING_VOLUME_UP = "custom_string_volume_up"
        private const val PREF_CUSTOM_STRING_BOTH_VOLUMES = "custom_string_both_volumes"
        
        // Defaults
        private const val DEFAULT_ACTION = "NONE"
    }

    enum class ActionType {
        NONE, LOG, CUSTOM_STRING
    }

    private fun getStringOrDefault(key: String, default: String): String {
        return prefs.getString(key, default) ?: default
    }

    // Action selection
    var volumeDownAction: ActionType
        get() = ActionType.valueOf(prefs.getString("action_volume_down", "NONE") ?: "NONE")
        set(value) = prefs.edit().putString("action_volume_down", value.name).apply()

    var volumeUpAction: ActionType
        get() = ActionType.valueOf(prefs.getString("action_volume_up", "NONE") ?: "NONE")
        set(value) = prefs.edit().putString("action_volume_up", value.name).apply()

    var bothVolumesAction: ActionType
        get() = ActionType.valueOf(prefs.getString("action_both_volumes", "NONE") ?: "NONE")
        set(value) = prefs.edit().putString("action_both_volumes", value.name).apply()

    // Custom strings
    var volumeDownCustomString: String
        get() = prefs.getString("custom_string_volume_down", "Volume down triggered") ?: "Volume down triggered"
        set(value) = prefs.edit().putString("custom_string_volume_down", value).apply()

    var volumeUpCustomString: String
        get() = prefs.getString("custom_string_volume_up", "Volume up triggered") ?: "Volume up triggered"
        set(value) = prefs.edit().putString("custom_string_volume_up", value).apply()

    var bothVolumesCustomString: String
        get() = prefs.getString("custom_string_both_volumes", "Both volumes triggered") ?: "Both volumes triggered"
        set(value) = prefs.edit().putString("custom_string_both_volumes", value).apply()

    fun getCustomString(key: String): String {
        return when (key) {
            "custom_string_volume_down" -> volumeDownCustomString
            "custom_string_volume_up" -> volumeUpCustomString
            "custom_string_both_volumes" -> bothVolumesCustomString
            else -> ""
        }
    }

    fun resetAll() = prefs.edit().clear().apply()
}