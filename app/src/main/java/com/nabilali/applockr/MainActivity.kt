package com.nabilali.applockr

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private val protected = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        protected.addAll(getSharedPreferences(PREFS, MODE_PRIVATE).getStringSet(KEY_PROTECTED, emptySet()) ?: emptySet())
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            setBackgroundColor(0xFFF5F6FA.toInt())
        }
        root.addView(TextView(this).apply {
            text = "قفل التطبيقات"
            textSize = 26f
            setTextColor(0xFF172554.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 18)
        })
        root.addView(TextView(this).apply {
            text = "اختر التطبيقات التي تريد حمايتها، ثم فعّل خدمة إمكانية الوصول."
            textSize = 15f
            setTextColor(0xFF475569.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        })
        root.addView(actionButton("تعيين / تغيير رمز PIN") { askForPin() })
        root.addView(actionButton("تعيين / تغيير النمط") { setupPattern() })
        root.addView(actionButton("تفعيل خدمة قفل التطبيقات") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(actionButton("إعدادات البصمة") { showBiometricInfo() })
        root.addView(TextView(this).apply {
            text = "التطبيقات المثبتة"
            textSize = 19f
            setTextColor(0xFF172554.toInt())
            setPadding(0, 22, 0, 10)
        })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        loadApps()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 15f
        setOnClickListener { action() }
    }

    private fun loadApps() {
        list.removeAllViews()
        val pm = packageManager
        val apps = pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }

        for (app in apps) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(8, 8, 8, 8)
            }
            val icon = ImageView(this).apply {
                setImageDrawable(pm.getApplicationIcon(app))
                layoutParams = LinearLayout.LayoutParams(48, 48)
            }
            val name = TextView(this).apply {
                text = pm.getApplicationLabel(app).toString()
                textSize = 16f
                setTextColor(0xFF0F172A.toInt())
                setPadding(12, 0, 8, 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val check = CheckBox(this).apply {
                isChecked = app.packageName in protected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) protected.add(app.packageName) else protected.remove(app.packageName)
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putStringSet(KEY_PROTECTED, protected.toSet()).apply()
                }
            }
            row.addView(icon); row.addView(name); row.addView(check)
            list.addView(row)
            list.addView(View(this).apply { setBackgroundColor(0xFFE2E8F0.toInt()) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        }
    }

    private fun askForPin() {
        val input = EditText(this).apply {
            hint = "أدخل رمزاً من 4 إلى 8 أرقام"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("تعيين رمز PIN")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val pin = input.text.toString()
                if (pin.length in 4..8 && pin.all { it.isDigit() }) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_PIN, pin).apply()
                    Toast.makeText(this, "تم حفظ الرمز", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(this, "يجب أن يكون الرمز من 4 إلى 8 أرقام", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("إلغاء", null).show()
    }

    private fun setupPattern() {
        val patternView = PatternLockView(this).apply { minimumHeight = 260 }
        val dialog = AlertDialog.Builder(this)
            .setTitle("ارسم نمطاً جديداً")
            .setView(patternView)
            .setPositiveButton("حفظ", null)
            .setNegativeButton("إلغاء", null)
            .create()
        patternView.onPatternComplete = { sequence ->
            if (sequence.size < 4) {
                Toast.makeText(this, "ارسم نمطاً من 4 نقاط على الأقل", Toast.LENGTH_SHORT).show()
                patternView.clearPattern()
            } else {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(KEY_PATTERN, sequence.joinToString(",")).apply()
                Toast.makeText(this, "تم حفظ النمط", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showBiometricInfo() {
        Toast.makeText(this, "يمكن استخدام البصمة من شاشة القفل إذا كانت مسجلة ومدعومة في الجهاز.", Toast.LENGTH_LONG).show()
    }

    companion object {
        const val PREFS = "applockr_settings"
        const val KEY_PROTECTED = "protected_packages"
        const val KEY_PIN = "pin"
        const val KEY_PATTERN = "pattern"
    }
}
