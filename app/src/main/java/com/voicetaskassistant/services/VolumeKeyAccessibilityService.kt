package com.voicetaskassistant.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.voicetaskassistant.VoiceCommandActivity

class VolumeKeyAccessibilityService : AccessibilityService() {
    private var volUp = false
    private var volDown = false
    private var lastTrigger = 0L
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> volUp = event.action == KeyEvent.ACTION_DOWN
            KeyEvent.KEYCODE_VOLUME_DOWN -> volDown = event.action == KeyEvent.ACTION_DOWN
        }
        if (volUp && volDown) {
            val now = System.currentTimeMillis()
            if (now - lastTrigger > 2000) {
                lastTrigger = now
                startActivity(Intent(this, VoiceCommandActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                })
                return true
            }
        }
        return super.onKeyEvent(event)
    }
}
