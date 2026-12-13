package com.fadcam.triggers

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.fadcam.root.MagiskRootManager
import com.fadcam.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VolumeDoubleTapService : AccessibilityService() {
    private val TAG = "VolumeDoubleTapService"
    private var lastVolumeDownTime = 0L
    private var lastVolumeUpTime = 0L
    private val DOUBLE_TAP_WINDOW_MS = 500L
    private lateinit var settings: com.fadcam.camera.CameraSettingsRepository

    override fun onCreate() {
        super.onCreate()
        settings = com.fadcam.camera.CameraSettingsRepository(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        Log.d(TAG, "Service interrupted")
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return super.onKeyEvent(event)
        
        // LOG ALL KEY EVENTS for debugging
        Log.d(TAG, "KeyEvent: code=${event.keyCode}, action=${event.action}, name=${KeyEvent.keyCodeToString(event.keyCode)}")
        
        // VOLUME DOWN (double-tap)
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && event.action == KeyEvent.ACTION_DOWN) {
            val now = System.currentTimeMillis()
            if (now - lastVolumeDownTime <= DOUBLE_TAP_WINDOW_MS) {
                handleTrigger("volume_down")
                lastVolumeDownTime = 0
                return true
            }
            lastVolumeDownTime = now
        }
        
        // VOLUME UP (double-tap)
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP && event.action == KeyEvent.ACTION_DOWN) {
            val now = System.currentTimeMillis()
            if (now - lastVolumeUpTime <= DOUBLE_TAP_WINDOW_MS) {
                handleTrigger("volume_up")
                lastVolumeUpTime = 0
                return true
            }
            lastVolumeUpTime = now
        }
        
        // BOTH VOLUMES (simultaneous press)
        if ((event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) 
            && event.action == KeyEvent.ACTION_DOWN) {
            val now = System.currentTimeMillis()
            val otherTime = if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) lastVolumeUpTime else lastVolumeDownTime
            if (now - otherTime <= DOUBLE_TAP_WINDOW_MS) {
                handleTrigger("both_volumes")
                lastVolumeDownTime = 0
                lastVolumeUpTime = 0
                return true
            }
        }
        
        return super.onKeyEvent(event)
    }

    private fun handleTrigger(triggerType: String) {
        val (actionType, customString) = when (triggerType) {
            "volume_down" -> com.fadcam.camera.CameraSettingsRepository.ActionType.valueOf(
                android.content.SharedPreferences.Editor().putString("action_volume_down", "LOG").toString()
            ) to com.fadcam.camera.CameraSettingsRepository.getCustomString("custom_string_volume_down")
            "volume_up" -> com.fadcam.camera.CameraSettingsRepository.ActionType.valueOf(
                android.content.SharedPreferences.Editor().putString("action_volume_up", "LOG").toString()
            ) to com.fadcam.camera.CameraSettingsRepository.getCustomString("custom_string_volume_up")
            "both_volumes" -> com.fadcam.camera.CameraSettingsRepository.ActionType.valueOf(
                android.content.SharedPreferences.Editor().putString("action_both_volumes", "LOG").toString()
            ) to com.fadcam.camera.CameraSettingsRepository.getCustomString("custom_string_both_volumes")
            else -> com.fadcam.camera.CameraSettingsRepository.ActionType.NONE to ""
        }
        
        if (actionType == com.fadcam.camera.CameraSettingsRepository.ActionType.NONE) return
        
        val message = when (actionType) {
            com.fadcam.camera.CameraSettingsRepository.ActionType.LOG -> "Trigger executed"
            com.fadcam.camera.CameraSettingsRepository.ActionType.CUSTOM_STRING -> customString
            else -> "Trigger executed"
        }
        
        mainThreadHandler.post {
            Toast.makeText(this@VolumeDoubleTapService, "🔊 $message", Toast.LENGTH_SHORT).show()
            com.fadcam.utils.NotificationHelper.showTestNotification(this@VolumeDoubleTapService)
            Log.d(TAG, "Trigger executed: $message")
            
            // Execute the actual trigger action
            executeTriggerAction(triggerType)
        }
    }
    
    private fun executeTriggerAction(triggerType: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val rootManager = MagiskRootManager.getInstance(this@VolumeDoubleTapService)
            when (triggerType) {
                "volume_down" -> {
                    rootManager.executeCommand("am start -n com.fadcam/com.fadcam.RecordingStartActivity")
                }
                "volume_up" -> {
                    rootManager.executeCommand("am start -n com.fadcam/com.fadcam.RecordingStopActivity")
                }
                "both_volumes" -> {
                    rootManager.executeCommand("am start -n com.fadcam/com.fadcam.CameraSwitchActivity")
                }
            }
        }
    }

    private val mainThreadHandler = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "VolumeDoubleTapService connected")
        Toast.makeText(this, "Volume double-tap service active", Toast.LENGTH_SHORT).show()
    }
}