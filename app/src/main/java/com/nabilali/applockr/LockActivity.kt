package com.nabilali.applockr

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.*
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor

class LockActivity : Activity() {
    private lateinit var targetPackage: String
    private lateinit var pinInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        targetPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: run { finish(); return }
        showLockUi()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: targetPackage
        showLockUi()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Back must not dismiss or background the authentication screen.
        Toast.makeText(this, "أكمل التحقق لفتح التطبيق", Toast.LENGTH_SHORT).show()
    }

    private fun showLockUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
            setBackgroundColor(0xFF0F172A.toInt())
        }
        root.addView(TextView(this).apply {
            text = "التطبيق محمي"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "ارسم النمط أو أدخل رمز PIN للمتابعة"
            textSize = 16f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        })

        val patternView = PatternLockView(this).apply { minimumHeight = 210 }
        patternView.onPatternComplete = { sequence ->
            val saved = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
                .getString(MainActivity.KEY_PATTERN, null)
            if (saved != null && sequence.joinToString(",") == saved) unlockTarget()
            else {
                patternView.clearPattern()
                Toast.makeText(this, "النمط غير صحيح", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(patternView, LinearLayout.LayoutParams(-1, 220))

        pinInput = EditText(this).apply {
            hint = "رمز PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
        }
        root.addView(pinInput, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "فتح باستخدام PIN"
            setOnClickListener { verifyPin() }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "فتح بالبصمة"
            setOnClickListener { authenticateBiometric() }
        }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun verifyPin() {
        val saved = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getString(MainActivity.KEY_PIN, null)
        if (saved == null) {
            Toast.makeText(this, "عيّن رمز PIN أو نمطاً أولاً من التطبيق", Toast.LENGTH_LONG).show()
            return
        }
        if (pinInput.text.toString() == saved) unlockTarget()
        else {
            pinInput.setText("")
            Toast.makeText(this, "رمز PIN غير صحيح", Toast.LENGTH_SHORT).show()
        }
    }

    private fun authenticateBiometric() {
        val executor: Executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlockTarget() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                Toast.makeText(this@LockActivity, errString, Toast.LENGTH_SHORT).show()
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("التحقق من الهوية")
            .setSubtitle("استخدم بصمة الإصبع لفتح التطبيق")
            .setNegativeButtonText("استخدام PIN")
            .build()
        try {\n            BiometricPrompt::class.java.getMethod("authenticate", info.javaClass).invoke(prompt, info)\n        }
        catch (_: Exception) { Toast.makeText(this, "البصمة غير متاحة على هذا الجهاز", Toast.LENGTH_SHORT).show() }
    }

    private fun unlockTarget() {
        AppLockAccessibilityService.unlockedPackage = targetPackage
        AppLockAccessibilityService.lockedPackage = null
        finish()
    }

    companion object { const val EXTRA_PACKAGE = "protected_package" }
}
