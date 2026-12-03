package com.nabilali.applockr

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class AppLockAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) return

        // Leaving a protected app clears its pending lock, so opening it again always asks for authentication.
        if (lockedPackage != null && packageName != lockedPackage) lockedPackage = null

        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        val protected = prefs.getStringSet(MainActivity.KEY_PROTECTED, emptySet()) ?: emptySet()

        if (unlockedPackage != null) {
            if (packageName == unlockedPackage) return
            unlockedPackage = null
        }

        if (packageName !in protected) return
        if (lockedPackage == packageName) return

        lockedPackage = packageName
        val intent = Intent(this, LockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(LockActivity.EXTRA_PACKAGE, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            lockedPackage = null
        }
    }

    override fun onInterrupt() { lockedPackage = null; unlockedPackage = null }

    companion object {
        @Volatile var unlockedPackage: String? = null
        @Volatile var lockedPackage: String? = null
    }
}
